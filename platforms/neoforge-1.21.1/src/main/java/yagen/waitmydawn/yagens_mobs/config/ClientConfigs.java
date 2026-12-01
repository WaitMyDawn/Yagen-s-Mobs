package yagen.waitmydawn.yagens_mobs.config;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfigs {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue SAND_TRAILS = BUILDER
            .comment("Show the sand trail of a burrowing Desert Skate near the surface.")
            .define("sandTrails", true);
    public static final ModConfigSpec.DoubleValue VELOCIPOD_MAX_CAMERA_PULLBACK = BUILDER
            .comment("Maximum extra rear camera distance when riding a Velocipod at sprint speed. Set to 0 to disable.")
            .defineInRange("velocipodMaxCameraPullback", 4.0, 0.0, 16.0);
    public static final ModConfigSpec.ConfigValue<String> KAVAT_SORT_ORDER = BUILDER
            .comment("Field guide dictionary sort. Use breed, coat, ear and tail once each, separated by commas.")
            .define("kavatGuideSortOrder", "breed,coat,ear,tail", value -> {
                if (!(value instanceof String s)) return false;
                var fields = java.util.Arrays.stream(s.split(",", -1)).map(String::trim).toList();
                return fields.size() == 4 && fields.containsAll(java.util.List.of("breed","coat","ear","tail"));
            });
    public enum CookingProgressPosition { LEFT, SURROUND }

    public static final ModConfigSpec.EnumValue<CookingProgressPosition> HEARTHCLAW_PROGRESS_POSITION = BUILDER
            .comment("Cooking progress in the Hearthclaw Crab bubble. LEFT puts a compact ring before the dish. SURROUND draws a ring around it.")
            .defineEnum("hearthclawProgressPosition", CookingProgressPosition.LEFT);
    public enum PlateDisplay { FLAT, UPRIGHT }

    public static final ModConfigSpec.EnumValue<PlateDisplay> HEARTHCLAW_PLATE_DISPLAY = BUILDER
            .comment("Food display on serving plates. FLAT stacks items on the plate. UPRIGHT faces the camera.")
            .defineEnum("hearthclawPlateDisplay", PlateDisplay.FLAT);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> HEARTHCLAW_FAVORITES = BUILDER
            .comment("Item identifiers pinned to the top of the kitchen dish list.")
            .defineListAllowEmpty("hearthclawFavoriteDishes", List.of(), () -> "minecraft:bread",
                    value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfigs() {
    }
}
