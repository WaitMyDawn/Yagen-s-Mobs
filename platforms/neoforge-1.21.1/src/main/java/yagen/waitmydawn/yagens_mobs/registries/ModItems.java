package yagen.waitmydawn.yagens_mobs.registries;

import java.util.function.Supplier;
import java.util.Map;
import java.util.EnumMap;
import java.util.ArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.AirBladderItem;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.AirBladderVariants;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.BubbleSalamanderColor;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacocks;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFishBucket;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFishes;
import yagen.waitmydawn.yagens_mobs.entity.velocipod.VelocipodWingCase;
import yagen.waitmydawn.yagens_mobs.guide.FieldGuide;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.BubbleSalamanderBucket;
import yagen.waitmydawn.yagens_mobs.entity.rockhanger.RockHangerSpawnEgg;
import yagen.waitmydawn.yagens_mobs.entity.rockhanger.silk.SilkLauncher;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.CargoTongs;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.MailBag;
import yagen.waitmydawn.yagens_mobs.entity.vulture.LongFeatherArrowItem;
import yagen.waitmydawn.yagens_mobs.entity.weasel.SnowcacheFur;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModIdentity.ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ModIdentity.ID);

    // Keep the item ID stable when a world temporarily runs without Patchouli.
    public static final DeferredItem<FieldGuide> FIELD_GUIDE = ITEMS.register("field_guide", FieldGuide::new);

    public static final DeferredItem<Item> RAW_DESERT_SKATE = ITEMS.registerSimpleItem("raw_desert_skate",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.25F).build()));
    public static final DeferredItem<Item> COOKED_DESERT_SKATE = ITEMS.registerSimpleItem("cooked_desert_skate",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.5F).build()));
    public static final DeferredItem<DeferredSpawnEggItem> DESERT_SKATE_SPAWN_EGG = ITEMS.register("desert_skate_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.DESERT_SKATE, 0xA86B37, 0x42766B, new Item.Properties()));
    public static final DeferredItem<BlockItem> VULTURE_POST = ITEMS.registerSimpleBlockItem(ModBlocks.VULTURE_POST);
    public static final DeferredItem<CargoTongs> CARGO_TONGS = ITEMS.register("cargo_tongs",
            () -> new CargoTongs(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CONDROC_FLIGHT_FEATHER = ITEMS.registerSimpleItem("condroc_flight_feather");
    public static final DeferredItem<LongFeatherArrowItem> LONG_FEATHER_ARROW = ITEMS.register("long_feather_arrow",
            () -> new LongFeatherArrowItem(new Item.Properties()));
    public static final DeferredItem<SnowcacheFur> SNOWCACHE_FUR = ITEMS.register("snowcache_fur",
            () -> new SnowcacheFur(new Item.Properties()));
    public static final DeferredItem<Item> SALVAGE_RAY_MOLT = ITEMS.registerSimpleItem("salvage_ray_molt");
    public static final DeferredItem<MailBag> MAIL_BAG = ITEMS.register("mail_bag",
            () -> new MailBag(new Item.Properties().stacksTo(1).fireResistant()));
    public static final DeferredItem<DeferredSpawnEggItem> VULTURE_SPAWN_EGG = ITEMS.register("condroc_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.VULTURE, 0x524839, 0xE0AE76, new Item.Properties()));
    public static final DeferredItem<Item> ROCK_SILK = ITEMS.registerSimpleItem("rock_silk");
    public static final DeferredItem<Item> ROCK_SILK_SPOOL = ITEMS.registerSimpleItem("rock_silk_spool");
    public static final DeferredItem<SilkLauncher> SILK_LAUNCHER = ITEMS.register("silk_launcher",
            () -> new SilkLauncher(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<RockHangerSpawnEgg> ROCK_HANGER_SPAWN_EGG = ITEMS.register("rock_hanger_spawn_egg",
            () -> new RockHangerSpawnEgg(new Item.Properties()));
    public static final DeferredItem<BubbleSalamanderBucket> BUBBLE_SALAMANDER_BUCKET = ITEMS.register("bubble_salamander_bucket",
            () -> new BubbleSalamanderBucket(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DeferredSpawnEggItem> BUBBLE_SALAMANDER_SPAWN_EGG = ITEMS.register("bubble_salamander_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BUBBLE_SALAMANDER, 0x1E5054, 0x87C69B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> VELOCIPOD_SPAWN_EGG = ITEMS.register("velocipod_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.VELOCIPOD, 0x574659, 0x76A59A, new Item.Properties()));
    public static final DeferredItem<VelocipodWingCase> VELOCIPOD_WING_CASE = ITEMS.register("velocipod_wing_case",
            () -> new VelocipodWingCase(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<VelocipodWingCase.Whistle> VELOCIPOD_WHISTLE = ITEMS.register("velocipod_whistle",
            () -> new VelocipodWingCase.Whistle(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<VelocipodWingCase.WhistleRecipe>>
            VELOCIPOD_WHISTLE_RECIPE = RECIPE_SERIALIZERS.register("velocipod_whistle",
                    () -> new SimpleCraftingRecipeSerializer<>(VelocipodWingCase.WhistleRecipe::new));
    public static final DeferredItem<CoralFishBucket> CORAL_FISH_BUCKET = ITEMS.register("coral_fish_bucket",
            () -> new CoralFishBucket(CoralFishes.TYPE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> YAGENS_MOBS = TABS.register("yagens_mobs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.yagens_mobs"))
                    .icon(() -> COOKED_DESERT_SKATE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> ITEMS.getEntries().stream()
                            .filter(entry -> entry != ModItems.AIR_BLADDER)
                            .filter(entry -> entry != FIELD_GUIDE || FieldGuide.isAvailable())
                            .map(DeferredHolder::get)
                            .forEach(output::accept))
                    .build());

    public static final DeferredItem<BlockItem> KAVAT_INCUBATOR = ITEMS.registerSimpleBlockItem(ModBlocks.INCUBATOR);
    public static final DeferredItem<Item> KAVAT_CODE = ITEMS.registerSimpleItem("kavat_genetic_code");
    public static final DeferredItem<Item> KAVAT_TEMPLATE = ITEMS.register("kavat_imprint", () -> new Item(new Item.Properties()) {
        @Override public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
            return stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)
                    ? super.getName(stack) : net.minecraft.network.chat.Component.translatable("kavat.blank_imprint");
        }
    });
    public static final DeferredItem<Item> KAVAT_EXTRACTOR = ITEMS.registerSimpleItem("kavat_extractor");
    public static final DeferredItem<DeferredSpawnEggItem> COLLECTOR_EGG = ITEMS.register("collector_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.COLLECTOR, 0x978883, 0x78904c, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> KAVAT_EGG = ITEMS.register("kavat_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.KAVAT, 0x435563, 0xa6d7da, new Item.Properties()));
    public static final DeferredItem<BlockItem> AIR_BLADDER = ITEMS.register("air_bladder",
            () -> new AirBladderItem(ModBlocks.AIR_BLADDER.get(), new Item.Properties()));
    public static final Map<BubbleSalamanderColor, Supplier<BlockItem>> AIR_BLADDERS = registerBladders();

    private static Map<BubbleSalamanderColor, Supplier<BlockItem>> registerBladders() {
        var variants = new EnumMap<BubbleSalamanderColor, Supplier<BlockItem>>(BubbleSalamanderColor.class);
        for (var color : BubbleSalamanderColor.values()) {
            variants.put(color, ITEMS.register(AirBladderVariants.path(color),
                    () -> new AirBladderItem(ModBlocks.AIR_BLADDERS.get(color).get(), new Item.Properties())));
        }
        return java.util.Collections.unmodifiableMap(variants);
    }

    private ModItems() {
    }
    private static int windBookRank(ItemStack stack) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet();
        return enchantments.size() == 1 ? Peacocks.windEnchantmentOrder(enchantments.iterator().next()) : 0;
    }

    private static void orderCreativeTab(BuildCreativeModeTabContentsEvent event) {
        var order = CreativeTabOrder.forTab(event.getTab(), ModItems::windBookRank);
        if (order == null) return;
        var stacks = new ArrayList<>(event.getParentEntries());
        stacks.sort(order);
        var visibility = CreativeModeTab.TabVisibility.PARENT_TAB_ONLY;
        stacks.forEach(stack -> event.remove(stack, visibility));
        stacks.forEach(stack -> event.accept(stack, visibility));
    }

    private static void addToolBuckets(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) return;
        var visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
        var salamander = BUBBLE_SALAMANDER_BUCKET.toStack();
        event.insertAfter(new ItemStack(Items.TADPOLE_BUCKET), salamander, visibility);
        event.insertAfter(salamander, CORAL_FISH_BUCKET.toStack(), visibility);
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(ModItems::addToolBuckets);
        modBus.addListener(EventPriority.LOWEST, ModItems::orderCreativeTab);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(
                () -> DispenserBlock.registerProjectileBehavior(LONG_FEATHER_ARROW.get())));
    }
}
