package yagen.waitmydawn.yagens_mobs.mixin;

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
import yagen.waitmydawn.yagens_mobs.spawn.ConfiguredMobSpawns;

@Mixin(NaturalSpawner.class)
abstract class PositionalSpawnCandidates {
    @Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
    private static void yagens$spawnCandidates(ServerLevel level, StructureManager structures, ChunkGenerator generator,
            MobCategory category, BlockPos pos, Holder<Biome> biome,
            CallbackInfoReturnable<WeightedRandomList<MobSpawnSettings.SpawnerData>> callback) {
        var original = callback.getReturnValue();
        var terrainCandidates = ConfiguredMobSpawns.addPositionalCandidates(original, level, category, pos);
        var updated = WeaverSpawning.addCandidate(terrainCandidates, level, category, pos);
        if (original != updated) callback.setReturnValue(updated);
    }
}
