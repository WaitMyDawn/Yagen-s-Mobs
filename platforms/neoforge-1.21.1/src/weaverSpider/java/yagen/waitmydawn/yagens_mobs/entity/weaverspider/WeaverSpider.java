package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenWork;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class WeaverSpider extends Animal implements GeoEntity {
    private static final EntityDataAccessor<Integer> PATTERN =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> POSTURE =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> SURFACE_NORMAL =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> SURFACE_FORWARD =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> SURFACE_MOVEMENT =
            SynchedEntityData.defineId(WeaverSpider.class, EntityDataSerializers.BOOLEAN);
    private static final byte IDLE = 0;
    private static final byte FEED = 1;
    private static final byte WEAVE = 2;
    private static final byte BITE = 3;
    private static final byte GROUND = 0;
    private static final byte WALL = 1;
    private static final byte CEILING = 2;
    private static final byte TURN = 3;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.walk");
    private static final RawAnimation FEED_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.weaver_spider.feed");
    private static final RawAnimation WEAVE_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.weave");
    private static final RawAnimation WALL_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.wall_crawl");
    private static final RawAnimation CEILING_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.ceiling_crawl");
    private static final RawAnimation GRIP_ANIMATION = RawAnimation.begin().thenLoop("animation.weaver_spider.surface_grip");
    private static final RawAnimation TURN_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.weaver_spider.corner");
    private static final RawAnimation BITE_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.weaver_spider.bite");
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final EnchantmentStock stock = new EnchantmentStock();
    private ResourceLocation specialist;
    private long seenDay = Long.MIN_VALUE;
    private long growthDay = Long.MIN_VALUE;
    private long nextWeaveTick;
    private int feedTicks;
    private int biteTicks;
    private boolean unbinding;
    private int breakthrough;
    private boolean reserve;
    private boolean doubleWeave;
    private boolean shedMolt;
    private WeaverSurfacePath.Contact surfaceContact;
    private boolean surfaceDriving;
    private double gripStepDistance;
    private Vec3 surfaceNormal = UP;
    private Vec3 surfaceHeading = new Vec3(0, 0, 1);
    private final Quaternionf previousSurfacePose = new Quaternionf();
    private final Quaternionf currentSurfacePose = new Quaternionf();
    private int renderSurfaceTicks;

    WeaverSpider(EntityType<? extends WeaverSpider> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, .24).add(Attributes.ATTACK_DAMAGE).add(Attributes.FOLLOW_RANGE, 20);
    }

    static boolean canSpawn(EntityType<WeaverSpider> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.CHUNK_GENERATION) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        return level instanceof ServerLevel server && WeaverSpawning.isNaturalSite(server, pos);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PATTERN, WeaverPattern.ORDINARY.ordinal());
        data.define(ACTION, IDLE);
        data.define(POSTURE, GROUND);
        data.define(SURFACE_NORMAL, new Vector3f(0, 1, 0));
        data.define(SURFACE_FORWARD, new Vector3f(0, 0, 1));
        data.define(SURFACE_MOVEMENT, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WeaverSurfaceGoal(this, true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, false));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new DroppedEnchantmentGoal(this));
        goalSelector.addGoal(5, new ShelfWeavingGoal(this));
        goalSelector.addGoal(6, new WeaverSurfaceGoal(this, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, .85));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    WeaverSurfacePath.Contact surfaceContact() {
        return surfaceContact;
    }

    void advanceOnSurface(Vec3 step) {
        surfaceDriving = true;
        setDeltaMovement(Vec3.ZERO);
        if (step.lengthSqr() > 1e-8) move(MoverType.SELF, step);
        if (entityData.get(POSTURE) != GROUND) {
            gripStepDistance += step.length();
            if (gripStepDistance >= .82) {
                playSound(WeaverSpiders.STEP.get(), .13F, isBaby() ? 1.18F : 1.02F);
                gripStepDistance -= .82;
            }
        }
    }

    void driveSurface(WeaverSurfacePath.Contact contact, Vec3 normal, Vec3 heading, boolean turning, boolean moving) {
        surfaceContact = contact;
        surfaceNormal = normal;
        byte posture = turning ? TURN : switch (contact.face().support()) {
            case UP -> CEILING;
            case DOWN -> GROUND;
            default -> WALL;
        };
        entityData.set(POSTURE, posture);
        entityData.set(SURFACE_MOVEMENT, moving);
        setNoGravity(posture != GROUND);
        fallDistance = 0;
        faceOnSurface(heading);
    }

    private void faceOnSurface(Vec3 heading) {
        Vec3 tangent = heading.subtract(surfaceNormal.scale(heading.dot(surfaceNormal)));
        if (tangent.lengthSqr() < 1e-5) {
            tangent = surfaceHeading.subtract(surfaceNormal.scale(surfaceHeading.dot(surfaceNormal)));
            if (tangent.lengthSqr() < 1e-5) tangent = surfaceNormal.cross(new Vec3(1, 0, 0));
        }
        if (tangent.lengthSqr() < 1e-5) tangent = surfaceNormal.cross(new Vec3(0, 0, 1));
        surfaceHeading = tangent.normalize();
        entityData.set(SURFACE_NORMAL, surfaceNormal.toVector3f());
        entityData.set(SURFACE_FORWARD, surfaceHeading.toVector3f());
        if (surfaceHeading.horizontalDistanceSqr() > 1e-5) {
            float angle = (float) (Mth.atan2(-surfaceHeading.x, surfaceHeading.z) * Mth.RAD_TO_DEG);
            setYRot(Mth.approachDegrees(getYRot(), angle, 25));
            yBodyRot = getYRot();
            setYHeadRot(getYRot());
        }
    }

    void faceSurfaceTarget(Vec3 heading) {
        entityData.set(SURFACE_MOVEMENT, false);
        faceOnSurface(heading);
    }

    void releaseSurface() {
        if (surfaceDriving) setNoGravity(false);
        surfaceDriving = false;
        surfaceContact = null;
        surfaceNormal = UP;
        gripStepDistance = 0;
        entityData.set(POSTURE, GROUND);
        entityData.set(SURFACE_MOVEMENT, false);
    }

    @Override
    public void travel(Vec3 direction) {
        if (!surfaceDriving || level().isClientSide) super.travel(direction);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide) {
            biteTicks = 8;
            entityData.set(ACTION, BITE);
        }
        return hit;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server && isAlive() && !isNoAi()) {
            long now = server.getGameTime();
            if (nextWeaveTick > now) {
                LumenWork.advance(server, blockPosition(), () -> nextWeaveTick > now, () -> nextWeaveTick--);
            }
        }
        super.tick();
        if (level().isClientSide) updateSurfacePose();
        else if (surfaceDriving && (!isAlive() || isNoAi())) releaseSurface();
    }

    private void updateSurfacePose() {
        previousSurfacePose.set(currentSurfacePose);
        var desired = new Quaternionf().rotationY(Mth.PI - yBodyRot * Mth.DEG_TO_RAD);
        boolean mounted = entityData.get(POSTURE) != GROUND;
        if (mounted) {
            var up = entityData.get(SURFACE_NORMAL);
            var forward = entityData.get(SURFACE_FORWARD);
            var right = new Vector3f(forward).cross(up);
            if (right.lengthSquared() > 1e-5) {
                right.normalize();
                var back = new Vector3f(right).cross(up);
                desired.setFromNormalized(new Matrix3f().setColumn(0, right).setColumn(1, up).setColumn(2, back));
            }
        }
        if (mounted || renderSurfaceTicks > 0) {
            currentSurfacePose.slerp(desired, .53F);
        } else {
            currentSurfacePose.set(desired);
        }
        renderSurfaceTicks = mounted ? 6 : Math.max(0, renderSurfaceTicks - 1);
    }

    public boolean hasSurfacePose() {
        return entityData.get(POSTURE) != GROUND || renderSurfaceTicks > 0;
    }

    public Quaternionf renderSurfacePose(float partialTick) {
        return new Quaternionf(previousSurfacePose).slerp(currentSurfacePose, partialTick);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return entityData.get(ACTION) == IDLE && getTarget() == null ? WeaverSpiders.AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(WeaverSpiders.STEP.get(), .14F, isBaby() ? 1.16F : .95F);
    }

    @Override
    public boolean isFood(ItemStack held) {
        return held.is(Items.STRING);
    }

    @Override
    public boolean canFallInLove() {
        return !stock.isEmpty() && super.canFallInLove();
    }

    @Override
    public boolean canMate(Animal other) {
        return other instanceof WeaverSpider spider && !stock.isEmpty() && !spider.stock.isEmpty() && super.canMate(other);
    }

    @Override
    public WeaverSpider getBreedOffspring(ServerLevel level, AgeableMob parent) {
        return WeaverSpiders.TYPE.get().create(level);
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        if (!(mate instanceof WeaverSpider other) || !canMate(other)) return;
        var event = NeoForge.EVENT_BUS.post(new BabyEntitySpawnEvent(this, mate, getBreedOffspring(level, mate)));
        if (event.isCanceled()) {
            setAge(6000);
            mate.setAge(6000);
            resetLove();
            mate.resetLove();
            return;
        }
        var child = event.getChild();
        if (child == null) return;
        child.setBaby(true);
        child.moveTo(getX(), getY(), getZ(), 0, 0);
        if (child instanceof WeaverSpider juvenile) {
            var egg = WeaverEggBlock.lay(level, blockPosition());
            if (egg == null) return;
            stock.giveHalfTo(juvenile.stock, random);
            other.stock.giveHalfTo(juvenile.stock, random);
            refreshPattern();
            other.refreshPattern();
            juvenile.refreshPattern();
            egg.store(juvenile.stock.save());
        } else if (!level.addFreshEntity(child)) {
            return;
        }
        finalizeSpawnChildFromBreeding(level, mate, child);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.is(WeaverSpiders.MONOCLE.get())) {
            if (player instanceof ServerPlayer serverPlayer) MonocleSnapshot.send(serverPlayer, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.getItem() instanceof WeaverBait bait) {
            if (!level().isClientSide) feedBait(player, held, bait.kind);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.is(WeaverSpiders.COCOON.get())) {
            if (isBaby()) return InteractionResult.PASS;
            if (!level().isClientSide) feedCocoon(player, hand, held);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isBaby() || EnchantmentHelper.getEnchantmentsForCrafting(held).isEmpty()) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        var meal = prepareMeal(held);
        if (meal != null) {
            if (held.getCount() == 1) {
                player.setItemInHand(hand, meal.remainder());
                finishMeal(meal);
            } else if (player.getInventory().add(meal.remainder()) || dropMealRemainder(player, meal.remainder())) {
                held.shrink(1);
                finishMeal(meal);
            }
        }
        return InteractionResult.CONSUME;
    }

    private record Meal(ItemStack remainder, Map<ResourceLocation, Integer> credit) {}

    private void feedCocoon(Player player, InteractionHand hand, ItemStack held) {
        var stored = WeaverCocoon.read(held);
        if (!stored.transferTo(stock)) {
            player.displayClientMessage(Component.translatable("weaver_spider.cocoon.no_transfer"), true);
            return;
        }
        if (stored.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
        else WeaverCocoon.write(held, stored);
        refreshPattern();
        startFeedingAnimation();
    }

    private void feedBait(Player player, ItemStack held, WeaverBait.Kind kind) {
        boolean accepted = !isBaby() && switch (kind) {
            case UNBINDING -> !unbinding;
            case SHUFFLE -> stock.shuffle(random);
            case BREAKTHROUGH -> breakthrough < 3;
            case REDISTRIBUTE -> stock.redistribute();
            case RESERVE -> specialist != null && !reserve;
            case DOUBLE_WEAVE -> !doubleWeave;
        };
        if (!accepted) {
            player.displayClientMessage(Component.translatable("weaver_spider.bait.unavailable"), true);
            return;
        }
        switch (kind) {
            case UNBINDING -> unbinding = true;
            case BREAKTHROUGH -> breakthrough++;
            case RESERVE -> reserve = true;
            case DOUBLE_WEAVE -> doubleWeave = true;
            case SHUFFLE, REDISTRIBUTE -> refreshPattern();
        }
        var name = held.getHoverName();
        if (!player.getAbilities().instabuild) held.shrink(1);
        startFeedingAnimation();
        player.displayClientMessage(Component.translatable("weaver_spider.bait.accepted", name), true);
    }

    private boolean dropMealRemainder(Player player, ItemStack remainder) {
        var drop = new ItemEntity(level(), player.getX(), player.getY() + .25, player.getZ(), remainder);
        drop.setThrower(player);
        drop.setDefaultPickUpDelay();
        return level().addFreshEntity(drop);
    }

    boolean readyToForage() {
        return !isBaby() && feedTicks == 0 && !isInLove() && getTarget() == null;
    }

    boolean canEat(ItemStack held) {
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(held).entrySet()) {
            if (edibleEnchantment(entry.getKey(), entry.getIntValue()) != null) return true;
        }
        return false;
    }

    void eatDropped(ItemEntity item) {
        if (!readyToForage() || !item.isAlive() || !(level() instanceof ServerLevel server)) return;
        var source = item.getItem();
        var meal = prepareMeal(source);
        if (meal == null) return;
        if (source.getCount() == 1) {
            item.setItem(meal.remainder());
        } else {
            // Keep the original stack and the stock intact if the detached remainder cannot enter the world.
            var detached = item.copy();
            detached.setItem(meal.remainder());
            detached.setTarget(item.getTarget());
            var owner = item.getOwner();
            if (owner != null) detached.setThrower(owner);
            if (item.hasPickUpDelay()) detached.setDefaultPickUpDelay();
            if (!server.addFreshEntity(detached)) return;
            item.setItem(source.copyWithCount(source.getCount() - 1));
        }
        finishMeal(meal);
    }

    private ResourceLocation edibleEnchantment(Holder<Enchantment> holder, int level) {
        var key = holder.unwrapKey().orElse(null);
        if (key == null || !unbinding && specialist != null && !specialist.equals(key.location())
                || level > holder.value().getMaxLevel()) return null;
        return stock.canAdd(key.location(), EnchantmentStock.cost(level)) ? key.location() : null;
    }

    private Meal prepareMeal(ItemStack held) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(held);
        var remainder = new ItemEnchantments.Mutable(enchantments);
        var credit = new HashMap<ResourceLocation, Integer>();
        for (var entry : enchantments.entrySet()) {
            int level = entry.getIntValue();
            var id = edibleEnchantment(entry.getKey(), level);
            if (id == null) continue;
            remainder.removeIf(holder -> holder.equals(entry.getKey()));
            credit.put(id, EnchantmentStock.cost(level));
        }
        if (credit.isEmpty()) return null;
        var updated = remainder.toImmutable();
        var result = updated.isEmpty() && held.is(Items.ENCHANTED_BOOK)
                ? held.transmuteCopy(Items.BOOK, 1) : held.copyWithCount(1);
        if (result.is(Items.BOOK)) result.remove(DataComponents.STORED_ENCHANTMENTS);
        EnchantmentHelper.setEnchantments(result, updated);
        return new Meal(result, credit);
    }

    private void finishMeal(Meal meal) {
        meal.credit().forEach(stock::add);
        unbinding = false;
        refreshPattern();
        startFeedingAnimation();
    }

    private void startFeedingAnimation() {
        feedTicks = 36;
        entityData.set(ACTION, FEED);
        getNavigation().stop();
        playSound(WeaverSpiders.FEED.get(), .68F, getVoicePitch());
    }

    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (level() instanceof ServerLevel server && !isBaby() && !shedMolt && isAlive()) {
            shedMolt = true;
            if (server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) spawnAtLocation(WeaverSpiders.MOLT.get());
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        var recovered = new EnchantmentStock();
        stock.snapshot().forEach((id, points) -> recovered.add(id, points / 4));
        spawnAtLocation(WeaverCocoon.pack(recovered));

        var weapon = source.getWeaponItem();
        int looting = weapon == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), weapon);
        int count = random.nextInt(3);
        for (int roll = 0; roll < looting; roll++) {
            if (random.nextBoolean()) count++;
        }
        var limbs = WeaverSpiders.LIMB.toStack(count);
        while (!limbs.isEmpty()) spawnAtLocation(limbs.split(limbs.getMaxStackSize()));
    }

    @Override
    public void aiStep() {
        boolean wasBaby = isBaby();
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) return;
        if (feedTicks > 0 && --feedTicks == 0 && entityData.get(ACTION) == FEED) entityData.set(ACTION, IDLE);
        if (biteTicks > 0 && --biteTicks == 0 && entityData.get(ACTION) == BITE) entityData.set(ACTION, IDLE);
        long today = Math.floorDiv(server.getServer().overworld().getDayTime(), 24000);
        // A newly loaded entity records the current day without replaying unloaded dawns.
        if (!isBaby() && seenDay != Long.MIN_VALUE && today > seenDay && today > growthDay) {
            stock.grow(random, specialist, id -> enchantment(id).isPresent());
            growthDay = today;
            refreshPattern();
        }
        if (seenDay == Long.MIN_VALUE) growthDay = Math.max(today, growthDay);
        if (seenDay == Long.MIN_VALUE || wasBaby && !isBaby()) {
            refreshPattern();
        }
        seenDay = today;
    }

    void setWeaving(boolean weaving) {
        if (weaving && feedTicks == 0) entityData.set(ACTION, WEAVE);
        else if (!weaving && entityData.get(ACTION) == WEAVE) entityData.set(ACTION, IDLE);
    }

    boolean readyToWeave() {
        return readyToForage() && !stock.isEmpty() && level().getGameTime() >= nextWeaveTick;
    }

    boolean hasBookEnchantments() {
        return reserve ? new WeavePlanner(this, breakthrough, true).hasChoices()
                : stock.any(id -> enchantment(id).isPresent());
    }

    WeavePlanner.Book weave(ItemStack source) {
        return new WeavePlanner(this, breakthrough, reserve).weave(source, doubleWeave);
    }

    void finishBook(WeavePlanner.Book book) {
        book.debits().forEach(stock::remove);
        breakthrough = 0;
        reserve = false;
        doubleWeave = false;
        nextWeaveTick = level().getGameTime() + 100;
        refreshPattern();
        playSound(SoundEvents.ENCHANTMENT_TABLE_USE, .7F, 1.15F);
    }

    Optional<Holder.Reference<Enchantment>> enchantment(ResourceLocation id) {
        return registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT, id));
    }

    private void refreshPattern() {
        var displayed = stock.dominant(id -> enchantment(id).isPresent());
        specialist = isBaby() ? null : displayed;
        var pattern = displayed == null ? WeaverPattern.ORDINARY
                : enchantment(displayed).map(WeaverPattern::classify).orElse(WeaverPattern.UNKNOWN);
        entityData.set(PATTERN, pattern.ordinal());
    }

    public WeaverPattern pattern() {
        return WeaverPattern.byId(entityData.get(PATTERN));
    }

    Map<ResourceLocation, Integer> points() {
        return stock.snapshot();
    }

    void inheritPoints(CompoundTag stored) {
        stock.load(stored);
        refreshPattern();
    }

    ResourceLocation specialist() {
        return specialist;
    }

    CompoundTag activeBaits() {
        var baits = new CompoundTag();
        if (unbinding) baits.putBoolean("Unbinding", true);
        if (breakthrough > 0) baits.putInt("Breakthrough", breakthrough);
        if (reserve) baits.putBoolean("Reserve", true);
        if (doubleWeave) baits.putBoolean("DoubleWeave", true);
        return baits;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.put("EnchantmentPoints", stock.save());
        if (specialist != null) nbt.putString("Specialist", specialist.toString());
        nbt.putLong("LastWeaverGrowthDay", growthDay);
        nbt.putLong("NextWeaveTick", nextWeaveTick);
        nbt.putBoolean("ShedMolt", shedMolt);
        if (surfaceDriving && isNoGravity()) nbt.putBoolean("WeaverSurfaceGrip", true);
        var baits = activeBaits();
        if (!baits.isEmpty()) nbt.put("WeaverBaits", baits);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        shedMolt = nbt.getBoolean("ShedMolt");
        super.readAdditionalSaveData(nbt);
        if (nbt.getBoolean("WeaverSurfaceGrip")) setNoGravity(false);
        stock.load(nbt.getCompound("EnchantmentPoints"));
        growthDay = nbt.contains("LastWeaverGrowthDay", Tag.TAG_LONG) ? nbt.getLong("LastWeaverGrowthDay") : Long.MIN_VALUE;
        nextWeaveTick = nbt.getLong("NextWeaveTick");
        var baits = nbt.getCompound("WeaverBaits");
        unbinding = baits.getBoolean("Unbinding");
        breakthrough = Math.clamp(baits.getInt("Breakthrough"), 0, 3);
        reserve = baits.getBoolean("Reserve");
        doubleWeave = baits.getBoolean("DoubleWeave");
        seenDay = Long.MIN_VALUE;
        refreshPattern();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 3, state -> switch (entityData.get(ACTION)) {
            case FEED -> state.setAndContinue(FEED_ANIMATION);
            case WEAVE -> state.setAndContinue(WEAVE_ANIMATION);
            case BITE -> state.setAndContinue(BITE_ANIMATION);
            default -> state.setAndContinue(switch (entityData.get(POSTURE)) {
                case WALL -> entityData.get(SURFACE_MOVEMENT) ? WALL_ANIMATION : GRIP_ANIMATION;
                case CEILING -> entityData.get(SURFACE_MOVEMENT) ? CEILING_ANIMATION : GRIP_ANIMATION;
                case TURN -> TURN_ANIMATION;
                default -> state.isMoving() || entityData.get(SURFACE_MOVEMENT) ? WALK_ANIMATION : IDLE_ANIMATION;
            });
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }
}
