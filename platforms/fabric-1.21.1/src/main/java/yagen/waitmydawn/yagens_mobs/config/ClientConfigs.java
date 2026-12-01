package yagen.waitmydawn.yagens_mobs.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class ClientConfigs {
    public enum CookingProgressPosition { LEFT, SURROUND }
    public enum PlateDisplay { FLAT, UPRIGHT }

    private static final FabricConfig.Value<String> HEARTHCLAW_PROGRESS = new FabricConfig.Value<>(
            "hearthclawProgressPosition", CookingProgressPosition.LEFT.name(), value -> {
                if (!(value instanceof String name)) return CookingProgressPosition.LEFT.name();
                for (var position : CookingProgressPosition.values()) {
                    if (position.name().equalsIgnoreCase(name)) return position.name();
                }
                return CookingProgressPosition.LEFT.name();
            }, "Position of the Hearthclaw Crab cooking progress ring: LEFT or SURROUND.");
    private static final FabricConfig.Value<String> PLATE_DISPLAY = new FabricConfig.Value<>(
            "hearthclawPlateDisplay", PlateDisplay.FLAT.name(), value ->
            value instanceof String name && PlateDisplay.UPRIGHT.name().equalsIgnoreCase(name)
                    ? PlateDisplay.UPRIGHT.name() : PlateDisplay.FLAT.name(),
            "Food display on serving plates. FLAT stacks items on the plate. UPRIGHT faces the camera.");
    private static final FabricConfig.Value<Boolean> TRAILS = FabricConfig.flag(
            "sandTrails", true, "Show the sand trail of a burrowing Desert Skate.");
    private static final FabricConfig.Value<Double> PULLBACK = FabricConfig.decimal(
            "velocipodMaxCameraPullback", 4, 0, 16, "Maximum extra rear camera distance while riding a Velocipod.");
    private static final String DEFAULT_KAVAT_ORDER = "breed,coat,ear,tail";
    private static final FabricConfig.Value<String> KAVAT_ORDER = new FabricConfig.Value<>(
            "kavatGuideSortOrder", DEFAULT_KAVAT_ORDER, value ->
                    value instanceof String s && java.util.Arrays.stream(s.split(",", -1))
                    .map(String::trim).collect(java.util.stream.Collectors.toSet())
                    .equals(java.util.Set.of("breed", "coat", "ear", "tail"))
                    && s.split(",", -1).length == 4 ? s : DEFAULT_KAVAT_ORDER,
            "Field guide dictionary sort. Use breed, coat, ear and tail once each, separated by commas.");
    private static final FabricConfig.Value<List<String>> HEARTHCLAW_FAVORITES = new FabricConfig.Value<>(
            "hearthclawFavoriteDishes", List.of(), value -> value instanceof List<?> dishes
                    ? dishes.stream().filter(String.class::isInstance).map(String.class::cast)
                            .filter(id -> ResourceLocation.tryParse(id) != null).toList()
                    : List.of(),
            "Item identifiers pinned to the top of the kitchen dish list.");
    private static final List<FabricConfig.Value<?>> SETTINGS =
            List.of(TRAILS, PULLBACK, KAVAT_ORDER, HEARTHCLAW_PROGRESS, PLATE_DISPLAY, HEARTHCLAW_FAVORITES);
    private static volatile CommentedConfig active = CommentedConfig.inMemory();
    public static final Supplier<Boolean> SAND_TRAILS = () -> TRAILS.value(active);
    public static final Supplier<Double> VELOCIPOD_MAX_CAMERA_PULLBACK = () -> PULLBACK.value(active);

    public static final Supplier<String> KAVAT_SORT_ORDER = () -> KAVAT_ORDER.value(active);

    public static final Supplier<CookingProgressPosition> HEARTHCLAW_PROGRESS_POSITION =
            () -> CookingProgressPosition.valueOf(HEARTHCLAW_PROGRESS.value(active));
    public static final Supplier<PlateDisplay> HEARTHCLAW_PLATE_DISPLAY =
            () -> PlateDisplay.valueOf(PLATE_DISPLAY.value(active));

    private ClientConfigs() {
    }

    public static void reload() {
        active = FabricConfig.load(configPath(), SETTINGS);
    }

    public static void setPlateDisplay(PlateDisplay mode) {
        active = FabricConfig.load(configPath(), SETTINGS, config -> {
            if (mode.name().equals(config.get(PLATE_DISPLAY.key()))) return false;
            config.set(PLATE_DISPLAY.key(), mode.name());
            config.setComment(PLATE_DISPLAY.key(), PLATE_DISPLAY.comment());
            return true;
        });
    }

    public static List<String> hearthclawFavoriteDishes() {
        return HEARTHCLAW_FAVORITES.value(active);
    }

    public static void setHearthclawFavoriteDishes(List<String> dishes) {
        active = FabricConfig.load(configPath(), SETTINGS, config -> {
            if (dishes.equals(HEARTHCLAW_FAVORITES.value(config))) return false;
            config.set(HEARTHCLAW_FAVORITES.key(), List.copyOf(dishes));
            config.setComment(HEARTHCLAW_FAVORITES.key(), HEARTHCLAW_FAVORITES.comment());
            return true;
        });
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(ModIdentity.CLIENT_CONFIG);
    }
}
