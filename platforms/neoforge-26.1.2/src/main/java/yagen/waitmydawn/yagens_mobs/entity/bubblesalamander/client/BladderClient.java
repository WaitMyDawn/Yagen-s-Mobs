package yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.client;

import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.AirBladderBlock;
import yagen.waitmydawn.yagens_mobs.entity.bubblesalamander.BladderFluid;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT)
public final class BladderClient {
    private BladderClient() {}

    @SubscribeEvent
    public static void models(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult().blockStateModels();
        var originals = new java.util.HashMap<BlockState, BlockStateModel>();
        models.forEach((state, model) -> {
            if (state.getBlock() instanceof AirBladderBlock) originals.put(state, model);
        });
        var variants = Map.copyOf(originals);
        originals.forEach((state, model) -> models.put(state, new ConnectedModel(model, variants)));
    }

    @SubscribeEvent
    public static void fluid(RegisterFluidModelsEvent event) {
        var material = new Material(Identifier.fromNamespaceAndPath(ModIdentity.ID, "block/air_bladder"), true);
        // The membrane block already emits the visible surfaces for this fluid.
        event.register(new FluidModel.Unbaked(material, material, null, (FluidTintSource) fluid -> -1,
                (renderer, fluid, level, pos, output, state) -> true), BladderFluid.medium());
    }

    private static final class ConnectedModel extends DelegateBlockStateModel implements DynamicBlockStateModel {
        private final BlockStateModel fallback;
        private final Map<BlockState, BlockStateModel> variants;

        private ConnectedModel(BlockStateModel fallback, Map<BlockState, BlockStateModel> variants) {
            super(fallback);
            this.fallback = fallback;
            this.variants = variants;
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                                 List<BlockStateModelPart> parts) {
            // Saved and structure-placed states can have stale connections until their first neighbor update.
            BlockState connected = state;
            for (Direction side : Direction.values()) {
                connected = connected.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side),
                        AirBladderBlock.connects(level.getBlockState(pos.relative(side))));
            }
            variants.getOrDefault(connected, fallback).collectParts(random, parts);
        }
    }
}
