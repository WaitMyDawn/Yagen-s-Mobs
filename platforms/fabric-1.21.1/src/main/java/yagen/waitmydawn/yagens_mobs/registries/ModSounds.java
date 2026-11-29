package yagen.waitmydawn.yagens_mobs.registries;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class ModSounds {
    public static final Supplier<SoundEvent> VULTURE_CHICK = sound("condroc.chick");
    public static final Supplier<SoundEvent> SLUMBER_SNAIL_SPORE_SPRAY = sound("slumber_snail.spore_spray");

    private ModSounds() {
    }

    private static Supplier<SoundEvent> sound(String name) {
        var id = ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, name);
        var sound = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        return () -> sound;
    }

    public static void register() {
        for (var cue : CreatureCue.values()) {
            var id = ResourceLocation.fromNamespaceAndPath(ModIdentity.ID + "_audio", cue.path);
            var event = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
            cue.sound = () -> event;
        }
    }
}
