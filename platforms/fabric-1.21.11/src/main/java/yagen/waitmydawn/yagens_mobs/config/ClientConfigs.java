package yagen.waitmydawn.yagens_mobs.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class ClientConfigs {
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
    private static volatile CommentedConfig active = CommentedConfig.inMemory();
    public enum ProgressPosition { LEFT, SURROUND }

    private static final FabricConfig.Value<String> PROGRESS = new FabricConfig.Value<>("hearthclawProgressPosition", "LEFT",
            raw -> raw instanceof String value && "SURROUND".equalsIgnoreCase(value) ? "SURROUND" : "LEFT",
            "Cooking progress in the Hearthclaw Crab bubble. LEFT puts a compact ring before the dish. SURROUND draws a ring around it.");
    public static final Supplier<ProgressPosition> HEARTHCLAW_PROGRESS_POSITION = () ->
            "SURROUND".equalsIgnoreCase(PROGRESS.value(active)) ? ProgressPosition.SURROUND : ProgressPosition.LEFT;

    public static final Supplier<Boolean> SAND_TRAILS = () -> TRAILS.value(active);
    public static final Supplier<Double> VELOCIPOD_MAX_CAMERA_PULLBACK = () -> PULLBACK.value(active);

    public static final Supplier<String> KAVAT_SORT_ORDER = () -> KAVAT_ORDER.value(active);

    public enum PlateDisplay { FLAT, UPRIGHT }

    private static final FabricConfig.Value<String> PLATE_DISPLAY = new FabricConfig.Value<>("hearthclawPlateDisplay", "FLAT",
            raw -> raw instanceof String value && "UPRIGHT".equalsIgnoreCase(value) ? "UPRIGHT" : "FLAT",
            "Food display on serving plates. FLAT stacks items on the plate. UPRIGHT faces the camera.");
    public static final Supplier<PlateDisplay> HEARTHCLAW_PLATE_DISPLAY =
            () -> PlateDisplay.valueOf(PLATE_DISPLAY.value(active));
    private static final FabricConfig.Value<List<String>> HEARTHCLAW_FAVORITES = new FabricConfig.Value<>(
            "hearthclawFavoriteDishes", List.of(),
            raw -> raw instanceof List<?> values ? values.stream().filter(String.class::isInstance).map(String.class::cast)
                    .filter(id -> Identifier.tryParse(id) != null).toList() : List.of(),
            "Item identifiers pinned to the top of the kitchen dish list.");
    private static final List<FabricConfig.Value<?>> SETTINGS = List.of(TRAILS, PULLBACK, KAVAT_ORDER, PROGRESS, PLATE_DISPLAY, HEARTHCLAW_FAVORITES);

    private ClientConfigs() {
    }

    public static void reload() {
        active = FabricConfig.load(path(), SETTINGS);
    }

    public static List<String> hearthclawFavorites() {
        return HEARTHCLAW_FAVORITES.value(active);
    }

    public static void setHearthclawFavorites(List<String> favorites) {
        active = FabricConfig.load(path(), SETTINGS, file -> {
            file.set(HEARTHCLAW_FAVORITES.key(), favorites);
            return true;
        });
    }

    public static PlateDisplay togglePlateDisplay() {
        PlateDisplay next = HEARTHCLAW_PLATE_DISPLAY.get() == PlateDisplay.FLAT ? PlateDisplay.UPRIGHT : PlateDisplay.FLAT;
        active = FabricConfig.load(path(), SETTINGS, file -> {
            file.set(PLATE_DISPLAY.key(), next.name());
            return true;
        });
        return next;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(ModIdentity.CLIENT_CONFIG);
    }
}
