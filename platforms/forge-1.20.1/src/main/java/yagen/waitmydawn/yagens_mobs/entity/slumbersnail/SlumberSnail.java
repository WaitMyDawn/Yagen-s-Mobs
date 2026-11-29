package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

public final class SlumberSnail extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(SlumberSnail.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = loop("idle");
    private static final RawAnimation CRAWL = loop("crawl");
    private static final RawAnimation FIRE = once("spore_spray");
    private static final RawAnimation RETREAT = RawAnimation.begin().thenPlay(clip("startle")).thenLoop(clip("retreat"));
    private static final RawAnimation TUCK = RawAnimation.begin().thenPlay(clip("tuck")).thenLoop(clip("tucked_idle"));
    private static final RawAnimation EMERGE = once("emerge");
    private static final RawAnimation TURN_LEFT = once("turn_left");
    private static final RawAnimation TURN_RIGHT = once("turn_right");
    private static final RawAnimation HURT = once("hurt");
    private static final RawAnimation DEATH = once("death");

    enum Reaction { CALM, SPRAY, RETREAT, TUCK, EMERGE }

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private long nextSporeShot;
    private int visualTurnTicks;
    private boolean turnLeft;
    private int deathHoldTicks;

    public SlumberSnail(EntityType<? extends SlumberSnail> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 12.0F);
        setPathfindingMalus(BlockPathTypes.LAVA, -1.0F);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, .14)
                .add(Attributes.FOLLOW_RANGE, SporeFire.SEARCH_RANGE);
    }

    static boolean canSpawn(EntityType<SlumberSnail> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        var floor = level.getBlockState(pos.below());
        return ServerConfigs.SLUMBER_SNAIL.canSpawn() && level.getFluidState(pos).isEmpty()
                && (floor.is(BlockTags.ANIMALS_SPAWNABLE_ON) || floor.is(Blocks.PODZOL)
                    || floor.is(Blocks.MYCELIUM) || floor.is(Blocks.MOSS_BLOCK));
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions dimensions) {
        return .34F;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected void followThePath() {
                var currentPath = path;
                int index = currentPath.getNextNodeIndex();
                super.followThePath();
                if (path != currentPath || currentPath.isDone() || currentPath.getNextNodeIndex() != index) return;

                // Forge's reach check uses the unrounded width, but MoveControl targets the rounded waypoint.
                Vec3 waypoint = currentPath.getNextEntityPos(mob);
                Vec3 offset = waypoint.subtract(mob.position());
                if (Math.abs(offset.x) <= maxDistanceToWaypoint && Math.abs(offset.z) <= maxDistanceToWaypoint
                        && Math.abs(offset.y) < 1) {
                    currentPath.advance();
                }
            }
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.35));
        goalSelector.addGoal(2, new SporeDefenseGoal(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, .9, .005F));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, Reaction.CALM.ordinal());
    }

    void react(Reaction phase) {
        entityData.set(PHASE, phase.ordinal());
    }

    boolean shotReady(long now) {
        return now >= nextSporeShot;
    }

    void startShotCooldown(long now) {
        nextSporeShot = now + 12 * 20;
    }

    void face(Vec3 target) {
        var direction = target.subtract(position());
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    static Vec3 sporeOrigin(Vec3 feet, Vec3 aim) {
        Vec3 horizontal = aim.subtract(feet).multiply(1, 0, 1).normalize();
        // These offsets match the authored spore_origin bone in model pixels.
        return feet.add(0, 3.28 / 16, 0).add(horizontal.scale(7.58 / 16));
    }

    void spray(ServerLevel level, Vec3 aim) {
        SporeCloud.emit(level, this, sporeOrigin(position(), aim), aim);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (visualTurnTicks > 0) {
            visualTurnTicks--;
        } else {
            float turn = Mth.wrapDegrees(yHeadRot - yHeadRotO);
            if (Math.abs(turn) > 3) {
                turnLeft = turn < 0;
                visualTurnTicks = 21;
            }
        }
    }

    @Override
    protected void tickDeath() {
        // The authored collapse lasts 1.33 seconds. Preserve vanilla removal after it finishes.
        if (!level().isClientSide && deathTime == 19 && deathHoldTicks < 8) {
            deathHoldTicks++;
            return;
        }
        super.tickDeath();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextSporeShot", nextSporeShot);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextSporeShot = tag.getLong("NextSporeShot");
        // Older saves can retain the original eight-block pathfinding range.
        if (getAttributeBaseValue(Attributes.FOLLOW_RANGE) == SporeDefenseGoal.DETECTION_RANGE) {
            var followRange = getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null) followRange.setBaseValue(SporeFire.SEARCH_RANGE);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "activity", 2, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            if (SlumberStatus.sleeping(this)) return state.setAndContinue(TUCK);
            var reaction = Reaction.values()[entityData.get(PHASE)];
            if (reaction != Reaction.CALM) {
                return state.setAndContinue(switch (reaction) {
                    case SPRAY -> FIRE;
                    case RETREAT -> RETREAT;
                    case TUCK -> TUCK;
                    case EMERGE -> EMERGE;
                    case CALM -> IDLE;
                });
            }
            if (hurtTime > 0) return state.setAndContinue(HURT);
            if (state.isMoving()) return state.setAndContinue(CRAWL);
            if (visualTurnTicks > 0) return state.setAndContinue(turnLeft ? TURN_LEFT : TURN_RIGHT);
            return state.setAndContinue(IDLE);
        }));
    }

    private static String clip(String name) {
        return "animation.slumber_snail." + name;
    }

    private static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlayAndHold(clip(name));
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(clip(name));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
