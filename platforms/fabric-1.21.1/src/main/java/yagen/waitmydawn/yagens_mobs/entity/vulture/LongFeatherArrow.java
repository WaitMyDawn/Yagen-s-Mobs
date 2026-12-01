package yagen.waitmydawn.yagens_mobs.entity.vulture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class LongFeatherArrow extends AbstractArrow {
    private static final int FLAT_FLIGHT_TICKS = 40;
    private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(
            LongFeatherArrow.class, EntityDataSerializers.BOOLEAN);
    private int flightTicks;
    @Nullable private Vec3 shotOrigin;
    @Nullable private ResourceLocation shotDimension;
    private long shotDeadline;

    public LongFeatherArrow(EntityType<? extends LongFeatherArrow> type, Level level) {
        super(type, level);
    }

    LongFeatherArrow(Level level, LivingEntity owner, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntities.LONG_FEATHER_ARROW.get(), owner, level, ammo.copyWithCount(1), weapon);
        if (owner instanceof ServerPlayer) {
            shotOrigin = position();
            shotDimension = level.dimension().location();
            shotDeadline = level.getGameTime() + FLAT_FLIGHT_TICKS;
        }
    }

    LongFeatherArrow(Level level, double x, double y, double z, ItemStack ammo) {
        super(ModEntities.LONG_FEATHER_ARROW.get(), x, y, z, level, ammo.copyWithCount(1), null);
        pickup = Pickup.ALLOWED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FALLING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !inGround && flightTicks < FLAT_FLIGHT_TICKS
                && ++flightTicks == FLAT_FLIGHT_TICKS) {
            entityData.set(FALLING, true);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (shotOrigin != null && level().dimension().location().equals(shotDimension)
                && level().getGameTime() < shotDeadline && flightTicks < FLAT_FLIGHT_TICKS && hit.getEntity() instanceof LivingEntity
                && getOwner() instanceof ServerPlayer player && hit.getLocation().distanceToSqr(shotOrigin) > 64 * 64) {
            CreatureAdvancements.FLAT_ARROW.award(player);
            shotOrigin = null;
        }
    }

    @Override
    protected double getDefaultGravity() {
        return entityData.get(FALLING) ? super.getDefaultGravity() * 0.5 : 0;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.LONG_FEATHER_ARROW.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlightTicks", flightTicks);
        if (shotOrigin != null && shotDimension != null && level().getGameTime() < shotDeadline) {
            tag.putDouble("ShotX", shotOrigin.x);
            tag.putDouble("ShotY", shotOrigin.y);
            tag.putDouble("ShotZ", shotOrigin.z);
            tag.putString("ShotDimension", shotDimension.toString());
            tag.putLong("ShotDeadline", shotDeadline);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = Math.clamp(tag.getInt("FlightTicks"), 0, FLAT_FLIGHT_TICKS);
        entityData.set(FALLING, flightTicks == FLAT_FLIGHT_TICKS);
        shotOrigin = tag.contains("ShotX") ? new Vec3(tag.getDouble("ShotX"), tag.getDouble("ShotY"), tag.getDouble("ShotZ")) : null;
        shotDimension = ResourceLocation.tryParse(tag.getString("ShotDimension"));
        shotDeadline = tag.getLong("ShotDeadline");
    }
}
