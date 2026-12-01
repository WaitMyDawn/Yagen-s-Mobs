package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenAwards;

public final class ServingPlates {
    private static final String ID = "hearthclaw_plate";
    private static final int RANGE = 8;
    private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, HearthclawCrabs.id(ID));
    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, HearthclawCrabs.id(ID));
    private static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, HearthclawCrabs.id(ID));

    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY,
            new ServingPlateBlock(BlockBehaviour.Properties.of().setId(BLOCK_KEY)
                    .strength(.25F).sound(SoundType.DECORATED_POT).noOcclusion()));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
            new ServingPlateItem(BLOCK, new Item.Properties().setId(ITEM_KEY).useBlockDescriptionPrefix()));
    public static final BlockEntityType<ServingPlate> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            HearthclawCrabs.id(ID), FabricBlockEntityTypeBuilder.create(ServingPlate::new, BLOCK).build());
    static final DataComponentType<List<Float>> FOOD_YAWS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            HearthclawCrabs.id("plate_food_yaws"), DataComponentType.<List<Float>>builder().persistent(ServingPlate.YAW_CODEC).build());

    private ServingPlates() {}

    public static void register() {
        registerPoi(POI, BLOCK);
        // Equipment callbacks can handle arbitrary crouch clicks. Discriminate plates first.
        var phase = HearthclawCrabs.id(ID);
        UseBlockCallback.EVENT.addPhaseOrdering(phase, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(phase, (player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!player.isShiftKeyDown() || !player.mayBuild() || !level.mayInteract(player, pos)
                    || !(level.getBlockEntity(pos) instanceof ServingPlate plate)) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                ItemStack packed = plate.pack();
                if (level.removeBlock(pos, false)) ServingPlateBlock.giveItem(player, packed);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static void registerPoi(ResourceKey<PoiType> key, Block block) {
        PointOfInterestHelper.register(key.identifier(), 0, 1, block);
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
