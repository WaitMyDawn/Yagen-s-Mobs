package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class CoralFish extends Animal implements GeoEntity, Bucketable {
    static final String VARIANT_TAG = "Variant";
    private boolean fromBucket;
    private static final TagKey<Biome> REEF_BIOMES =
            TagKey.create(Registries.BIOME, CoralFishes.id("coral_fish_spawns"));
    private static final int REEF_REACH = 6;
    private static final EntityDataAccessor<String> VARIANT =
            SynchedEntityData.defineId(CoralFish.class, EntityDataSerializers.STRING);
    private static final String MOVEMENT = "movement";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(clip("idle"));
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop(clip("swim"));
    private static final RawAnimation DART = RawAnimation.begin().thenLoop(clip("dart"));
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int turnCooldown;

    CoralFish(EntityType<? extends CoralFish> type, Level level) {
        super(type, level);
        moveControl = new CoralSwimControl(this);
        setPathfindingMalus(BlockPathTypes.WATER, 0);
    }

    static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, .24);
    }

    static boolean canSpawn(EntityType<CoralFish> type, ServerLevelAccessor level, MobSpawnType reason,
                            BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        return ServerConfigs.CORAL_FISH.canSpawn() && level.getBiome(pos).is(REEF_BIOMES)
                && level.getFluidState(pos.above()).is(FluidTags.WATER)
                && reefVariant(level, pos) != null;
    }

    static @Nullable CoralFishVariant reefVariant(ServerLevelAccessor level, BlockPos origin) {
        for (BlockPos pos : BlockPos.withinManhattan(origin, REEF_REACH, REEF_REACH, REEF_REACH)) {
            if (pos.distManhattan(origin) > REEF_REACH) break;
            if (!level.hasChunkAt(pos)) continue;
            var coral = CoralFishVariant.ofLiveCoral(level.getBlockState(pos).getBlock());
            if (coral != null) return coral;
        }
        return null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                       @Nullable SpawnGroupData group, @Nullable CompoundTag data) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            var reef = reefVariant(level, blockPosition());
            if (reef != null) setVariant(reef);
        } else if (reason != MobSpawnType.BUCKET) {
            setVariant(CoralFishVariant.random(random));
        }
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group, data);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, CoralFishVariant.TUBE.id());
    }

    public CoralFishVariant variant() {
        return CoralFishVariant.fromId(entityData.get(VARIANT));
    }

    private void setVariant(CoralFishVariant variant) {
        entityData.set(VARIANT, variant.id());
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(getType().getDescriptionId() + "." + variant().id());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(VARIANT_TAG, variant().id());
        tag.putBoolean("FromBucket", fromBucket);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(CoralFishVariant.fromId(tag.getString(VARIANT_TAG)));
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return Bucketable.bucketMobPickup(player, hand, this).orElseGet(() -> super.mobInteract(player, hand));
    }

    @Override
    public boolean fromBucket() {
        return fromBucket;
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        this.fromBucket = fromBucket;
        if (fromBucket) setPersistenceRequired();
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.CORAL_FISH_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        var tag = stack.getOrCreateTag();
        tag.putString(VARIANT_TAG, variant().id());
        tag.putInt("Age", getAge());
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        setVariant(CoralFishVariant.fromId(tag.getString(VARIANT_TAG)));
        setAge(tag.getInt("Age"));
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return variant().loot();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).is(FluidTags.WATER) ? 0 : -1;
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return ServerConfigs.CORAL_FISH.maxGroupCount();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.55) {
            @Override
            protected boolean findRandomPosition() {
                Vec3 destination = BehaviorUtils.getRandomSwimmablePos(CoralFish.this, 7, 4);
                if (destination == null) return false;
                posX = destination.x;
                posY = destination.y;
                posZ = destination.z;
                return true;
            }
        });
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.05, Ingredient.of(Items.SEA_PICKLE), false));
        goalSelector.addGoal(3, new CoralSchoolGoal(this));
        goalSelector.addGoal(4, new CoralReefCruiseGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.SEA_PICKLE);
    }

    @Override
    public boolean canFallInLove() {
        return isInWater() && super.canFallInLove();
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        super.usePlayerItem(player, hand, stack);
        if (!level().isClientSide) {
            triggerAnim(MOVEMENT, "feed");
            turnCooldown = 27;
        }
    }

    @Override
    public boolean canMate(Animal other) {
        return other instanceof CoralFish mate && variant() == mate.variant() && isInWater() && mate.isInWater()
                && super.canMate(other);
    }

    @Override
    public @Nullable CoralFish getBreedOffspring(ServerLevel level, AgeableMob other) {
        if (!(other instanceof CoralFish mate) || mate.variant() != variant()) return null;
        CoralFish child = getType().create(level) instanceof CoralFish fish ? fish : null;
        if (child != null) child.setVariant(variant());
        return child;
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        if (!canMate(mate)) return;
        CoralFish first = getBreedOffspring(level, mate);
        AgeableMob accepted = CoralFishes.acceptOffspring(this, mate, first);
        if (accepted == null) {
            setAge(6000);
            mate.setAge(6000);
            resetLove();
            mate.resetLove();
            return;
        }
        placeChild(accepted);
        finalizeSpawnChildFromBreeding(level, mate, accepted);
        level.addFreshEntityWithPassengers(accepted);
        // A replacement supplied by another mod defines the offspring for the whole event.
        if (accepted != first) return;
        int litterSize = 1 + random.nextInt(4);
        for (int i = 1; i < litterSize; i++) {
            CoralFish child = getBreedOffspring(level, mate);
            if (child != null) {
                placeChild(child);
                level.addFreshEntityWithPassengers(child);
            }
        }
    }

    private void placeChild(AgeableMob child) {
        child.setBaby(true);
        child.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360, 0);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return .28F * getScale();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void baseTick() {
        int air = getAirSupply();
        super.baseTick();
        if (level().isClientSide || !isAlive()) return;
        if (isInWaterOrBubble()) {
            setAirSupply(getMaxAirSupply());
            return;
        }
        setAirSupply(air - 1);
        if (getAirSupply() <= -20) {
            setAirSupply(0);
            hurt(damageSources().drown(), 2);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if (!isInWater() && onGround() && verticalCollision) {
            setDeltaMovement(getDeltaMovement().add((random.nextFloat() - .5F) * .08, .23,
                    (random.nextFloat() - .5F) * .08));
            setOnGround(false);
            hasImpulse = true;
            playSound(SoundEvents.COD_FLOP, .55F, 1.12F);
        }
        if (turnCooldown > 0) turnCooldown--;
        float turn = Mth.wrapDegrees(getYRot() - yRotO);
        if (turnCooldown == 0 && isInWater() && hurtTime == 0 && Math.abs(turn) >= 8) {
            triggerAnim(MOVEMENT, turn > 0 ? "turn_left" : "turn_right");
            turnCooldown = 22;
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.86));
            calculateEntityAnimation(true);
        } else {
            super.travel(input);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    private static String clip(String action) {
        return "animation.coral_fish." + action;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, MOVEMENT, 3, state -> state.setAndContinue(
                hurtTime > 0 || !isInWater() ? DART
                        : getDeltaMovement().lengthSqr() > .0013 || state.isMoving() ? SWIM : IDLE))
                .triggerableAnim("feed", RawAnimation.begin().thenPlay(clip("feed")))
                .triggerableAnim("turn_left", RawAnimation.begin().thenPlay(clip("turn_left")))
                .triggerableAnim("turn_right", RawAnimation.begin().thenPlay(clip("turn_right"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
