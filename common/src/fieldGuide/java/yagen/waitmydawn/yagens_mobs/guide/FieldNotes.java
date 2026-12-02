package yagen.waitmydawn.yagens_mobs.guide;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.*;
import yagen.waitmydawn.yagens_mobs.entity.collector.Collector;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.*;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrab;
import yagen.waitmydawn.yagens_mobs.entity.kavat.*;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacock;
import yagen.waitmydawn.yagens_mobs.entity.salvage.SalvageRay;
import yagen.waitmydawn.yagens_mobs.entity.velocipod.Velocipod;
import yagen.waitmydawn.yagens_mobs.entity.weasel.SnowcacheWeasel;

public final class FieldNotes {
    public static final List<String> SPECIES = readSpecies();
    private static final Map<String, Forms> PLATFORM_FORMS = new HashMap<>();
    private static final String CRAB = "hearthclaw_crab";
    private static final int CRAB_STAGES = 6;
    private static final List<String> CRAB_FORMS = crabForms();
    private static final List<String> PEACOCK_FORMS = List.of("adult/male", "adult/female", "young");
    private static final Map<String, String> LEGACY_CRAB_FORMS = legacyCrabForms();

    private record Forms(List<String> keys, Function<Mob, List<String>> observe) {}

    private static List<String> readSpecies() {
        var source = java.util.Objects.requireNonNull(FieldNotes.class.getResourceAsStream("species.txt"));
        try (var reader = new BufferedReader(new InputStreamReader(source, StandardCharsets.UTF_8))) {
            return reader.lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private FieldNotes() {}

    public static <T extends Mob> void registerForms(String species, Class<T> type, List<String> forms,
                                                     Function<T, String> form) {
        var registration = new Forms(List.copyOf(forms),
                mob -> type.isInstance(mob) ? List.of(form.apply(type.cast(mob))) : List.of());
        if (!SPECIES.contains(species) || PLATFORM_FORMS.putIfAbsent(species, registration) != null) {
            throw new IllegalStateException("Invalid field-guide form registration for " + species);
        }
    }

    public static List<String> variants(String species) {
        var platform = PLATFORM_FORMS.get(species);
        if (platform != null) return platform.keys();
        var result = new ArrayList<String>();
        if (species.equals("collector")) {
            return java.util.Arrays.stream(Collector.Coat.values()).map(coat -> coat.key).toList();
        }
        if (species.equals(CRAB)) return CRAB_FORMS;
        if (species.equals("peacock")) return PEACOCK_FORMS;
        if (species.equals("kavat")) {
            for (var breed : KavatGenes.BREEDS) for (var coat : KavatGenes.COATS)
                for (var ear : KavatGenes.EARS) for (var tail : KavatGenes.TAILS)
                    result.add(String.join("/", breed, coat, ear, tail));
        } else if (species.equals("rock_hanger")) result.add("shale");
        else if (species.equals("slumber_snail")) result.add("adult");
        else for (String age : List.of("adult", "young")) {
            switch (species) {
                case "bubble_salamander" -> {
                    for (var color : BubbleSalamanderColor.values()) for (String sex : List.of("male", "female"))
                        result.add(age + "/" + color.id() + "/" + sex);
                }
                case "velocipod" -> { for (var color : Velocipod.Color.values()) result.add(age + "/" + color.id()); }
                case "lumen_butterfly" -> {
                    for (var color : LumenColor.values()) result.add(age + "/" + color.id());
                    result.add(age + "/rainbow");
                }
                case "salvage_ray" -> {
                    for (String color : SalvageRay.COLORS) for (int tails = 1; tails <= 3; tails++)
                        result.add(age + "/" + color + "/" + tails);
                }
                case "snowcache_weasel" -> {
                    for (String color : List.of("blue", "light_blue", "light_pink", "white")) result.add(age + "/" + color);
                }
                default -> result.add(age);
            }
        }
        return List.copyOf(result);
    }

    private static List<String> observed(Mob mob, String species) {
        var platform = PLATFORM_FORMS.get(species);
        if (platform != null) return platform.observe().apply(mob);
        String age = mob.isBaby() ? "young" : "adult";
        if (mob instanceof Collector collector) return List.of(collector.coat());
        if (mob instanceof HearthclawCrab crab) return List.of(crabForm(crab.isBaby(), crab.stage(), crab.isChef()));
        if (mob instanceof Peacock bird) return List.of(bird.isBaby() ? "young" : bird.isMale() ? "adult/male" : "adult/female");
        if (mob instanceof Kavat cat) {
            var g = cat.genes();
            return cat.decoy() ? List.of() : List.of(String.join("/", KavatGenes.BREEDS.get(g.breed()),
                    KavatGenes.COATS.get(g.coat()), KavatGenes.EARS.get(g.ear()), KavatGenes.TAILS.get(g.tail())));
        }
        if (mob instanceof BubbleSalamander s) return List.of(age + "/" + s.color().id() + "/" + (s.isFemale() ? "female" : "male"));
        if (mob instanceof LumenButterfly b) return List.of(age + "/" + (b.isRainbow() ? "rainbow" : b.color().id()));
        if (mob instanceof Velocipod v) return List.of(age + "/" + v.color().id());
        if (mob instanceof SalvageRay r) return List.of(age + "/" + r.color() + "/" + r.tails());
        if (mob instanceof SnowcacheWeasel w) return List.of(age + "/" + w.color());
        return List.of(mob instanceof yagen.waitmydawn.yagens_mobs.entity.rockhanger.RockHanger ? "shale" : age);
    }

    private static String crabForm(boolean young, int stage, boolean chef) {
        if (young) return "young/stage_" + stage;
        return "adult/stage_" + stage + (chef ? "/chef" : "/no_hat");
    }

    private static List<String> crabForms() {
        var forms = new ArrayList<String>(3 * CRAB_STAGES);
        for (int stage = 0; stage < CRAB_STAGES; stage++) forms.add(crabForm(true, stage, false));
        for (int stage = 0; stage < CRAB_STAGES; stage++) forms.add(crabForm(false, stage, false));
        for (int stage = 0; stage < CRAB_STAGES; stage++) forms.add(crabForm(false, stage, true));
        return List.copyOf(forms);
    }

    private static Map<String, String> legacyCrabForms() {
        var keys = new HashMap<String, String>();
        keys.put(CRAB + "/young", CRAB + "/" + crabForm(true, 0, false));
        keys.put(CRAB + "/adult", CRAB + "/" + crabForm(false, 0, false));
        // Earlier records omitted hat state. Preserve the outfit depicted on their original cards.
        for (int stage = 0; stage < CRAB_STAGES; stage++)
            keys.put(CRAB + "/adult/stage_" + stage, CRAB + "/" + crabForm(false, stage, stage > 0));
        return Map.copyOf(keys);
    }

    static CompoundTag currentNotes(ServerPlayer player) {
        var notes = FieldGuide.notes(player);
        Set<String> keys = FieldGuide.noteKeys(notes);
        boolean migrated = false;
        for (var entry : LEGACY_CRAB_FORMS.entrySet()) {
            String oldKey = entry.getKey(), replacement = entry.getValue();
            if (!keys.contains(oldKey)) continue;
            long oldDay = FieldGuide.recordedDay(notes, oldKey);
            long currentDay = FieldGuide.recordedDay(notes, replacement);
            if (currentDay < 0 || (oldDay >= 0 && oldDay < currentDay))
                notes.putLong(replacement, oldDay);
            notes.remove(oldKey);
            migrated = true;
        }
        if (migrated) FieldGuide.saveNotes(player, notes);
        return notes;
    }

    public static void observe(ServerPlayer player) {
        if (!player.isScoping() || player.tickCount % 4 != 0) return;
        if (!FieldGuide.canRead(player)) return;
        var level = FieldGuide.level(player);
        var eye = player.getEyePosition();
        var end = eye.add(player.getLookAngle().scale(64));
        var stop = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        double nearest = eye.distanceToSqr(stop);
        net.minecraft.world.entity.Entity target = null;
        for (var entity : level.getEntities(player, new AABB(eye, stop).inflate(.1), e -> e.isPickable() && e.isAlive() && !e.isSpectator())) {
            var hit = entity.getBoundingBox().clip(eye, stop);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < nearest) {
                target = entity;
                nearest = eye.distanceToSqr(hit.get());
            }
        }
        if (!(target instanceof Mob mob) || mob.isInvisibleTo(player)) return;
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (!id.getNamespace().equals("yagens_mobs") || !SPECIES.contains(id.getPath())) return;
        recordSighting(player, mob, id.getPath());
    }


    static java.util.Map<String, Long> entries(ServerPlayer player) {
        var notes = currentNotes(player);
        var entries = new java.util.HashMap<String, Long>();
        for (var key : FieldGuide.noteKeys(notes)) {
            // Unambiguous legacy sightings retain their cards, with an unknown date.
            if (PortraitStore.valid(key)) entries.put(key, FieldGuide.recordedDay(notes, key));
        }
        return entries;
    }

    static void recordSighting(ServerPlayer player, Mob mob, String species) {
        var notes = currentNotes(player);
        boolean changed = false;
        for (var v : observed(mob, species)) {
            String key = species + "/" + v;
            if (FieldGuide.recordedDay(notes, key) == -1L) {
                var server = FieldGuide.level(player).getServer();
                notes.putLong(key, server.overworld().getDayTime());
                PortraitStore.prepare(server, key);
                changed = true;
            }
        }
        if (changed) {
            FieldGuide.saveNotes(player, notes);
            player.displayClientMessage(Component.translatable("guide.yagens_mobs.recorded", mob.getType().getDescription()), true);
        }
    }
}
