package com.example.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class Scorcher {
    private static final Map<Block, Block> MAP = new HashMap<>();

    static {
        for (Block b : new Block[]{Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.DIORITE,
                Blocks.GRANITE, Blocks.MOSSY_COBBLESTONE, Blocks.SMOOTH_STONE, Blocks.SANDSTONE,
                Blocks.RED_SANDSTONE, Blocks.DEEPSLATE, Blocks.TUFF}) MAP.put(b, Blocks.BLACKSTONE);
        for (Block b : new Block[]{Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
                Blocks.BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.NETHER_BRICKS}) MAP.put(b, Blocks.POLISHED_BLACKSTONE_BRICKS);
        MAP.put(Blocks.STONE_STAIRS, Blocks.BLACKSTONE_STAIRS);
        MAP.put(Blocks.COBBLESTONE_STAIRS, Blocks.BLACKSTONE_STAIRS);
        MAP.put(Blocks.STONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS);
        MAP.put(Blocks.BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS);
        MAP.put(Blocks.STONE_SLAB, Blocks.BLACKSTONE_SLAB);
        MAP.put(Blocks.COBBLESTONE_SLAB, Blocks.BLACKSTONE_SLAB);
        MAP.put(Blocks.STONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        MAP.put(Blocks.BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        MAP.put(Blocks.COBBLESTONE_WALL, Blocks.BLACKSTONE_WALL);
        MAP.put(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT);
        MAP.put(Blocks.DIRT, Blocks.COARSE_DIRT);
        MAP.put(Blocks.PODZOL, Blocks.COARSE_DIRT);
        MAP.put(Blocks.MYCELIUM, Blocks.COARSE_DIRT);
        MAP.put(Blocks.SAND, Blocks.SOUL_SAND);
        for (Block b : new Block[]{Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE,
                Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.PINK_CONCRETE,
                Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE,
                Blocks.BLUE_CONCRETE, Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE})
            MAP.put(b, Blocks.BLACK_CONCRETE);
        for (Block b : new Block[]{Blocks.TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
                Blocks.YELLOW_TERRACOTTA, Blocks.GRAY_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA,
                Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA})
            MAP.put(b, Blocks.BLACK_TERRACOTTA);
    }

    /** Обугленная версия блока или null, если блок не меняется. */
    public static BlockState scorch(BlockState s) {
        Block b = s.getBlock();
        if (s.isAir() || b == Blocks.FIRE || b == Blocks.BEDROCK || b == Blocks.OBSIDIAN
                || b == Blocks.BLACKSTONE || b == Blocks.COAL_BLOCK || b == Blocks.BLACK_CONCRETE
                || b == Blocks.BLACK_TERRACOTTA || b == Blocks.BLACK_WOOL || b == Blocks.COARSE_DIRT
                || b == Blocks.POLISHED_BLACKSTONE_BRICKS || b == Blocks.WATER || b == Blocks.LAVA) return null;

        Block mapped = MAP.get(b);
        if (mapped != null) return copy(s, mapped);

        if (s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS)
                || s.is(BlockTags.WOOL_CARPETS) || b == Blocks.GRASS || b == Blocks.TALL_GRASS
                || b == Blocks.FERN || b == Blocks.HAY_BLOCK || s.is(BlockTags.BEDS)
                || b == Blocks.GLASS || b == Blocks.GLASS_PANE || b == Blocks.BOOKSHELF)
            return Blocks.AIR.defaultBlockState();

        if (s.is(BlockTags.PLANKS) || s.is(BlockTags.LOGS) || s.is(BlockTags.WOODEN_FENCES)
                || s.is(BlockTags.FENCE_GATES))
            return Blocks.COAL_BLOCK.defaultBlockState();
        if (s.is(BlockTags.WOODEN_STAIRS)) return copy(s, Blocks.BLACKSTONE_STAIRS);
        if (s.is(BlockTags.WOODEN_SLABS)) return copy(s, Blocks.BLACKSTONE_SLAB);
        if (s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.WOODEN_TRAPDOORS)
                || s.is(BlockTags.WOODEN_BUTTONS) || s.is(BlockTags.WOODEN_PRESSURE_PLATES))
            return Blocks.AIR.defaultBlockState();

        if (s.is(BlockTags.WOOL)) return Blocks.BLACK_WOOL.defaultBlockState();
        return null;
    }

    /** gone - блоки, которые взрыв сейчас уничтожит (их не трогаем, считаем воздухом). */
    public static void scorchSphere(ServerLevel level, BlockPos center, float radius, Set<BlockPos> gone) {
        radius = Math.min(radius, 20f);
        int r = (int) Math.ceil(radius);
        RandomSource rnd = level.getRandom();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > radius) continue;
                    double chance = 1.0 - (dist / radius) * 0.8;
                    if (rnd.nextDouble() > chance) continue;
                    p.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (gone.contains(p)) continue;
                    if (!isExposed(level, p, gone)) continue;
                    BlockState next = scorch(level.getBlockState(p));
                    if (next != null) level.setBlock(p, next, Block.UPDATE_ALL);
                }
    }

    public static void scorchAround(ServerLevel level, BlockPos firePos) {
        for (Direction d : Direction.values()) {
            BlockPos np = firePos.relative(d);
            BlockState next = scorch(level.getBlockState(np));
            if (next != null) level.setBlock(np, next, Block.UPDATE_ALL);
        }
    }

    private static boolean isExposed(ServerLevel level, BlockPos pos, Set<BlockPos> gone) {
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (level.getBlockState(n).isAir() || gone.contains(n)) return true;
        }
        return false;
    }

    private static BlockState copy(BlockState from, Block to) {
        BlockState t = to.defaultBlockState();
        for (Property<?> p : from.getProperties()) if (t.hasProperty(p)) t = with(t, p, from);
        return t;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState t, Property<T> p, BlockState from) {
        return t.setValue(p, from.getValue(p));
    }

    private Scorcher() {}
}
