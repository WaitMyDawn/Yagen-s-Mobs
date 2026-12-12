package yagen.waitmydawn.yagens_mobs.entity.bubblesalamander;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

/** A full-height, stationary swimming medium confined to the membrane block. */
public final class BladderFluid extends Fluid {
    public static final Fluid MEDIUM = Registry.register(BuiltInRegistries.FLUID,
            Identifier.fromNamespaceAndPath(ModIdentity.ID, "bladder_medium"), new BladderFluid());

    private BladderFluid() {
        super(Properties.of().fogType(FogType.NONE).explosionResistance(.25F));
    }

    public static void register() {}

    @Override public float getOwnHeight(FluidState state) { return 1F; }
    @Override public float getHeight(FluidState state, BlockGetter level, BlockPos pos) { return 1F; }
    @Override public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) { return Shapes.block(); }
    @Override public boolean isSource(FluidState state) { return true; }
    @Override public boolean isFalling(FluidState state) { return false; }
    @Override public int getAmount(FluidState state) { return 8; }
    @Override public int getTickDelay(LevelReader level) { return 0; }
    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState replacement, Direction direction) { return false; }
    @Override protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) { return Vec3.ZERO; }
    @Override protected BlockState createLegacyBlock(FluidState state) { return Blocks.AIR.defaultBlockState(); }
}
