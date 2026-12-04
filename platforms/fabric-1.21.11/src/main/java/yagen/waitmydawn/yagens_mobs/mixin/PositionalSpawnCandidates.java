package yagen.waitmydawn.yagens_mobs.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpawning;
import yagen.waitmydawn.yagens_mobs.spawn.PositionalMobSpawns;

@Mixin(NaturalSpawner.class)
abstract class PositionalSpawnCandidates {
    @ModifyReturnValue(method = "mobsAt", at = @At("RETURN"))
    private static WeightedList<MobSpawnSettings.SpawnerData> yagens$addPositionalCandidates(
            WeightedList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, StructureManager structures,
            ChunkGenerator generator, MobCategory category, BlockPos pos, Holder<Biome> biome) {
        var terrain = PositionalMobSpawns.addCandidates(existing, level, category, pos);
        return WeaverSpawning.addCandidate(terrain, level, category, pos);
    }
}
