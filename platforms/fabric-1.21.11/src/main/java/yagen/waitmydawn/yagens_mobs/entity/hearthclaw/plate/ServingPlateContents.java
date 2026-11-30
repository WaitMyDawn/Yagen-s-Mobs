package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import com.google.common.collect.Iterables;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

public final class ServingPlateContents implements SpecialModelRenderer<ServingPlateContents.FoodDisplay> {
    private final ThreadLocal<Boolean> submittingFood = new ThreadLocal<>();

    public static void register() {
        SpecialModelRenderers.ID_MAPPER.put(HearthclawCrabs.id("serving_plate_food"), Unbaked.MAP_CODEC);
    }

    @Override
    public @Nullable FoodDisplay extractArgument(ItemStack plate) {
        var contents = plate.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        var latest = Iterables.getLast(contents.nonEmptyItems(), null);
        if (latest == null) return null;
        ItemStack item = latest;
        return item.isEmpty() || item.is(ServingPlates.ITEM) ? null : new FoodDisplay(item);
    }

    @Override
    public void submit(@Nullable FoodDisplay food, ItemDisplayContext context, PoseStack pose,
                       SubmitNodeCollector nodes, int light, int overlay, boolean foil, int outline) {
        if (food == null || Boolean.TRUE.equals(submittingFood.get())) return;
        submittingFood.set(true);
        pose.pushPose();
        try {
            var client = Minecraft.getInstance();
            var icon = new ItemStackRenderState();
            client.getItemModelResolver().updateForTopItem(icon, food.stack(), ItemDisplayContext.GUI, client.level, null, 0);
            // ItemTransform centers the outer model already. The overlay anchor is in its original block coordinates.
            pose.translate(.5F, .185F, .5F);
            pose.mulPose(Axis.XP.rotationDegrees(-67));
            pose.scale(.60F, .60F, .60F);
            icon.submit(pose, nodes, light, overlay, outline);
        } finally {
            pose.popPose();
            submittingFood.remove();
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> points) {
        for (float x : new float[]{.19F, .81F}) {
            for (float y : new float[]{.06F, .33F}) {
                for (float z : new float[]{.19F, .81F}) points.accept(new Vector3f(x, y, z));
            }
        }
    }

    record FoodDisplay(ItemStack stack) {
        @Override
        public boolean equals(Object other) {
            // The GUI atlas keys special layers by their arguments. Stack identity would defeat its cache.
            return other instanceof FoodDisplay display && ItemStack.isSameItemSameComponents(stack, display.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext context) {
            return new ServingPlateContents();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
