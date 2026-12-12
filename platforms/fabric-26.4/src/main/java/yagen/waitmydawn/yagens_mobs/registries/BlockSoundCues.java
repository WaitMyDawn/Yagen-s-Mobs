package yagen.waitmydawn.yagens_mobs.registries;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Explicit vanilla cues used for entity actions that mimic contact with blocks. */
public final class BlockSoundCues {
    public static final SoundEvent CHAIN_BREAK = cue("chain.break");
    public static final SoundEvent CHAIN_PLACE = cue("chain.place");
    public static final SoundEvent SAND_BREAK = cue("sand.break");
    public static final SoundEvent SAND_STEP = cue("sand.step");
    public static final SoundEvent HONEY_BLOCK_PLACE = cue("honey_block.place");
    public static final SoundEvent WOOD_HIT = cue("wood.hit");
    public static final SoundEvent DECORATED_POT_PLACE = cue("decorated_pot.place");

    private BlockSoundCues() {}

    private static SoundEvent cue(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block." + path));
    }
}
