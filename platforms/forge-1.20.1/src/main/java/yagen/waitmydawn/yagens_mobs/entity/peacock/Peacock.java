package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

public final class Peacock extends Animal implements GeoEntity {
    private static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME, Peacocks.id("peacock_spawns"));
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, Peacocks.id("peacock_spawnable_on"));
    private static final EntityDataAccessor<Boolean> MALE = SynchedEntityData.defineId(Peacock.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(Peacock.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(Peacock.class, EntityDataSerializers.BOOLEAN);
    private static final double PAIR_RANGE = 8.0;
    private static final double PRESENTATION_RANGE_SQUARED = 3.1 * 3.1;
    private static final RawAnimation WALK = loop("walk");
    private static final RawAnimation RUN = loop("run");
    private static final Pose[] POSES = Pose.values();
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Peacock partner;
    private int poseTicks;

    Peacock(EntityType<? extends Peacock> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, .24);
    }

    static boolean canSpawn(EntityType<Peacock> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        if (!ServerConfigs.PEACOCK.canSpawn() || !level.getBiome(pos).is(BIOMES)
                || !level.getBlockState(pos.below()).is(GROUND)) return false;
        for (int height = 0; height < 3; height++) {
            BlockPos clearance = pos.above(height);
            var state = level.getBlockState(clearance);
            if (state.is(BlockTags.LEAVES) || !state.getFluidState().isEmpty()
                    || !state.getCollisionShape(level, clearance).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION || super.checkSpawnRules(level, reason);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MALE, false);
        entityData.define(POSE, Pose.IDLE.ordinal());
        entityData.define(RUNNING, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        boolean firstMale = random.nextBoolean();
        if (group instanceof Flock flock) {
            entityData.set(MALE, (flock.getGroupSize() & 1) == 0 ? flock.firstMale : !flock.firstMale);
        } else {
            entityData.set(MALE, firstMale);
            if (group == null) group = new Flock(firstMale);
        }
        return super.finalizeSpawn(level, difficulty, reason, group, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", isMale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(MALE, tag.contains("Male") ? tag.getBoolean("Male") : random.nextBoolean());
    }

    public boolean isMale() {
        return entityData.get(MALE);
    }

    public void setMale(boolean male) {
        entityData.set(MALE, male);
    }

    public boolean showsTrain() {
        return switch (pose()) {
            case DISPLAY, ARCH, LEAP, CLOSE, ARCH_CLOSE -> true;
            default -> false;
        };
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, EntityDimensions dimensions) {
        return isBaby() ? .53F : 1.06F;
    }

    private boolean isPanicking() {
        return entityData.get(RUNNING);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.MELON_SEEDS);
    }

    @Override
    public boolean canMate(Animal other) {
        return other instanceof Peacock mate && isMale() != mate.isMale() && getAge() == 0 && mate.getAge() == 0
                && super.canMate(other);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Peacock baby = Peacocks.TYPE.get().create(level);
        if (baby != null) baby.entityData.set(MALE, random.nextBoolean());
        return baby;
    }

    @Override
    public void finalizeSpawnChildFromBreeding(ServerLevel level, Animal mate, @Nullable AgeableMob baby) {
        super.finalizeSpawnChildFromBreeding(level, mate, baby);
        if (baby != null && mate instanceof Peacock other && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            (isMale() ? this : other).spawnAtLocation(Peacocks.FEATHER.get());
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6) {
            @Override
            public void start() {
                super.start();
                entityData.set(RUNNING, true);
            }

            @Override
            public void stop() {
                super.stop();
                entityData.set(RUNNING, false);
            }
        });
        goalSelector.addGoal(2, new Courtship());
        goalSelector.addGoal(2, new AttendCourtship());
        goalSelector.addGoal(3, new TemptGoal(this, 1.08, Ingredient.of(Items.MELON_SEEDS), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.10));
        goalSelector.addGoal(5, new Groom());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .85));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (poseTicks > 0 && --poseTicks == 0) show(Pose.IDLE, 0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) return Peacocks.SOUND_CHICK.get();
        return isMale() ? Peacocks.SOUND_MALE.get() : Peacocks.SOUND_FEMALE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damage) {
        return Peacocks.SOUND_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Peacocks.SOUND_DEATH.get();
    }

    private Pose pose() {
        return POSES[entityData.get(POSE)];
    }

    private void show(Pose pose, int ticks) {
        entityData.set(POSE, pose.ordinal());
        poseTicks = ticks;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        registrar.add(new AnimationController<>(this, "body", 3, state -> {
            Pose pose = pose();
            // Courtship clips share their boundary poses. Blending again can rewind the train at the seam.
            state.getController().transitionLength(pose == Pose.DISPLAY || pose == Pose.ARCH || pose == Pose.LEAP ? 0 : 3);
            if (pose != Pose.IDLE || !state.isMoving()) return state.setAndContinue(pose.animation);
            return state.setAndContinue(entityData.get(RUNNING) ? RUN : WALK);
        }));
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop("animation.peacock." + name);
    }

    private static RawAnimation play(String name) {
        return RawAnimation.begin().thenPlay("animation.peacock." + name);
    }

    private enum Pose {
        IDLE(loop("idle")), PREEN(play("preen")), STRETCH(play("wing_stretch")),
        DISPLAY(play("display_open").thenLoop("animation.peacock.display_shiver")),
        ARCH(play("display_open").thenPlay("animation.peacock.display_arch").thenLoop("animation.peacock.display_arch_shiver")),
        LEAP(play("display_leap").thenLoop("animation.peacock.display_arch_shiver")),
        CLOSE(play("display_close")), ARCH_CLOSE(play("display_arch_close"));

        final RawAnimation animation;
        Pose(RawAnimation animation) {
            this.animation = animation;
        }
    }

    private static final class Flock extends AgeableMobGroupData {
        final boolean firstMale;
        Flock(boolean firstMale) {
            super(false);
            this.firstMale = firstMale;
        }
    }

    private final class Courtship extends Goal {
        private int searchDelay;
        private long nextUnpairedDisplay;
        private @Nullable Peacock candidate;
        private int travelTicks;
        private int displayTicks;
        private Pose display;

        Courtship() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isMale() || !isInLove() || pose() != Pose.IDLE || --searchDelay > 0) return false;
            searchDelay = 12;
            boolean canSolicit = level().getGameTime() >= nextUnpairedDisplay;
            candidate = level().getEntitiesOfClass(Peacock.class, getBoundingBox().inflate(PAIR_RANGE),
                    other -> suitableAudience(other) && (canSolicit || canMate(other))
                            && other.partner == null && distanceToSqr(other) <= PAIR_RANGE * PAIR_RANGE)
                    .stream().min(Comparator.comparing((Peacock other) -> !canMate(other))
                            .thenComparingDouble(Peacock.this::distanceToSqr)).orElse(null);
            return candidate != null;
        }

        private boolean suitableAudience(Peacock other) {
            return other.isAlive() && !other.isMale() && !other.isBaby()
                    && !other.isPanicking() && !SlumberStatus.sleeping(other);
        }

        @Override
        public void start() {
            partner = candidate;
            if (partner != null) partner.partner = Peacock.this;
            travelTicks = 0;
            displayTicks = 0;
            display = null;
        }

        @Override
        public boolean canContinueToUse() {
            return isInLove() && partner != null && suitableAudience(partner)
                    && distanceToSqr(partner) <= PAIR_RANGE * PAIR_RANGE
                    && travelTicks < 100;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Peacock mate = partner;
            if (mate == null) return;
            getLookControl().setLookAt(mate, 15, getMaxHeadXRot());
            if (distanceToSqr(mate) > PRESENTATION_RANGE_SQUARED || !getSensing().hasLineOfSight(mate)) {
                if (display != null) {
                    travelTicks = 100;
                } else if (travelTicks++ % 8 == 0) {
                    getNavigation().moveTo(mate, 1.05);
                }
                return;
            }
            getNavigation().stop();
            float facing = (float) (Mth.atan2(mate.getZ() - getZ(), mate.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), facing, 12));
            setYBodyRot(getYRot());
            if (display == null) {
                if (!onGround() || !mate.onGround()) {
                    travelTicks++;
                    return;
                }
                display = switch (random.nextInt(3)) {
                    case 0 -> Pose.DISPLAY;
                    case 1 -> Pose.ARCH;
                    default -> Pose.LEAP;
                };
                if (!canMate(mate)) nextUnpairedDisplay = level().getGameTime() + 160;
                show(display, 0);
                playSound(display == Pose.LEAP ? Peacocks.SOUND_FLAP.get() : Peacocks.SOUND_DISPLAY.get(),
                        getSoundVolume(), getVoicePitch());
            }
            if (++displayTicks >= 78 && level() instanceof ServerLevel server) {
                travelTicks = 100;
                if (canMate(mate)) mate.spawnChildFromBreeding(server, Peacock.this);
            }
        }

        @Override
        public void stop() {
            if (partner != null && partner.partner == Peacock.this) partner.partner = null;
            partner = null;
            candidate = null;
            if (display != null) {
                int fullyOpenTicks = display == Pose.ARCH ? 46 : display == Pose.LEAP ? 34 : 29;
                if (displayTicks >= fullyOpenTicks) show(display == Pose.DISPLAY ? Pose.CLOSE : Pose.ARCH_CLOSE, 27);
                else show(Pose.IDLE, 0);
            }
        }
    }

    private final class AttendCourtship extends Goal {
        AttendCourtship() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isMale() && partner != null && partner.isAlive()
                    && (canMate(partner) || partner.showsTrain() && distanceToSqr(partner) <= PRESENTATION_RANGE_SQUARED);
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (partner != null) getLookControl().setLookAt(partner, 15, getMaxHeadXRot());
        }
    }

    private final class Groom extends Goal {
        Groom() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return pose() == Pose.IDLE && !isInLove() && onGround()
                    && getNavigation().isDone() && random.nextInt(150) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return poseTicks > 0 && !isInLove() && onGround();
        }

        @Override
        public void start() {
            if (random.nextInt(5) == 0) show(Pose.STRETCH, 29);
            else show(Pose.PREEN, 38);
        }

        @Override
        public void stop() {
            show(Pose.IDLE, 0);
        }
    }
}
