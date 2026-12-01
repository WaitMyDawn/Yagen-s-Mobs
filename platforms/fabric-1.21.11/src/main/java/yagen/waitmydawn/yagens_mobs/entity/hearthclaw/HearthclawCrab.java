package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import yagen.waitmydawn.yagens_mobs.compat.SaveTag;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenWork;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

public final class HearthclawCrab extends Animal implements GeoEntity {
    private static final int SEARCH_RANGE = 16;
    private static final int COOK_TIME = 200;
    private static final int[] STAGE_THRESHOLDS = {8, 32, 128, 512, 2048};
    private static final long DAY = 24_000;
    private static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME, HearthclawCrabs.id("hearthclaw_crab_spawns"));
    private static final TagKey<Block> BANK = TagKey.create(Registries.BLOCK, HearthclawCrabs.id("hearthclaw_crab_bank"));
    private static final EntityDataAccessor<Boolean> CHEF =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DISH =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> CONTRIBUTION =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> COOK_PROGRESS =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> JUVENILE_STAGE =
            SynchedEntityData.defineId(HearthclawCrab.class, EntityDataSerializers.INT);

    private enum Pose {
        IDLE(loop("idle")), FORAGE(once("forage")), GATHER(once("gather")),
        CHOP(loop("chop")), STIR(loop("stir")), SERVE(once("serve"));
        private final RawAnimation animation;
        Pose(RawAnimation animation) { this.animation = animation; }
    }

    private static final RawAnimation WALK_LEFT = loop("walk_left");
    private static final RawAnimation WALK_RIGHT = loop("walk_right");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable private BlockPos kitchenPos;
    @Nullable private KitchenRecipes.Plan plan;
    @Nullable private KitchenRecipes.Plan activePlan;
    private long offerDay = Long.MIN_VALUE;
    @Nullable private UUID sleepyMenuOwner;
    private int workTicks;
    private int completedMeals;
    private final KitchenAwards.ChefTraining training = new KitchenAwards.ChefTraining();
    @Nullable private KitchenAwards.BatchBoost batchBoost;
    private int cookDuration;
    private float lastProgress;
    private float progress;
    private float walkYaw;
    private float previousWalkYaw;
    private boolean walksRight;

    public HearthclawCrab(EntityType<? extends HearthclawCrab> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1);
        setPathfindingMalus(PathType.DAMAGE_OTHER, -1);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16)
                .add(Attributes.ARMOR, 2).add(Attributes.MOVEMENT_SPEED, .24)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.TEMPT_RANGE, 10);
    }

    static boolean canSpawn(EntityType<HearthclawCrab> type, LevelAccessor level, EntitySpawnReason reason,
                            BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        return ServerConfigs.HEARTHCLAW_CRAB.canSpawn() && level.getBiome(pos).is(BIOMES)
                && level.getBlockState(pos.below()).is(BANK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHEF, false).define(PHASE, Pose.IDLE.ordinal())
                .define(DISH, ItemStack.EMPTY).define(CONTRIBUTION, ItemStack.EMPTY).define(COOK_PROGRESS, -1)
                .define(STAGE, 0).define(JUVENILE_STAGE, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(2, new BreedGoal(this, 1.05));
        goalSelector.addGoal(3, new KitchenGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, this::isFood, false) {
            @Override public boolean canUse() { return kitchenPos == null && super.canUse(); }
            @Override public boolean canContinueToUse() { return kitchenPos == null && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4, new Goal() {
            private int remaining;

            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            }

            @Override public boolean canUse() {
                return kitchenPos == null && onGround() && getNavigation().isDone() && random.nextInt(180) == 0;
            }

            @Override public void start() {
                remaining = 33;
                entityData.set(PHASE, Pose.FORAGE.ordinal());
            }

            @Override public boolean canContinueToUse() { return remaining > 0; }
            @Override public boolean requiresUpdateEveryTick() { return true; }
            @Override public void tick() { remaining--; }
            @Override public void stop() { entityData.set(PHASE, Pose.IDLE.ordinal()); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .87) {
            @Override public boolean canUse() { return kitchenPos == null && super.canUse(); }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.MELON_SLICE);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack food = player.getItemInHand(hand);
        if (food.is(Items.GLISTERING_MELON_SLICE) && !isBaby() && isChef()) {
            if (SlumberStatus.sleeping(this)) return InteractionResult.PASS;
            if (level() instanceof ServerLevel server) {
                KitchenEntity kitchen = claimedKitchen(server);
                if (kitchen == null) return InteractionResult.PASS;
                var rerolled = rollDailyPlan(server);
                if (rerolled == null) return InteractionResult.PASS;
                offerDay = worldDay(server);
                boolean changedDish = plan != null && !plan.dish().is(rerolled.dish().getItem());
                if (changedDish && player.getUUID().equals(sleepyMenuOwner)
                        && player.getUUID().equals(KitchenAwards.steward(kitchen))) {
                    CreatureAdvancements.SLEEPY_CHEF.award(player);
                }
                sleepyMenuOwner = null;
                applyDailyPlan(server, kitchen, rerolled);
                if (!player.getAbilities().instabuild) food.shrink(1);
            }
            return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
        }
        if (isFood(food) && !isBaby() && (getAge() != 0 || !canFallInLove())) {
            if (level() instanceof ServerLevel) usePlayerItem(player, hand, food);
            return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        super.usePlayerItem(player, hand, stack);
        if (level() instanceof ServerLevel level && random.nextInt(20) == 0) shedShell(level);
    }

    @Override
    public void finalizeSpawnChildFromBreeding(ServerLevel level, Animal mate, @Nullable AgeableMob baby) {
        super.finalizeSpawnChildFromBreeding(level, mate, baby);
        if (baby != null && mate instanceof HearthclawCrab partner) {
            if (baby instanceof HearthclawCrab child)
                child.entityData.set(JUVENILE_STAGE, random.nextBoolean() ? stage() : partner.stage());
            shedShell(level);
            partner.shedShell(level);
        }
    }

    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        // The first age assignment during construction or save loading is not a growth event.
        if (tickCount > 0 && isAlive() && !isBaby() && level() instanceof ServerLevel level) shedShell(level);
    }

    private void shedShell(ServerLevel level) {
        spawnAtLocation(level, new ItemStack(HearthclawCrabs.SHELL_FRAGMENT));
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION
                || super.checkSpawnRules(level, reason);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isBaby()) return;
        ItemStack weapon = source.getWeaponItem();
        int looting = weapon == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), weapon);
        int count = random.nextIntBetweenInclusive(1, 3);
        for (int levelIndex = 0; levelIndex < looting; levelIndex++) {
            if (random.nextBoolean()) count++;
        }
        spawnAtLocation(level, new ItemStack(HearthclawCrabs.SHELL_FRAGMENT, count));
    }

    public boolean isChef() { return entityData.get(CHEF); }
    public ItemStack offerDish() { return entityData.get(DISH); }
    public ItemStack offerContribution() { return entityData.get(CONTRIBUTION); }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob parent) {
        return HearthclawCrabs.TYPE.create(level, EntitySpawnReason.BREEDING);
    }

    public int stage() { return entityData.get(isBaby() ? JUVENILE_STAGE : STAGE); }

    private void setCompletedMeals(int meals) {
        completedMeals = Math.max(0, meals);
        int stage = 0;
        while (stage < STAGE_THRESHOLDS.length && completedMeals >= STAGE_THRESHOLDS[stage]) stage++;
        entityData.set(STAGE, stage);
    }

    public float cookingProgress(float partialTick) {
        int current = entityData.get(COOK_PROGRESS);
        if (current < 0) return -1;
        if (!level().isClientSide()) return current / 1000F;
        return Mth.lerp(partialTick, Math.max(0, lastProgress), Math.max(0, progress));
    }

    public ItemStack carried() {
        return switch (Pose.values()[entityData.get(PHASE)]) {
            case GATHER -> offerContribution();
            case SERVE -> offerDish();
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public void tick() {
        // Slumber pauses goals, so handle the day boundary before goals and effect expiry.
        if (kitchenPos != null && !isBaby() && level() instanceof ServerLevel server) refreshOffer(server);
        super.tick();
        if (isBaby() && kitchenPos != null && level() instanceof ServerLevel server) release(server);
        if (level().isClientSide()) {
            lastProgress = progress;
            progress = entityData.get(COOK_PROGRESS) / 1000F;
            previousWalkYaw = walkYaw;
            Vec3 movement = position().subtract(xo, yo, zo);
            boolean walking = entityData.get(PHASE) == Pose.IDLE.ordinal()
                    && !isDeadOrDying() && movement.horizontalDistanceSqr() > .0003;
            if (walking && walkYaw == 0) {
                float heading = (float) (Mth.atan2(movement.z, movement.x) * Mth.RAD_TO_DEG) - 90;
                walksRight = Mth.wrapDegrees(heading - yBodyRot) > 0;
            }
            walkYaw = Mth.approach(walkYaw, walking ? (walksRight ? -90 : 90) : 0, 18);
        }
    }

    public float renderWalkYaw(float partialTick) {
        return Mth.lerp(partialTick, previousWalkYaw, walkYaw);
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel server) release(server);
        super.die(source);
    }

    @Override
    public @Nullable Entity teleport(TeleportTransition transition) {
        if (level() instanceof ServerLevel server && transition.newLevel() != server) release(server);
        return super.teleport(transition);
    }

    private void release(ServerLevel level) {
        if (kitchenPos != null && level.hasChunkAt(kitchenPos)
                && level.getBlockEntity(kitchenPos) instanceof KitchenEntity kitchen) {
            kitchen.release(getUUID());
        }
        assignKitchen(null);
    }

    private void assignKitchen(@Nullable BlockPos pos) {
        if (!java.util.Objects.equals(kitchenPos, pos)) sleepyMenuOwner = null;
        kitchenPos = pos;
        entityData.set(CHEF, pos != null);
        if (pos == null) switchPlan(null);
    }

    private void cancelWork() {
        workTicks = 0;
        batchBoost = null;
        entityData.set(COOK_PROGRESS, -1);
        entityData.set(PHASE, Pose.IDLE.ordinal());
    }

    private void refreshIcons() {
        entityData.set(DISH, activePlan != null ? activePlan.dish().copy() : ItemStack.EMPTY);
        entityData.set(CONTRIBUTION, activePlan != null ? activePlan.contribution().copy() : ItemStack.EMPTY);
    }

    private void switchPlan(@Nullable KitchenRecipes.Plan next) {
        activePlan = next;
        cancelWork();
        refreshIcons();
    }

    private static long worldDay(ServerLevel level) {
        return Math.floorDiv(level.getServer().overworld().getDayTime(), DAY);
    }

    private @Nullable KitchenEntity claimedKitchen(ServerLevel level) {
        return kitchenPos != null && level.hasChunkAt(kitchenPos)
                && level.getBlockEntity(kitchenPos) instanceof KitchenEntity kitchen && kitchen.hasWorker(getUUID())
                ? kitchen : null;
    }

    private void refreshOffer(ServerLevel level) {
        long today = worldDay(level);
        if (today == offerDay) return;
        boolean advanced = today > offerDay;
        boolean establishedMenu = offerDay != Long.MIN_VALUE && plan != null;
        // Record clock rewinds so the next forward sunrise can trigger again.
        offerDay = today;
        sleepyMenuOwner = null;
        if (!advanced) return;
        var kitchen = claimedKitchen(level);
        if (SlumberStatus.sleeping(this)) {
            if (establishedMenu) sleepyMenuOwner = KitchenAwards.steward(kitchen);
        } else {
            applyDailyPlan(level, kitchen, rollDailyPlan(level));
        }
    }

    @Nullable KitchenRecipes.Plan supplyPlan(ServerLevel level, KitchenEntity kitchen) {
        if (!isAlive() || isBaby() || !kitchen.getBlockPos().equals(kitchenPos)) return null;
        var ordered = KitchenRecipes.order(level, kitchen.order());
        return ordered == null ? plan : ordered;
    }

    private @Nullable KitchenRecipes.Plan rollDailyPlan(ServerLevel level) {
        return KitchenRecipes.select(level, random, plan == null ? null : plan.dish().getItem());
    }

    private void applyDailyPlan(ServerLevel level, @Nullable KitchenEntity kitchen, @Nullable KitchenRecipes.Plan next) {
        plan = next;
        if (kitchen == null) return;
        kitchen.setDaily(getUUID(), next == null ? null : next.id());
        if (kitchen.order() == null || !KitchenRecipes.canOrder(level, kitchen.order())) switchPlan(next);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        if (kitchenPos != null) tag.store("ChefKitchen", BlockPos.CODEC, kitchenPos);
        if (offerDay != Long.MIN_VALUE) tag.putLong("OfferDay", offerDay);
        if (sleepyMenuOwner != null) tag.store("SleepyMenuOwner", UUIDUtil.CODEC, sleepyMenuOwner);
        tag.putInt("CompletedMeals", completedMeals);
        var trainingTag = new CompoundTag();
        training.save(trainingTag);
        SaveTag.write(tag, trainingTag);
        if (isBaby()) tag.putInt("JuvenileStage", stage());
        if (plan != null) plan.save(tag.child("DailyMeal"));
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        super.readAdditionalSaveData(tag);
        assignKitchen(tag.read("ChefKitchen", BlockPos.CODEC).orElse(null));
        offerDay = tag.getLongOr("OfferDay", Long.MIN_VALUE);
        sleepyMenuOwner = kitchenPos == null ? null : tag.read("SleepyMenuOwner", UUIDUtil.CODEC).orElse(null);
        setCompletedMeals(tag.getIntOr("CompletedMeals", 0));
        training.load(SaveTag.read(tag), completedMeals >= STAGE_THRESHOLDS[STAGE_THRESHOLDS.length - 1]);
        entityData.set(JUVENILE_STAGE, Math.clamp(tag.getIntOr("JuvenileStage", 0), 0, STAGE_THRESHOLDS.length));
        plan = KitchenRecipes.Plan.load(tag.childOrEmpty("DailyMeal"));
        activePlan = kitchenPos != null ? plan : null;
        refreshIcons();
    }

    private void faceKitchen(Vec3 center) {
        var direction = center.subtract(position());
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private final class KitchenGoal extends Goal {
        private long nextSearch;
        private long nextPath;
        private long nextStock;
        @Nullable private Vec3 stance;
        @Nullable private Identifier lastOrder;
        @Nullable private KitchenRecipes.Plan lastDaily;
        @Nullable private RecipeManager lastRecipes;
        private boolean usingOrder;

        private KitchenGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel server) || isBaby()) return false;
            if (kitchenPos != null) return true;
            long now = server.getGameTime();
            if (now < nextSearch) return false;
            nextSearch = now + 55 + random.nextInt(25);
            BlockPos origin = blockPosition();
            var candidates = server.getPoiManager().findAll(
                            type -> type.is(HearthclawCrabs.KITCHEN_POI), server::hasChunkAt, origin,
                            SEARCH_RANGE, PoiManager.Occupancy.ANY)
                    .sorted(Comparator.<BlockPos>comparingDouble(origin::distSqr).thenComparing(BlockPos::compareTo))
                    .toList();
            for (BlockPos pos : candidates) {
                if (!(server.getBlockEntity(pos) instanceof KitchenEntity kitchen) || !kitchen.isFreeFor(getUUID())) continue;
                Path path = pathTo(server, kitchen);
                if (path == null || !kitchen.claim(getUUID())) continue;
                assignKitchen(pos.immutable());
                refreshOffer(server);
                getNavigation().moveTo(path, 1);
                return true;
            }
            return false;
        }

        @Override public boolean canContinueToUse() { return kitchenPos != null && !isBaby(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void stop() {
            getNavigation().stop();
            cancelWork();
            stance = null;
            lastRecipes = null;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel server) || kitchenPos == null || !server.hasChunkAt(kitchenPos)) return;
            if (!(server.getBlockEntity(kitchenPos) instanceof KitchenEntity kitchen) || !kitchen.hasWorker(getUUID())) {
                assignKitchen(null);
                return;
            }
            kitchen.setDaily(getUUID(), plan == null ? null : plan.id());
            updateOrder(server, kitchen);
            long now = server.getGameTime();
            if (stance == null || !atStance(stance)) {
                cancelWork();
                if (getNavigation().isDone() && now >= nextPath) {
                    nextPath = now + 30;
                    var path = pathTo(server, kitchen);
                    if (path != null && (stance == null || !atStance(stance))) getNavigation().moveTo(path, 1);
                }
                return;
            }
            getNavigation().stop();
            faceKitchen(Vec3.atCenterOf(kitchenPos));
            if (activePlan == null || !kitchen.isOpen()) {
                cancelWork();
                return;
            }

            if (workTicks == 0) {
                if (now < nextStock) return;
                nextStock = now + 40;
                if (!KitchenStock.cook(server, kitchen, activePlan, position(), false)) return;
                cookDuration = COOK_TIME - 20 * stage();
            }
            kitchen.markWork(now);
            advanceBatch(server, kitchen);
            LumenWork.advanceWithHelper(server, kitchen.getBlockPos(), () -> workTicks > 0, helper -> {
                if (batchBoost == null) batchBoost = new KitchenAwards.BatchBoost();
                var owner = helper.getOwnerReference();
                batchBoost.contributed(owner == null ? null : owner.getUUID());
                advanceBatch(server, kitchen);
            });
        }

        private void advanceBatch(ServerLevel server, KitchenEntity kitchen) {
            if (++workTicks >= cookDuration) {
                if (KitchenStock.cook(server, kitchen, activePlan, position(), true, batchBoost)) {
                    int previousStage = stage();
                    if (completedMeals < Integer.MAX_VALUE) setCompletedMeals(completedMeals + 1);
                    if (previousStage < STAGE_THRESHOLDS.length)
                        training.produced(server, KitchenAwards.steward(kitchen), stage() == STAGE_THRESHOLDS.length);
                    if (stage() > previousStage) shedShell(server);
                    kitchen.worked();
                }
                cancelWork();
                return;
            }
            int phaseTick = workTicks * COOK_TIME / cookDuration;
            entityData.set(COOK_PROGRESS, workTicks * 1000 / cookDuration);
            entityData.set(PHASE, phaseTick < 29 ? Pose.GATHER.ordinal() : phaseTick < 87 ? Pose.CHOP.ordinal()
                    : phaseTick < 167 ? Pose.STIR.ordinal() : Pose.SERVE.ordinal());
        }

        private void updateOrder(ServerLevel server, KitchenEntity kitchen) {
            var selected = kitchen.order();
            var manager = server.recipeAccess();
            boolean orderStillActive = activePlan != null && activePlan.id().equals(selected) && activePlan.contribution().isEmpty();
            if (lastRecipes == manager && java.util.Objects.equals(lastOrder, selected)
                    && (usingOrder ? orderStillActive : lastDaily == plan)) return;
            lastOrder = selected;
            lastDaily = plan;
            lastRecipes = manager;
            var order = KitchenRecipes.order(server, selected);
            usingOrder = order != null;
            nextStock = 0;
            switchPlan(order != null ? order : plan);
        }

        private boolean atStance(Vec3 point) {
            return position().subtract(point).horizontalDistanceSqr() < .40 * .40 && Math.abs(getY() - point.y) < .32;
        }

        private @Nullable Path pathTo(ServerLevel server, KitchenEntity kitchen) {
            BlockPos center = kitchen.getBlockPos();
            Direction front = kitchen.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            for (Direction side : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
                BlockPos neighbor = center.relative(side);
                for (int offset : new int[]{0, -1, 1}) {
                    BlockPos feet = neighbor.above(offset);
                    var lower = server.getBlockState(feet.below()).getCollisionShape(server, feet.below());
                    var floor = server.getBlockState(feet).getCollisionShape(server, feet);
                    if (floor.isEmpty() && lower.isEmpty()) continue;
                    double y = floor.isEmpty() ? feet.getY() : feet.getY() + floor.max(Direction.Axis.Y);
                    Vec3 point = Vec3.atBottomCenterOf(feet).add(0, y - feet.getY(), 0);
                    if (y > center.getY() + .6 || y < center.getY() - .2
                            || !server.noCollision(HearthclawCrab.this,
                                getBoundingBox().move(point.subtract(position())).deflate(.01))) continue;
                    Path path = getNavigation().createPath(BlockPos.containing(point), 0);
                    if (path == null || !path.canReach()) continue;
                    stance = point;
                    return path;
                }
            }
            stance = null;
            return null;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("activity", 3, state -> {
            Pose pose = Pose.values()[entityData.get(PHASE)];
            if (pose != Pose.IDLE) return state.setAndContinue(pose.animation);
            if (!state.isMoving()) return state.setAndContinue(Pose.IDLE.animation);
            return state.setAndContinue(walksRight ? WALK_RIGHT : WALK_LEFT);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    private static RawAnimation loop(String name) { return RawAnimation.begin().thenLoop("animation.hearthclaw_crab." + name); }
    private static RawAnimation once(String name) { return RawAnimation.begin().thenPlay("animation.hearthclaw_crab." + name); }
}
