package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenAwards;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class ServingPlates {
    private static final String ID = "hearthclaw_plate";
    private static final int RANGE = 8;
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(ForgeRegistries.POI_TYPES, ModIdentity.ID);

    private static final RegistryObject<ServingPlateBlock> BLOCK =
            BLOCKS.register(ID, () -> new ServingPlateBlock(BlockBehaviour.Properties.of()
                    .strength(.25F).sound(SoundType.DECORATED_POT).noOcclusion()));
    public static final RegistryObject<Item> ITEM =
            ITEMS.register(ID, () -> new ServingPlateItem(BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ServingPlate>> ENTITY =
            ENTITIES.register(ID, () -> BlockEntityType.Builder.of(ServingPlate::new, BLOCK.get()).build(null));
    private static final RegistryObject<PoiType> POI = POIS.register(ID,
            () -> new PoiType(Set.copyOf(BLOCK.get().getStateDefinition().getPossibleStates()), 0, 1));

    private ServingPlates() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        POIS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, ServingPlates::packOnSneak);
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
