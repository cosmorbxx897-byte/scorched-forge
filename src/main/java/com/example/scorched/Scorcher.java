package com.example.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class Scorcher {

    /** Цепочка потемнения: от светлого к тёмному. base - какие блоки считаются "исходными" для цепочки. */
    private record Chain(Block[] blocks, Predicate<BlockState> base) {}

    private static final List<Chain> CHAINS = new ArrayList<>();
    private static final Map<Block, int[]> LOOKUP = new HashMap<>();

    private static Predicate<BlockState> of(Block... bs) {
        Set<Block> set = new HashSet<>(Arrays.asList(bs));
        return s -> set.contains(s.getBlock());
    }

    private static void chain(Predicate<BlockState> base, Block... blocks) {
        int ci = CHAINS.size();
        CHAINS.add(new Chain(blocks, base));
        for (int i = 0; i < blocks.length; i++) LOOKUP.put(blocks[i], new int[]{ci, i});
    }

    static {
        // Камень: серый -> тёмно-серый -> чёрный
        chain(of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.MOSSY_COBBLESTONE,
                        Blocks.SMOOTH_STONE, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.TUFF),
                Blocks.ANDESITE, Blocks.COBBLED_DEEPSLATE, Blocks.BLACKSTONE);
        chain(of(Blocks.STONE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS,
                        Blocks.SANDSTONE_STAIRS, Blocks.RED_SANDSTONE_STAIRS, Blocks.GRANITE_STAIRS, Blocks.DIORITE_STAIRS),
                Blocks.ANDESITE_STAIRS, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.BLACKSTONE_STAIRS);
        chain(of(Blocks.STONE_SLAB, Blocks.SMOOTH_STONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB,
                        Blocks.SANDSTONE_SLAB, Blocks.RED_SANDSTONE_SLAB, Blocks.GRANITE_SLAB, Blocks.DIORITE_SLAB),
                Blocks.ANDESITE_SLAB, Blocks.COBBLED_DEEPSLATE_SLAB, Blocks.BLACKSTONE_SLAB);
        chain(of(Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.SANDSTONE_WALL),
                Blocks.ANDESITE_WALL, Blocks.COBBLED_DEEPSLATE_WALL, Blocks.BLACKSTONE_WALL);
        // Кирпич
        chain(of(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.BRICKS, Blocks.NETHER_BRICKS),
                Blocks.CRACKED_STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS);
        chain(of(Blocks.STONE_BRICK_STAIRS, Blocks.BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS),
                Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS);
        chain(of(Blocks.STONE_BRICK_SLAB, Blocks.BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB),
                Blocks.DEEPSLATE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        // Бетон: светло-серый -> серый -> чёрный
        chain(of(Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE,
                        Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.PINK_CONCRETE, Blocks.CYAN_CONCRETE,
                        Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE,
                        Blocks.RED_CONCRETE),
                Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.BLACK_CONCRETE);
        chain(of(Blocks.TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA,
                        Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.LIME_TERRACOTTA,
                        Blocks.PINK_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.PURPLE_TERRACOTTA,
                        Blocks.BLUE_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.GREEN_TERRACOTTA,
                        Blocks.RED_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA),
                Blocks.GRAY_TERRACOTTA, Blocks.BLACK_TERRACOTTA);
        chain(s -> s.is(BlockTags.WOOL), Blocks.LIGHT_GRAY_WOOL, Blocks.GRAY_WOOL, Blocks.BLACK_WOOL);
        // Дерево: тёмное дерево -> уголь
        chain(s -> s.is(BlockTags.PLANKS), Blocks.DARK_OAK_PLANKS, Blocks.COAL_BLOCK);
        chain(s -> s.is(BlockTags.LOGS), Blocks.DARK_OAK_LOG, Blocks.COAL_BLOCK);
        chain(s -> s.is(BlockTags.WOODEN_STAIRS), Blocks.DARK_OAK_STAIRS, Blocks.BLACKSTONE_STAIRS);
        chain(s -> s.is(BlockTags.WOODEN_SLABS), Blocks.DARK_OAK_SLAB, Blocks.BLACKSTONE_SLAB);
        chain(s -> s.is(BlockTags.WOODEN_FENCES), Blocks.DARK_OAK_FENCE, Blocks.NETHER_BRICK_FENCE);
        chain(s -> s.is(BlockTags.FENCE_GATES), Blocks.DARK_OAK_FENCE_GATE);
        // Земля
        chain(of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.PODZOL, Blocks.MYCELIUM), Blocks.COARSE_DIRT);
    }

    /** Порог интенсивности, после которого блок сгорает полностью (окна, двери, листва...). -1 если не применимо. */
    private static float removeThreshold(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof AbstractGlassBlock || b == Blocks.GLASS_PANE || b instanceof StainedGlassPaneBlock)
            return 0.15f;
        if (s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS)
                || b == Blocks.GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN || b == Blocks.LARGE_FERN)
            return 0.2f;
        if (s.is(BlockTags.WOOL_CARPETS) || s.is(BlockTags.BEDS)) return 0.35f;
        if (s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.WOODEN_TRAPDOORS) || s.is(BlockTags.WOODEN_BUTTONS)
                || s.is(BlockTags.WOODEN_PRESSURE_PLATES) || b == Blocks.BOOKSHELF || b == Blocks.HAY_BLOCK)
            return 0.45f;
        return -1f;
    }

    /** Новое состояние блока при заданной интенсивности (0..~1.2) или null, если менять не нужно. */
    public static BlockState scorch(BlockState s, float intensity) {
        if (intensity < 0.04f || s.isAir()) return null;
        Block b = s.getBlock();
        if (b == Blocks.FIRE || b == Blocks.SOUL_FIRE || b == Blocks.BEDROCK || b == Blocks.OBSIDIAN
                || b == Blocks.WATER || b == Blocks.LAVA) return null;

        float th = removeThreshold(s);
        if (th >= 0) return intensity >= th ? Blocks.AIR.defaultBlockState() : null;

        Chain ch = null;
        int cur = -1;
        int[] ref = LOOKUP.get(b);
        if (ref != null) {
            ch = CHAINS.get(ref[0]);
            cur = ref[1];
        } else {
            for (Chain c : CHAINS) {
                if (c.base().test(s)) { ch = c; break; }
            }
        }
        if (ch == null) return null;

        int n = ch.blocks().length;
        int target = Math.min(n - 1, (int) (intensity * n));
        if (target > cur) return copy(s, ch.blocks()[target]);
        return null;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    /** Расстояние с поправкой: вверх копоть уходит дальше, чем вниз. */
    private static double weighted(int dx, int dy, int dz) {
        double vy = dy > 0 ? dy * 0.7 : dy * 1.2;
        return Math.sqrt(dx * dx + dz * dz + vy * vy);
    }

    /** Главная волна: плавный градиент потемнения от центра, выбитые окна. */
    public static void scorchBlast(ServerLevel level, BlockPos c, float radius) {
        int r = (int) Math.ceil(radius);
        RandomSource rnd = level.getRandom();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    double wd = weighted(dx, dy, dz);
                    if (wd > radius) continue;
                    p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.hasChunkAt(p)) continue;
                    BlockState st = level.getBlockState(p);
                    if (st.isAir()) continue;
                    if (!isExposed(level, p)) continue;
                    float t = 1f - (float) (wd / radius);
                    float i = smooth(t) * 1.2f + (rnd.nextFloat() - 0.5f) * 0.1f;
                    BlockState next = scorch(st, i);
                    if (next != null) level.setBlock(p, next, Block.UPDATE_ALL);
                }
    }

    /** Поджигает воздух рядом с горючим и на полу. power - общая густота огня. */
    public static void ignite(ServerLevel level, BlockPos c, float radius, float power) {
        int r = (int) Math.ceil(radius);
        RandomSource rnd = level.getRandom();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    double wd = weighted(dx, dy, dz);
                    if (wd > radius) continue;
                    p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.hasChunkAt(p)) continue;
                    if (!level.getBlockState(p).isAir()) continue;
                    BlockState fire = BaseFireBlock.getState(level, p);
                    if (!fire.canSurvive(level, p)) continue;
                    float t = 1f - (float) (wd / radius);
                    float chance = power * (0.3f + 0.7f * t) * (nearFuel(level, p) ? 1f : 0.3f);
                    if (rnd.nextFloat() < chance) level.setBlock(p.immutable(), fire, Block.UPDATE_ALL);
                }
    }

    /** Копоть от уже горящих блоков: чем больше power, тем темнее. */
    public static void sootWave(ServerLevel level, BlockPos c, float radius, float power) {
        int r = (int) Math.ceil(radius);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    if (weighted(dx, dy, dz) > radius) continue;
                    p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.hasChunkAt(p)) continue;
                    if (level.getBlockState(p).is(Blocks.FIRE)) scorchAround(level, p.immutable(), power);
                }
    }

    /** Огонь чернит соседей и оставляет полосу копоти на стене над собой (как над окном). */
    public static void scorchAround(ServerLevel level, BlockPos firePos, float power) {
        RandomSource rnd = level.getRandom();
        for (Direction d : Direction.values()) {
            apply(level, firePos.relative(d), power * (0.6f + 0.6f * rnd.nextFloat()));
        }
        for (int k = 1; k <= 4; k++) {
            BlockPos up = firePos.above(k);
            BlockState st = level.getBlockState(up);
            if (st.isAir() || st.is(Blocks.FIRE)) continue;
            float i = power * (1.0f - 0.2f * k) * (0.7f + 0.5f * rnd.nextFloat());
            apply(level, up, i);
            for (Direction d : Direction.Plane.HORIZONTAL) apply(level, up.relative(d), i * 0.6f);
            break;
        }
    }

    private static void apply(ServerLevel level, BlockPos pos, float intensity) {
        if (!level.hasChunkAt(pos)) return;
        BlockState next = scorch(level.getBlockState(pos), intensity);
        if (next != null) level.setBlock(pos, next, Block.UPDATE_ALL);
    }

    private static boolean nearFuel(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (level.getBlockState(n).isFlammable(level, n, d.getOpposite())) return true;
        }
        return false;
    }

    private static boolean isExposed(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values())
            if (level.getBlockState(pos.relative(d)).isAir()) return true;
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
