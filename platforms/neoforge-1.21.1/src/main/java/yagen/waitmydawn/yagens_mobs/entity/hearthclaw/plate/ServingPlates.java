package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenAwards;

public final class ServingPlates {
    private static final String ID = "hearthclaw_plate";
    private static final int RANGE = 8;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, ModIdentity.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ModIdentity.ID);

    static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Float>>> FOOD_YAWS =
            COMPONENTS.register("plate_food_yaws",
                    () -> DataComponentType.<List<Float>>builder().persistent(Codec.FLOAT.listOf(0, ServingPlate.CAPACITY)).build());

    private static final DeferredBlock<ServingPlateBlock> BLOCK =
            BLOCKS.register(ID, () -> new ServingPlateBlock(BlockBehaviour.Properties.of()
                    .strength(.25F).sound(SoundType.DECORATED_POT).noOcclusion()));
    public static final DeferredItem<Item> ITEM =
            ITEMS.register(ID, () -> new ServingPlateItem(BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServingPlate>> ENTITY =
            ENTITIES.register(ID, () -> BlockEntityType.Builder.of(ServingPlate::new, BLOCK.get()).build(null));
    private static final DeferredHolder<PoiType, PoiType> POI = POIS.register(ID,
            () -> new PoiType(Set.copyOf(BLOCK.get().getStateDefinition().getPossibleStates()), 0, 1));

    private ServingPlates() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        POIS.register(bus);
        COMPONENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ServingPlates::packOnSneak);
    }

    private static void packOnSneak(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        var level = player.level();
        var pos = event.getPos();
        if (!player.isShiftKeyDown() || !player.mayBuild() || !level.mayInteract(player, pos)
                || !(level.getBlockEntity(pos) instanceof ServingPlate plate)) return;
        if (!level.isClientSide) {
            ItemStack packed = plate.pack();
            if (level.removeBlock(pos, false)) player.getInventory().placeItemBackInInventory(packed);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    public record Delivery(ItemStack remainder, Runnable publish) {}

    private record Portion(ServingPlate plate, int count) {}

    public static Delivery prepareDelivery(ServerLevel level, BlockPos kitchen, Vec3 servedFrom, ItemStack meal) {
        var plates = level.getPoiManager().findAll(type -> type.is(POI.getKey()), level::hasChunkAt,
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
