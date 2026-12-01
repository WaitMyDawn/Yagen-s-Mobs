package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenAwards;

public final class ServingPlates {
    private static final ResourceLocation ID = HearthclawCrabs.id("hearthclaw_plate");
    private static final int RANGE = 8;
    private static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, ID);
    private static final ServingPlateBlock BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID,
            new ServingPlateBlock(BlockBehaviour.Properties.of().strength(.25F)
                    .sound(SoundType.DECORATED_POT).noOcclusion()));

    public static final Supplier<Item> ITEM = registered(BuiltInRegistries.ITEM, ID,
            new ServingPlateItem(BLOCK, new Item.Properties()));
    public static final Supplier<BlockEntityType<ServingPlate>> ENTITY = registered(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, ID, FabricBlockEntityTypeBuilder.create(ServingPlate::new, BLOCK).build());
    static final Supplier<DataComponentType<List<Float>>> FOOD_YAWS = registered(BuiltInRegistries.DATA_COMPONENT_TYPE,
            HearthclawCrabs.id("plate_food_yaws"),
            DataComponentType.<List<Float>>builder().persistent(Codec.FLOAT.listOf(0, ServingPlate.CAPACITY)).build());

    private ServingPlates() {}

    private static <R, T extends R> Supplier<T> registered(Registry<R> registry, ResourceLocation id, T value) {
        Registry.register(registry, id, value);
        return () -> value;
    }

    public static void register() {
        PointOfInterestHelper.register(ID, 0, 1, BLOCK);
        // A plate pickup takes priority over broad sneak interactions such as dismounting a shoulder pet.
        UseBlockCallback.EVENT.addPhaseOrdering(ID, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(ID, (player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!player.isShiftKeyDown() || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)
                    || !(level.getBlockEntity(pos) instanceof ServingPlate plate)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                ItemStack packed = plate.pack();
                if (level.removeBlock(pos, false)) player.getInventory().placeItemBackInInventory(packed);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    public record Delivery(ItemStack remainder, Runnable publish) {}

    private record Portion(ServingPlate plate, int count) {}

    public static Delivery prepareDelivery(ServerLevel level, BlockPos kitchen, Vec3 servedFrom, ItemStack meal) {
        var plates = level.getPoiManager().findAll(type -> type.is(POI), level::hasChunkAt,
                        kitchen, RANGE, PoiManager.Occupancy.ANY)
                .sorted(Comparator.<BlockPos>comparingDouble(kitchen::distSqr).thenComparing(BlockPos::compareTo))
                .map(level::getBlockEntity).filter(ServingPlate.class::isInstance).map(ServingPlate.class::cast)
                .filter(plate -> plate.space() > 0).iterator();
        int remaining = meal.getCount();
        var portions = new ArrayList<Portion>();
        while (remaining > 0 && plates.hasNext()) {
            ServingPlate plate = plates.next();
            int count = Math.min(remaining, plate.space());
            portions.add(new Portion(plate, count));
            remaining -= count;
        }
        return new Delivery(meal.copyWithCount(remaining), () -> {
            var steward = KitchenAwards.steward(level.getBlockEntity(kitchen));
            for (Portion part : portions) {
                part.plate().add(meal, part.count(), servedFrom, true);
                if (steward != null && part.plate().hasNineChefDishes())
                    CreatureAdvancements.NINE_DISHES.award(level, steward);
            }
        });
    }
}
