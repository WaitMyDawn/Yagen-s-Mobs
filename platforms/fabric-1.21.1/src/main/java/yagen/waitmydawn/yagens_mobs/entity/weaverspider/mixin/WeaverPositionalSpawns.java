package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpawning;

@Mixin(NaturalSpawner.class)
abstract class WeaverPositionalSpawns {
    @Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
    private static void yagens$weaverCandidates(ServerLevel level, StructureManager structures, ChunkGenerator generator,
            MobCategory category, BlockPos pos, Holder<Biome> biome,
            CallbackInfoReturnable<WeightedRandomList<MobSpawnSettings.SpawnerData>> callback) {
        var original = callback.getReturnValue();
        var updated = WeaverSpawning.addCandidate(original, level, category, pos);
        if (original != updated) callback.setReturnValue(updated);
    }
}
