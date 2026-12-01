package yagen.waitmydawn.yagens_mobs.entity.vulture;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class LongFeatherArrow extends AbstractArrow {
    private static final int FLAT_FLIGHT_TICKS = 40;
    private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(
            LongFeatherArrow.class, EntityDataSerializers.BOOLEAN);
    private int flightTicks;
    @Nullable private Vec3 shotOrigin;
    @Nullable private Identifier shotDimension;
    private long shotDeadline;

    public LongFeatherArrow(EntityType<? extends LongFeatherArrow> type, Level level) {
        super(type, level);
    }

    LongFeatherArrow(Level level, LivingEntity owner, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntities.LONG_FEATHER_ARROW.get(), owner, level, ammo.copyWithCount(1), weapon);
        if (owner instanceof ServerPlayer) {
            shotOrigin = position();
            shotDimension = level.dimension().identifier();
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
        if (!level().isClientSide() && !isInGround() && flightTicks < FLAT_FLIGHT_TICKS
                && ++flightTicks == FLAT_FLIGHT_TICKS) {
            entityData.set(FALLING, true);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (shotOrigin != null && level().dimension().identifier().equals(shotDimension)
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
    protected void addAdditionalSaveData(ValueOutput tag) {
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
    protected void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = Math.clamp(tag.getIntOr("FlightTicks", 0), 0, FLAT_FLIGHT_TICKS);
        shotOrigin = tag.read("ShotX", com.mojang.serialization.Codec.DOUBLE).map(x -> new Vec3(x, tag.getDoubleOr("ShotY", 0), tag.getDoubleOr("ShotZ", 0))).orElse(null);
        shotDimension = Identifier.tryParse(tag.getStringOr("ShotDimension", ""));
        shotDeadline = tag.getLongOr("ShotDeadline", 0);
        entityData.set(FALLING, flightTicks == FLAT_FLIGHT_TICKS);
    }
}
