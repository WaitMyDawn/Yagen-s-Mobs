package yagen.waitmydawn.yagens_mobs.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

@Mixin(MinecraftServer.class)
abstract class LegacySpawnConfig {
    @Inject(method = "runServer", at = @At("HEAD"))
    private void yagensMobs$migrateSpawnSettings(CallbackInfo ci) {
        // Read retired keys before FML corrects the config against the current spec.
        ServerConfigs.migrateLegacySpawnSettings((MinecraftServer) (Object) this);
    }
}
