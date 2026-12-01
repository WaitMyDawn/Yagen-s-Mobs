package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public enum CoralFishVariant {
    TUBE("tube", Blocks.TUBE_CORAL_BLOCK, Blocks.TUBE_CORAL, Blocks.TUBE_CORAL_FAN, Blocks.TUBE_CORAL_WALL_FAN,
            Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.DEAD_TUBE_CORAL, Blocks.DEAD_TUBE_CORAL_FAN, Blocks.DEAD_TUBE_CORAL_WALL_FAN),
    BRAIN("brain", Blocks.BRAIN_CORAL_BLOCK, Blocks.BRAIN_CORAL, Blocks.BRAIN_CORAL_FAN, Blocks.BRAIN_CORAL_WALL_FAN,
            Blocks.DEAD_BRAIN_CORAL_BLOCK, Blocks.DEAD_BRAIN_CORAL, Blocks.DEAD_BRAIN_CORAL_FAN, Blocks.DEAD_BRAIN_CORAL_WALL_FAN),
    BUBBLE("bubble", Blocks.BUBBLE_CORAL_BLOCK, Blocks.BUBBLE_CORAL, Blocks.BUBBLE_CORAL_FAN, Blocks.BUBBLE_CORAL_WALL_FAN,
            Blocks.DEAD_BUBBLE_CORAL_BLOCK, Blocks.DEAD_BUBBLE_CORAL, Blocks.DEAD_BUBBLE_CORAL_FAN, Blocks.DEAD_BUBBLE_CORAL_WALL_FAN),
    FIRE("fire", Blocks.FIRE_CORAL_BLOCK, Blocks.FIRE_CORAL, Blocks.FIRE_CORAL_FAN, Blocks.FIRE_CORAL_WALL_FAN,
            Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.DEAD_FIRE_CORAL, Blocks.DEAD_FIRE_CORAL_FAN, Blocks.DEAD_FIRE_CORAL_WALL_FAN),
    HORN("horn", Blocks.HORN_CORAL_BLOCK, Blocks.HORN_CORAL, Blocks.HORN_CORAL_FAN, Blocks.HORN_CORAL_WALL_FAN,
            Blocks.DEAD_HORN_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL, Blocks.DEAD_HORN_CORAL_FAN, Blocks.DEAD_HORN_CORAL_WALL_FAN);

    private static final CoralFishVariant[] VARIANTS = values();
    private static final Map<Block, CoralFishVariant> REEF_TYPES = new IdentityHashMap<>();

    static {
        for (var variant : VARIANTS) {
            for (var block : variant.revivals.values()) REEF_TYPES.put(block, variant);
        }
    }

    private final String id;
    private final Block reefBlock;
    private final Block plant;
    private final Block fan;
    private final Block wallFan;
    private final Map<Block, Block> revivals;
    private final ResourceLocation model;
    private final ResourceLocation texture;
    private final ResourceKey<LootTable> loot;

    CoralFishVariant(String id, Block reefBlock, Block plant, Block fan, Block wallFan,
                     Block deadReefBlock, Block deadPlant, Block deadFan, Block deadWallFan) {
        this.id = id;
        this.reefBlock = reefBlock;
        this.plant = plant;
        this.fan = fan;
        this.wallFan = wallFan;
        this.revivals = Map.of(deadReefBlock, reefBlock, deadPlant, plant, deadFan, fan, deadWallFan, wallFan);
        this.model = ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, "geo/entity/coral_fish_" + id + ".geo.json");
        this.texture = ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, "textures/entity/coral_fish_" + id + ".png");
        this.loot = ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, "entities/coral_fish/" + id));
    }

    public String id() { return id; }
    public ResourceLocation model() { return model; }
    public ResourceLocation texture() { return texture; }
    Block reefBlock() { return reefBlock; }
    Block plant() { return plant; }
    Block fan() { return fan; }
    Block wallFan() { return wallFan; }
    ResourceKey<LootTable> loot() { return loot; }

    @Nullable Block revived(Block coral) {
        return revivals.containsValue(coral) ? coral : revivals.get(coral);
    }

    static @Nullable CoralFishVariant ofLiveCoral(Block block) {
        return REEF_TYPES.get(block);
    }

    static CoralFishVariant fromId(String id) {
        for (var variant : VARIANTS) {
            if (variant.id.equals(id)) return variant;
        }
        return TUBE;
    }

    static CoralFishVariant random(RandomSource random) {
        return Util.getRandom(VARIANTS, random);
    }
}
