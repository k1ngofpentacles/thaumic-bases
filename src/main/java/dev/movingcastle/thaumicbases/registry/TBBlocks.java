package dev.movingcastle.thaumicbases.registry;

import com.leclowndu93150.thaumaturge.registry.TTSoundTypes;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.AureliaBlock;
import dev.movingcastle.thaumicbases.block.AureliaPetalBlock;
import dev.movingcastle.thaumicbases.block.BriarBlock;
import dev.movingcastle.thaumicbases.block.CryingObeliskBlock;
import dev.movingcastle.thaumicbases.block.SpikeBlock;
import dev.movingcastle.thaumicbases.block.TBAnvilBlock;
import dev.movingcastle.thaumicbases.block.TBBrazierBlock;
import dev.movingcastle.thaumicbases.block.TBCampfireBlock;
import dev.movingcastle.thaumicbases.block.FlaxiumBlock;
import dev.movingcastle.thaumicbases.block.GlassyBlock;
import dev.movingcastle.thaumicbases.block.PyrofluidBlock;
import dev.movingcastle.thaumicbases.block.RainbowCactusBlock;
import dev.movingcastle.thaumicbases.block.RedlonStemBlock;
import dev.movingcastle.thaumicbases.block.TBCropBlock;
import dev.movingcastle.thaumicbases.block.TobaccoCropBlock;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.function.Supplier;
import dev.movingcastle.thaumicbases.block.TBLeavesBlock;
import dev.movingcastle.thaumicbases.block.TBLogBlock;
import dev.movingcastle.thaumicbases.block.TBPlanksBlock;
import dev.movingcastle.thaumicbases.block.TBSaplingBlock;
import dev.movingcastle.thaumicbases.tree.TBTree;
import dev.movingcastle.thaumicbases.tree.TBTreeGrowers;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks. */
public final class TBBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicBases.MODID);

    /** The tobacco crop: hardness 0, grass sound, random ticks; no item (the seeds plant it). */
    public static final DeferredBlock<TobaccoCropBlock> TOBACCO = BLOCKS.register("tobacco",
            () -> new TobaccoCropBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks()
                    .instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    /** B3: the thauminite block (the original's iron material: hardness 5, resistance 6, needs an iron tool). */
    public static final DeferredBlock<Block> THAUMINITE_BLOCK = BLOCKS.register("thauminite_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(5.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));

    /** B12b: the Void Block (BlockVoid: hardness 5, resistance Float.MAX_VALUE = bedrock's 3,600,000, metal, diamond pickaxe; stabiliser, sparkle). */
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.VoidBlock> VOID_BLOCK = BLOCKS.register("void_block",
            () -> new dev.movingcastle.thaumicbases.block.VoidBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(5.0F, 3600000.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    // ---- B5a: decor (1.3's TBBlocks.java:56-180). Every block here has a block item (TBItems.DECOR) and is listed by id in DECOR.
    // Hardness and resistance are the original's, resistance converted to 1.21's scale (1.7.10 setResistance(r) is stored as 3r and divided
    // by 5 when it counts: r * 0.6; with no setResistance it is the hardness).
    /** Every decor block by registry path, in creative-tab order. */
    public static final Map<String, DeferredBlock<? extends Block>> DECOR = new LinkedHashMap<>();

    /** The eight crystal kinds, in the original's meta order ({@code BlockCrystalBlock.names}). */
    public static final List<String> CRYSTAL_KINDS = List.of("air", "fire", "water", "earth", "order", "entropy", "mixed", "tainted");
    /** The eight slabs of the ancient and etched blocks, in the original's {@code BlockHalfSlab.parents} order, by the parent block's id. */
    public static final List<String> SLAB_PARENTS = List.of("gold_etched_obsidian", "ancient_bricks", "ancient_cobblestone",
            "ancient_mossy_cobblestone", "ancient_diamond_block", "ancient_gold_block", "ancient_iron_block", "ancient_lapis_block");

    /** The blocks whose original {@code stabilise()} / {@code canStabaliseInfusion} is true: they go in {@code thaumaturge:infusion_stabilisers}. */
    public static final List<String> STABILISERS = List.of("quicksilver_block", "quicksilver_brick", "salis_mundus_block",
            "air_crystal_block", "fire_crystal_block", "water_crystal_block", "earth_crystal_block", "order_crystal_block",
            "entropy_crystal_block", "mixed_crystal_block", "tainted_crystal_block",
            "air_crystal_slab", "fire_crystal_slab", "water_crystal_slab", "earth_crystal_slab", "order_crystal_slab",
            "entropy_crystal_slab", "mixed_crystal_slab", "tainted_crystal_slab");

    private static <T extends Block> DeferredBlock<T> decor(String id, Supplier<T> block) {
        DeferredBlock<T> registered = BLOCKS.register(id, block);
        DECOR.put(id, registered);
        return registered;
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<Block> QUICKSILVER_BLOCK = decor("quicksilver_block",
            () -> new Block(stone(0.5F, 0.5F).mapColor(MapColor.METAL)));
    /** {@code isGlass}: non-opaque, light opacity 7, drawn translucent. */
    public static final DeferredBlock<GlassyBlock> QUICKSILVER_BRICK = decor("quicksilver_brick",
            () -> new GlassyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.5F).noOcclusion().requiresCorrectToolForDrops()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<Block> SALIS_MUNDUS_BLOCK = decor("salis_mundus_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0F).sound(SoundType.SAND)));
    public static final DeferredBlock<Block> GOLD_ETCHED_OBSIDIAN = decor("gold_etched_obsidian", () -> new Block(stone(3.0F, 3.0F)));
    public static final DeferredBlock<Block> IRON_FRAMED_GREATWOOD = decor("iron_framed_greatwood",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD)));

    public static final DeferredBlock<Block> ANCIENT_COBBLESTONE = decor("ancient_cobblestone", () -> new Block(stone(1.0F, 0.6F)));
    public static final DeferredBlock<Block> ANCIENT_MOSSY_COBBLESTONE = decor("ancient_mossy_cobblestone", () -> new Block(stone(1.0F, 0.6F)));
    /** The original's falling block of sand material: hardness 0.6, resistance 0, gravel sound. */
    public static final DeferredBlock<ColoredFallingBlock> ANCIENT_GRAVEL = decor("ancient_gravel",
            () -> new ColoredFallingBlock(new ColorRGBA(-8356741), BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(0.6F, 0.0F).sound(SoundType.GRAVEL)));
    public static final DeferredBlock<Block> ANCIENT_BRICKS = decor("ancient_bricks", () -> new Block(stone(1.0F, 0.6F)));
    public static final DeferredBlock<Block> ANCIENT_LAPIS_BLOCK = decor("ancient_lapis_block", () -> new Block(stone(1.0F, 0.6F)));
    public static final DeferredBlock<Block> ANCIENT_IRON_BLOCK = decor("ancient_iron_block", () -> new Block(stone(1.0F, 0.6F)));
    public static final DeferredBlock<Block> ANCIENT_GOLD_BLOCK = decor("ancient_gold_block", () -> new Block(stone(1.0F, 0.6F)));
    public static final DeferredBlock<Block> ANCIENT_DIAMOND_BLOCK = decor("ancient_diamond_block", () -> new Block(stone(1.0F, 0.6F)));

    /** The slabs of the ancient and etched blocks: hardness 1.0, resistance 10 (6.0 here). Slab ids: {@code ancient_brick_slab} for the bricks. */
    public static String slabId(String parent) {
        return (parent.equals("ancient_bricks") ? "ancient_brick" : parent.replace("_block", "")) + "_slab";
    }

    /** The crystal blocks: hardness 0.7, resistance 1.0 (0.6), light 0.5 (7), the host's crystal step sound. Opaque, as the original's. */
    private static BlockBehaviour.Properties crystal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.7F, 0.6F).lightLevel(s -> 7)
                .sound(TTSoundTypes.CRYSTAL);
    }

    static {
        for (String kind : CRYSTAL_KINDS) {
            decor(kind + "_crystal_block", () -> new Block(crystal()));
        }
        for (String kind : CRYSTAL_KINDS) {
            decor(kind + "_crystal_slab", () -> new SlabBlock(crystal()));
        }
        for (String parent : SLAB_PARENTS) {
            decor(slabId(parent), () -> new SlabBlock(stone(1.0F, 6.0F)));
        }
    }

    // ---- B5b: plants and pyrofluid (1.3's TBBlocks.java:88-120)
    private static BlockBehaviour.Properties plant(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(sound)
                .pushReaction(PushReaction.DESTROY);
    }

    /** Every {@link TBCropBlock} by plant: plax, metalleat, lazullia, lucrite (eight ages), void crop, sweed, glieonia, primal shroom, knose (four). */
    public static final Map<TBCropBlock.Plant, DeferredBlock<TBCropBlock>> CROPS = new LinkedHashMap<>();
    static {
        for (TBCropBlock.Plant p : TBCropBlock.Plant.values()) {
            boolean eight = p == TBCropBlock.Plant.PLAX || p == TBCropBlock.Plant.METALLEAT || p == TBCropBlock.Plant.LAZULLIA
                    || p == TBCropBlock.Plant.LUCRITE;
            SoundType sound = p.crop ? SoundType.CROP : SoundType.GRASS;
            CROPS.put(p, BLOCKS.register(p.id, () -> eight ? new TBCropBlock(plant(sound), p) : new TBCropBlock.Short(plant(sound), p)));
        }
    }
    public static final DeferredBlock<AureliaBlock> AURELIA = BLOCKS.register("aurelia",
            () -> new AureliaBlock(plant(SoundType.GRASS).lightLevel(s -> 7)));
    public static final DeferredBlock<AureliaPetalBlock> AURELIA_PETAL = BLOCKS.register("aurelia_petal",
            () -> new AureliaPetalBlock(plant(SoundType.GRASS).lightLevel(s -> 4)));
    public static final DeferredBlock<FlaxiumBlock> FLAXIUM = BLOCKS.register("flaxium", () -> new FlaxiumBlock(plant(SoundType.GRASS)));
    public static final DeferredBlock<BriarBlock> BRIAR = BLOCKS.register("briar", () -> new BriarBlock(plant(SoundType.GRASS)));
    public static final DeferredBlock<RainbowCactusBlock> RAINBOW_CACTUS = BLOCKS.register("rainbow_cactus",
            () -> new RainbowCactusBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).randomTicks().strength(0.5F).sound(SoundType.WOOL)));
    public static final DeferredBlock<RedlonStemBlock> REDLON_STEM = BLOCKS.register("redlon_stem",
            () -> new RedlonStemBlock(plant(SoundType.HARD_CROP)));
    /** The stem once its fruit grew (vanilla's attached stem, keyed to the stem, the redstone block and the seeds, in that order). */
    public static final DeferredBlock<net.minecraft.world.level.block.AttachedStemBlock> REDLON_STEM_ATTACHED = BLOCKS.register("redlon_stem_attached",
            () -> new net.minecraft.world.level.block.AttachedStemBlock(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumicbases", "redlon_stem")),
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                            net.minecraft.resources.ResourceLocation.withDefaultNamespace("redstone_block")),
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,
                            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumicbases", "redlon_seeds")),
                    plant(SoundType.HARD_CROP)));
    /** Hardness 5 once hardened (the original's), light 15; the stage property decides whether it can be broken. */
    public static final DeferredBlock<PyrofluidBlock> PYROFLUID = BLOCKS.register("pyrofluid",
            () -> new PyrofluidBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(5.0F).lightLevel(s -> 15).noOcclusion()
                    .sound(SoundType.STONE)));

    // ---- B6: the four trees and their wood (1.3's BlockTBLog/BlockTBLeaves/BlockTBSapling, 1.8.9's planks and wood slabs)
    public static final Map<TBTree, DeferredBlock<TBLogBlock>> LOGS = new EnumMap<>(TBTree.class);
    public static final Map<TBTree, DeferredBlock<TBLeavesBlock>> LEAVES = new EnumMap<>(TBTree.class);
    public static final Map<TBTree, DeferredBlock<TBSaplingBlock>> SAPLINGS = new EnumMap<>(TBTree.class);
    public static final Map<TBTree, DeferredBlock<TBPlanksBlock>> PLANKS = new EnumMap<>(TBTree.class);
    public static final Map<TBTree, DeferredBlock<SlabBlock>> SLABS = new EnumMap<>(TBTree.class);

    private static MapColor treeColor(TBTree t) {
        return switch (t) {
            case GOLDEN_OAK -> MapColor.GOLD;
            case PEACEFUL -> MapColor.COLOR_GREEN;
            case NETHER -> MapColor.NETHER;
            case ENDER -> MapColor.COLOR_BLACK;
        };
    }

    static {
        for (TBTree t : TBTree.values()) {
            // Log: BlockOldLog's numbers (hardness 2, resistance 2 on 1.21's scale), wood sound; the nether wood is not ignited by lava.
            LOGS.put(t, BLOCKS.register(t.log(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(treeColor(t)).instrument(NoteBlockInstrument.BASS)
                        .strength(2.0F).sound(SoundType.WOOD);
                BlockBehaviour.Properties q = t.fireSource ? p : p.ignitedByLava();
                return t == TBTree.PEACEFUL ? new dev.movingcastle.thaumicbases.block.PeacefulLogBlock(q) : new TBLogBlock(t, q);
            }));
            // Leaves: BlockLeaves' numbers (hardness 0.2); the ender leaves are light 11 (BlockTBLeaves.getLightValue).
            LEAVES.put(t, BLOCKS.register(t.leaves(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks()
                        .sound(SoundType.GRASS).noOcclusion().isValidSpawn((s, l, pos, e) -> e == EntityType.OCELOT || e == EntityType.PARROT)
                        .isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false).pushReaction(PushReaction.DESTROY)
                        .isRedstoneConductor((s, l, pos) -> false);
                if (!t.fireSource) {
                    p = p.ignitedByLava();
                }
                if (t.dragonImmune) {
                    p = p.lightLevel(s -> 11);
                }
                return new TBLeavesBlock(t, p);
            }));
            SAPLINGS.put(t, BLOCKS.register(t.sapling(), () -> new TBSaplingBlock(TBTreeGrowers.of(t),
                    BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)
                            .pushReaction(PushReaction.DESTROY))));
            // Planks: hardness 2, resistance 45 in 1.7.10's units = 27 on 1.21's scale (x 0.6, as B5a); wood sound.
            PLANKS.put(t, BLOCKS.register(t.planks(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(treeColor(t)).instrument(NoteBlockInstrument.BASS)
                        .strength(2.0F, 27.0F).sound(SoundType.WOOD);
                return new TBPlanksBlock(t, t.fireSource ? p : p.ignitedByLava());
            }));
            // Wood slab: hardness 2, resistance 1.0 (0.6 here). The original sets no fire info on the slabs, so they stay inert.
            SLABS.put(t, BLOCKS.register(t.slab(), () -> new SlabBlock(BlockBehaviour.Properties.of().mapColor(treeColor(t))
                    .instrument(NoteBlockInstrument.BASS).strength(2.0F, 0.6F).sound(SoundType.WOOD))));
        }
    }

    // ---- B7: fire, spikes, the Crying Obelisk (1.3's TBBlocks.java:121-127, 198-199). Resistances converted to 1.21's scale (x 0.6), as B5a.
    /** Light 15 at every stage (the original lit it even unlit); hardness 1, resistance 1 (0.6). */
    public static final DeferredBlock<TBCampfireBlock> CAMPFIRE = BLOCKS.register("campfire",
            () -> new TBCampfireBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F, 0.6F).sound(SoundType.WOOD)
                    .lightLevel(s -> 15).noOcclusion()));
    public static final DeferredBlock<TBBrazierBlock> BRAZIER = BLOCKS.register("brazier",
            () -> new TBBrazierBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F, 0.6F).sound(SoundType.STONE)
                    .lightLevel(s -> 15).noOcclusion()));
    /** The three spike blocks by kind: hardness 3, resistance 3 (1.8), metal sound; no tool needed (the original set none). */
    public static final Map<SpikeBlock.Kind, DeferredBlock<SpikeBlock>> SPIKES = new EnumMap<>(SpikeBlock.Kind.class);
    static {
        for (SpikeBlock.Kind kind : SpikeBlock.Kind.values()) {
            SPIKES.put(kind, BLOCKS.register(kind.blockId(), () -> new SpikeBlock(kind, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(3.0F, 1.8F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY))));
        }
    }
    /** Hardness 10, resistance 10 (6.0), pickaxe of diamond level (the original's harvest level 3). */
    public static final DeferredBlock<CryingObeliskBlock> CRYING_OBELISK = BLOCKS.register("crying_obelisk",
            () -> new CryingObeliskBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(10.0F, 6.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));

    // ---- B7 part B: the anvils (1.3's TBBlocks.java:184-189). Three blocks each (intact, chipped, damaged), vanilla's way; not in minecraft:anvil.
    /** Thaumium: hardness 6, resistance 16 (9.6). Void: hardness 12, resistance 3,600,000 (Float.MAX_VALUE in the original), diamond pickaxe, random ticks. */
    public static final Map<TBAnvilBlock.Kind, List<DeferredBlock<TBAnvilBlock>>> ANVILS = new EnumMap<>(TBAnvilBlock.Kind.class);
    static {
        for (TBAnvilBlock.Kind kind : TBAnvilBlock.Kind.values()) {
            List<DeferredBlock<TBAnvilBlock>> states = new java.util.ArrayList<>();
            for (int damage = 0; damage < 3; damage++) {
                final int d = damage;
                states.add(BLOCKS.register(kind.blockId(damage), () -> {
                    BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(kind == TBAnvilBlock.Kind.VOID ? MapColor.COLOR_PURPLE : MapColor.METAL)
                            .sound(SoundType.ANVIL).pushReaction(PushReaction.BLOCK);
                    if (kind == TBAnvilBlock.Kind.VOID) {
                        p = p.strength(12.0F, 3600000.0F).requiresCorrectToolForDrops().randomTicks();
                    } else {
                        p = p.strength(6.0F, 9.6F);
                    }
                    return new TBAnvilBlock(kind, d, p);
                }));
            }
            ANVILS.put(kind, states);
        }
    }

    // ---- B10: the Thaumic Relocator (1.3's BlockRelocator: wood material, hardness 2.5, resistance 15 = 9.0 on 1.21's scale, wood sound)
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBRelocatorBlock> RELOCATOR_PUSH = BLOCKS.register("relocator_push",
            () -> new dev.movingcastle.thaumicbases.block.TBRelocatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.5F, 9.0F).sound(SoundType.WOOD).noOcclusion(), false));
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBRelocatorBlock> RELOCATOR_PULL = BLOCKS.register("relocator_pull",
            () -> new dev.movingcastle.thaumicbases.block.TBRelocatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.5F, 9.0F).sound(SoundType.WOOD).noOcclusion(), true));

    // ---- B10 part B. Overchanter: hardness 5, resistance 5 (3.0), pickaxe of harvest level 3 (diamond), as BlockOverchanter. Deconstructor: stone material,
    // the original set no hardness (0, instant) and no tool.
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBOverchanterBlock> OVERCHANTER = BLOCKS.register("overchanter",
            () -> new dev.movingcastle.thaumicbases.block.TBOverchanterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(5.0F, 3.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBEntityDeconstructorBlock> ENTITY_DECONSTRUCTOR = BLOCKS.register(
            "entity_deconstructor", () -> new dev.movingcastle.thaumicbases.block.TBEntityDeconstructorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(0.0F).sound(SoundType.STONE).noOcclusion()));

    // ---- B12b: the Alumentum Alchemical Furnace, properties as the host's smelter_basic (TTBlocks.java:218-227; lit light 13)
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.AlumentumFurnaceBlock> ALUMENTUM_FURNACE = BLOCKS.register("alumentum_alchemical_furnace",
            () -> new dev.movingcastle.thaumicbases.block.AlumentumFurnaceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 20.0F)
                    .sound(SoundType.METAL).instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                    .lightLevel(bs -> bs.getValue(com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockSmelter.LIT) ? 13 : 0)));

    // ---- B11: the Node Focus Manipulator (BlockNodeManipulator: stone material, hardness 1)
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBNodeManipulatorBlock> NODE_MANIPULATOR = BLOCKS.register("node_manipulator",
            () -> new dev.movingcastle.thaumicbases.block.TBNodeManipulatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.0F).sound(SoundType.STONE).noOcclusion()));

    // ---- B11 part B: the Node Linking Device (1.3) and the Aura Linking Device (1.8.9); BlockNodeLinker: stone, hardness 1, not opaque
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBNodeLinkerBlock> NODE_LINKER = BLOCKS.register("node_linker",
            () -> new dev.movingcastle.thaumicbases.block.TBNodeLinkerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.0F).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<dev.movingcastle.thaumicbases.block.TBAuraLinkerBlock> AURA_LINKER = BLOCKS.register("aura_linker",
            () -> new dev.movingcastle.thaumicbases.block.TBAuraLinkerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.0F).sound(SoundType.STONE).noOcclusion()));

    private TBBlocks() {
    }
}
