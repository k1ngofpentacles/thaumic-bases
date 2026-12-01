package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.bracelet.TBBracelets;
import dev.movingcastle.thaumicbases.block.SpikeBlock;
import dev.movingcastle.thaumicbases.block.TBAnvilBlock;
import dev.movingcastle.thaumicbases.item.HerobrinesScytheItem;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandRod;
import net.neoforged.neoforge.registries.DeferredBlock;
import dev.movingcastle.thaumicbases.item.BloodyArmorItem;
import dev.movingcastle.thaumicbases.item.VoidFlintAndSteelItem;
import dev.movingcastle.thaumicbases.item.VoidShearsItem;
import dev.movingcastle.thaumicbases.item.MortarItem;
import dev.movingcastle.thaumicbases.item.SmokingPipeItem;
import dev.movingcastle.thaumicbases.item.ThauminiteArmorItem;
import dev.movingcastle.thaumicbases.item.ThauminiteCompassItem;
import com.leclowndu93150.thaumaturge.api.items.ChargeDisplay;
import com.leclowndu93150.thaumaturge.api.items.ChargeProfile;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandCap;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import dev.movingcastle.thaumicbases.item.CrystalClusterItem;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import dev.movingcastle.thaumicbases.item.TobaccoItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items (B1: tobacco, mortar, nine powders, two pipes). */
public final class TBItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicBases.MODID);

    public static final DeferredItem<Item> TOBACCO_SEEDS = ITEMS.register("tobacco_seeds",
            () -> new ItemNameBlockItem(TBBlocks.TOBACCO.get(), new Item.Properties()));
    /** The original's "Tobacco Leaves Pile" ({@code resource:7}). */
    public static final DeferredItem<Item> TOBACCO_LEAVES = ITEMS.registerSimpleItem("tobacco_leaves", new Item.Properties());
    public static final DeferredItem<MortarItem> MORTAR = ITEMS.register("mortar", () -> new MortarItem(new Item.Properties()));

    /** The nine powders, by flavour. */
    public static final Map<TobaccoItem.Flavour, DeferredItem<TobaccoItem>> POWDERS = new EnumMap<>(TobaccoItem.Flavour.class);
    static {
        for (TobaccoItem.Flavour f : TobaccoItem.Flavour.values()) {
            POWDERS.put(f, ITEMS.register(f.id, () -> new TobaccoItem(f, new Item.Properties())));
        }
    }

    public static final DeferredItem<SmokingPipeItem> GREATWOOD_PIPE = ITEMS.register("greatwood_pipe",
            () -> new SmokingPipeItem(false, new Item.Properties()));
    public static final DeferredItem<SmokingPipeItem> SILVERWOOD_PIPE = ITEMS.register("silverwood_pipe",
            () -> new SmokingPipeItem(true, new Item.Properties()));

    // ---- B3: thauminite (1.3's TBItems.java:48-79, 205-206; the compass is 1.8.9's)
    public static final DeferredItem<Item> THAUMINITE_NUGGET = ITEMS.registerSimpleItem("thauminite_nugget", new Item.Properties());
    public static final DeferredItem<Item> THAUMINITE_INGOT = ITEMS.registerSimpleItem("thauminite_ingot", new Item.Properties());
    public static final DeferredItem<BlockItem> THAUMINITE_BLOCK = ITEMS.registerSimpleBlockItem(TBBlocks.THAUMINITE_BLOCK);
    public static final DeferredItem<BlockItem> VOID_BLOCK = ITEMS.registerSimpleBlockItem(TBBlocks.VOID_BLOCK);
    // Attribute shape as the host's thaumium tools (TTItems.java:244-260).
    public static final DeferredItem<Item> THAUMINITE_SWORD = ITEMS.registerItem("thauminite_sword",
            p -> new SwordItem(TBMaterials.TOOL, p.attributes(SwordItem.createAttributes(TBMaterials.TOOL, 3.0F, -2.4F))));
    public static final DeferredItem<Item> THAUMINITE_PICKAXE = ITEMS.registerItem("thauminite_pickaxe",
            p -> new PickaxeItem(TBMaterials.TOOL, p.attributes(DiggerItem.createAttributes(TBMaterials.TOOL, 1.0F, -2.8F))));
    public static final DeferredItem<Item> THAUMINITE_AXE = ITEMS.registerItem("thauminite_axe",
            p -> new AxeItem(TBMaterials.TOOL, p.attributes(DiggerItem.createAttributes(TBMaterials.TOOL, 4.5F, -3.0F))));
    public static final DeferredItem<Item> THAUMINITE_SHOVEL = ITEMS.registerItem("thauminite_shovel",
            p -> new ShovelItem(TBMaterials.TOOL, p.attributes(DiggerItem.createAttributes(TBMaterials.TOOL, 1.5F, -3.0F))));
    public static final DeferredItem<Item> THAUMINITE_HOE = ITEMS.registerItem("thauminite_hoe",
            p -> new HoeItem(TBMaterials.TOOL, p.attributes(HoeItem.createAttributes(TBMaterials.TOOL, -3.0F, 0.0F))));
    public static final DeferredItem<Item> THAUMINITE_SHEARS = ITEMS.registerItem("thauminite_shears",
            p -> new ShearsItem(p.durability(TBMaterials.TOOL_DURABILITY).component(DataComponents.TOOL, ShearsItem.createToolProperties())));
    public static final DeferredItem<Item> THAUMINITE_HELMET = armour("thauminite_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<Item> THAUMINITE_CHESTPLATE = armour("thauminite_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> THAUMINITE_LEGGINGS = armour("thauminite_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> THAUMINITE_BOOTS = armour("thauminite_boots", ArmorItem.Type.BOOTS);
    public static final DeferredItem<ItemWandCap> WAND_CAP_THAUMINITE = ITEMS.registerItem("wand_cap_thauminite",
            p -> new ItemWandCap(p, TBMaterials.CAP));
    public static final DeferredItem<ThauminiteCompassItem> THAUMINITE_COMPASS = ITEMS.registerItem("thauminite_compass",
            ThauminiteCompassItem::new);

    // ---- B4 (1.8.9): brass cap, crystal clusters, ukuleles
    public static final DeferredItem<ItemWandCap> WAND_CAP_BRASS = ITEMS.registerItem("wand_cap_brass",
            p -> new ItemWandCap(p, TBMaterials.CAP_BRASS));
    public static final Map<CrystalClusterItem.Kind, DeferredItem<CrystalClusterItem>> CLUSTERS = new EnumMap<>(CrystalClusterItem.Kind.class);
    /** U-2: the one Magical Ukulele. */
    public static final DeferredItem<UkuleleItem> UKULELE = ITEMS.registerItem("simple_ukulele",
            p -> new UkuleleItem(p.stacksTo(1).rarity(Rarity.RARE)));
    /** Kept as a one-entry map (SIMPLE) so client code that lists the ukulele items compiles unchanged. */
    public static final Map<UkuleleVariant, DeferredItem<UkuleleItem>> UKULELES = new EnumMap<>(Map.of(UkuleleVariant.SIMPLE, UKULELE));
    static {
        for (CrystalClusterItem.Kind k : CrystalClusterItem.Kind.values()) {
            CLUSTERS.put(k, ITEMS.registerItem(k.itemPath(), p -> new CrystalClusterItem(k, p)));
        }
    }

    /** B5a: the block item of every decor block, by registry path (same order as {@code TBBlocks.DECOR}). */
    public static final Map<String, DeferredItem<BlockItem>> DECOR = new LinkedHashMap<>();
    static {
        TBBlocks.DECOR.forEach((id, block) -> DECOR.put(id, ITEMS.registerSimpleBlockItem(block)));
    }

    // ---- B5b: seeds, plant items, fragments, syrup, the pyrofluid bucket
    /** Seed and plant items by registry path, in tab order. */
    public static final Map<String, DeferredItem<Item>> PLANTS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> FRAGMENTS = new LinkedHashMap<>();
    static {
        for (var e : TBBlocks.CROPS.entrySet()) {
            var block = e.getValue();
            String seed = e.getKey().seedId();
            PLANTS.put(seed, e.getKey() == dev.movingcastle.thaumicbases.block.TBCropBlock.Plant.SHROOM
                    ? ITEMS.registerItem(seed, p -> new BlockItem(block.get(), p))
                    : ITEMS.registerItem(seed, p -> new ItemNameBlockItem(block.get(), p)));
        }
        PLANTS.put("redlon_seeds", ITEMS.registerItem("redlon_seeds", p -> new ItemNameBlockItem(TBBlocks.REDLON_STEM.get(), p)));
        PLANTS.put("aurelia", ITEMS.registerItem("aurelia", p -> new BlockItem(TBBlocks.AURELIA.get(), p)));
        PLANTS.put("flaxium", ITEMS.registerItem("flaxium", p -> new BlockItem(TBBlocks.FLAXIUM.get(), p)));
        PLANTS.put("briar", ITEMS.registerItem("briar", p -> new net.minecraft.world.item.DoubleHighBlockItem(TBBlocks.BRIAR.get(), p)));
        PLANTS.put("rainbow_cactus", ITEMS.registerItem("rainbow_cactus", p -> new BlockItem(TBBlocks.RAINBOW_CACTUS.get(), p)));
        for (String kind : dev.movingcastle.thaumicbases.item.FragmentItem.KINDS) {
            FRAGMENTS.put(kind, ITEMS.registerItem(kind + "_fragment", p -> new dev.movingcastle.thaumicbases.item.FragmentItem(kind, p)));
        }
    }
    public static final DeferredItem<Item> BRIAR_SEEDBAG = ITEMS.registerSimpleItem("briar_seedbag", new Item.Properties());
    public static final DeferredItem<Item> AURELIA_PETAL = ITEMS.registerSimpleItem("aurelia_petal", new Item.Properties());
    public static final DeferredItem<Item> ROSEHIP_SYRUP = ITEMS.registerItem("rosehip_syrup",
            p -> new dev.movingcastle.thaumicbases.item.RosehipSyrupItem(p.stacksTo(16)));
    public static final DeferredItem<Item> PYROFLUID_BUCKET = ITEMS.registerItem("pyrofluid_bucket",
            p -> new dev.movingcastle.thaumicbases.item.PyrofluidBucketItem(p.stacksTo(1)));

    /** B6: the block items of the four trees' wood, leaves and saplings, per tree in tab order (log, planks, slab, leaves, sapling). */
    public static final Map<dev.movingcastle.thaumicbases.tree.TBTree, List<DeferredItem<BlockItem>>> TREE_ITEMS =
            new EnumMap<>(dev.movingcastle.thaumicbases.tree.TBTree.class);
    static {
        for (dev.movingcastle.thaumicbases.tree.TBTree t : dev.movingcastle.thaumicbases.tree.TBTree.values()) {
            TREE_ITEMS.put(t, List.of(ITEMS.registerSimpleBlockItem(TBBlocks.LOGS.get(t)), ITEMS.registerSimpleBlockItem(TBBlocks.PLANKS.get(t)),
                    ITEMS.registerSimpleBlockItem(TBBlocks.SLABS.get(t)), ITEMS.registerSimpleBlockItem(TBBlocks.LEAVES.get(t)),
                    ITEMS.registerSimpleBlockItem(TBBlocks.SAPLINGS.get(t))));
        }
    }

    // ---- B7: fire, spikes, bloody robes, void tools, the Crying Obelisk
    public static final DeferredItem<BlockItem> CAMPFIRE = ITEMS.registerSimpleBlockItem(TBBlocks.CAMPFIRE);
    public static final DeferredItem<BlockItem> BRAZIER = ITEMS.registerSimpleBlockItem(TBBlocks.BRAZIER);
    public static final Map<SpikeBlock.Kind, DeferredItem<BlockItem>> SPIKES = new EnumMap<>(SpikeBlock.Kind.class);
    static {
        for (SpikeBlock.Kind kind : SpikeBlock.Kind.values()) {
            SPIKES.put(kind, ITEMS.registerSimpleBlockItem(TBBlocks.SPIKES.get(kind)));
        }
    }
    public static final DeferredItem<Item> BLOODY_FABRIC = ITEMS.registerSimpleItem("bloody_fabric", new Item.Properties());
    public static final DeferredItem<Item> BLOODY_ROBE = bloody("bloody_robe", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<Item> BLOODY_LEGGINGS = bloody("bloody_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<Item> BLOODY_BOOTS = bloody("bloody_boots", ArmorItem.Type.BOOTS);
    /** Uses of the void shears and the void flint and steel (1.3's {@code TBItems.java:124-135}). */
    public static final int VOID_TOOL_DURABILITY = 184;
    public static final DeferredItem<Item> VOID_SHEARS = ITEMS.registerItem("void_shears",
            p -> new VoidShearsItem(p.durability(VOID_TOOL_DURABILITY).rarity(Rarity.UNCOMMON)
                    .component(DataComponents.TOOL, ShearsItem.createToolProperties())));
    public static final DeferredItem<Item> VOID_FLINT_AND_STEEL = ITEMS.registerItem("void_flint_and_steel",
            p -> new VoidFlintAndSteelItem(p.durability(VOID_TOOL_DURABILITY).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> CRYING_OBELISK = ITEMS.registerSimpleBlockItem(TBBlocks.CRYING_OBELISK);

    // ---- B7 part B: anvils (three blocks each), wand rods and staff cores, the scythe
    public static final Map<TBAnvilBlock.Kind, List<DeferredItem<BlockItem>>> ANVILS = new EnumMap<>(TBAnvilBlock.Kind.class);
    static {
        for (TBAnvilBlock.Kind kind : TBAnvilBlock.Kind.values()) {
            List<DeferredItem<BlockItem>> states = new ArrayList<>();
            for (DeferredBlock<TBAnvilBlock> block : TBBlocks.ANVILS.get(kind)) {
                states.add(ITEMS.registerSimpleBlockItem(block));
            }
            ANVILS.put(kind, states);
        }
    }
    public static final DeferredItem<ItemWandRod> THAUMIUM_WAND_ROD = ITEMS.registerItem("thaumium_wand_rod", p -> new ItemWandRod(p, TBRods.THAUMIUM));
    public static final DeferredItem<ItemWandRod> VOID_WAND_ROD = ITEMS.registerItem("void_wand_rod", p -> new ItemWandRod(p, TBRods.VOID));
    public static final DeferredItem<ItemWandRod> THAUMIUM_STAFF_ROD = ITEMS.registerItem("thaumium_staff_rod", p -> new ItemWandRod(p, TBRods.THAUMIUM_STAFF));
    public static final DeferredItem<ItemWandRod> VOID_STAFF_ROD = ITEMS.registerItem("void_staff_rod", p -> new ItemWandRod(p, TBRods.VOID_STAFF));
    /** 1561 uses (diamond's) come from the tier. */
    public static final DeferredItem<Item> HEROBRINES_SCYTHE = ITEMS.registerItem("herobrines_scythe",
            p -> new HerobrinesScytheItem(p.rarity(Rarity.UNCOMMON)));

    /** B9: Thaumaturge's Revolver (1561 uses and rare come from the item; the upgrades, shots, jar and barrel are data components). */
    public static final DeferredItem<Item> REVOLVER = ITEMS.registerItem("revolver", dev.movingcastle.thaumicbases.item.RevolverItem::new);
    // ---- B10: the Thaumic Relocator
    public static final DeferredItem<BlockItem> RELOCATOR_PUSH = ITEMS.registerSimpleBlockItem(TBBlocks.RELOCATOR_PUSH);
    public static final DeferredItem<BlockItem> RELOCATOR_PULL = ITEMS.registerSimpleBlockItem(TBBlocks.RELOCATOR_PULL);
    public static final DeferredItem<BlockItem> OVERCHANTER = ITEMS.registerSimpleBlockItem(TBBlocks.OVERCHANTER);
    public static final DeferredItem<BlockItem> ENTITY_DECONSTRUCTOR = ITEMS.registerSimpleBlockItem(TBBlocks.ENTITY_DECONSTRUCTOR);
    // ---- B12b: the Alumentum Alchemical Furnace
    public static final DeferredItem<BlockItem> ALUMENTUM_FURNACE = ITEMS.registerSimpleBlockItem(TBBlocks.ALUMENTUM_FURNACE);
    /** B12b part 3: the flask. Stack size 1 (TBItems.java:117 of the original). */
    public static final DeferredItem<Item> CONCENTRATED_TAINT = ITEMS.registerItem("concentrated_taint", p -> new dev.movingcastle.thaumicbases.item.ConcentratedTaintItem(p.stacksTo(1)));
    // ---- B11: the Node Focus Manipulator and its ten foci
    public static final DeferredItem<BlockItem> NODE_MANIPULATOR = ITEMS.registerSimpleBlockItem(TBBlocks.NODE_MANIPULATOR);
    public static final DeferredItem<BlockItem> NODE_LINKER = ITEMS.registerSimpleBlockItem(TBBlocks.NODE_LINKER);
    public static final DeferredItem<BlockItem> AURA_LINKER = ITEMS.registerSimpleBlockItem(TBBlocks.AURA_LINKER);
    public static final Map<dev.movingcastle.thaumicbases.node.NodeFocus, DeferredItem<dev.movingcastle.thaumicbases.item.NodeFocusItem>> NODE_FOCI =
            new EnumMap<>(dev.movingcastle.thaumicbases.node.NodeFocus.class);
    static {
        for (dev.movingcastle.thaumicbases.node.NodeFocus focus : dev.movingcastle.thaumicbases.node.NodeFocus.values()) {
            NODE_FOCI.put(focus, ITEMS.registerItem("node_focus_" + focus.id(), p -> new dev.movingcastle.thaumicbases.item.NodeFocusItem(focus, p)));
        }
    }

    private static DeferredItem<Item> bloody(String id, ArmorItem.Type type) {
        return ITEMS.registerItem(id, p -> new BloodyArmorItem(TBMaterials.BLOODY, type,
                p.durability(type.getDurability(TBMaterials.BLOODY_DURABILITY_FACTOR))));
    }

    /** The ukuleles' host charge profile (decision D4 A: one pool of 300 vis), set as a default component once the host's registered. */
    public static void defaultComponents(ModifyDefaultComponentsEvent event) {
        ChargeProfile profile = new ChargeProfile(UkuleleVariant.CAPACITY, ChargeDisplay.ALWAYS);
        for (DeferredItem<UkuleleItem> item : UKULELES.values()) {
            event.modify(item.get(), b -> b.set(TTDataComponents.RECHARGEABLE.get(), profile));
        }
    }

    private static DeferredItem<Item> armour(String id, ArmorItem.Type type) {
        return ITEMS.registerItem(id, p -> new ThauminiteArmorItem(TBMaterials.ARMOR, type,
                p.durability(type.getDurability(TBMaterials.ARMOR_DURABILITY_FACTOR))));
    }

    /** Creative tab order. */
    public static List<DeferredItem<? extends Item>> inTabOrder() {
        List<DeferredItem<? extends Item>> out = new ArrayList<>(List.of(TOBACCO_SEEDS, TOBACCO_LEAVES, MORTAR));
        out.addAll(POWDERS.values());
        out.add(GREATWOOD_PIPE);
        out.add(SILVERWOOD_PIPE);
        out.addAll(TBBracelets.items());
        out.addAll(List.of(THAUMINITE_NUGGET, THAUMINITE_INGOT, THAUMINITE_BLOCK, VOID_BLOCK, THAUMINITE_SWORD, THAUMINITE_PICKAXE, THAUMINITE_AXE,
                THAUMINITE_SHOVEL, THAUMINITE_HOE, THAUMINITE_SHEARS, THAUMINITE_HELMET, THAUMINITE_CHESTPLATE, THAUMINITE_LEGGINGS,
                THAUMINITE_BOOTS, WAND_CAP_THAUMINITE, THAUMINITE_COMPASS, WAND_CAP_BRASS));
        out.addAll(CLUSTERS.values());
        out.addAll(UKULELES.values());
        out.addAll(DECOR.values());
        out.addAll(PLANTS.values());
        out.addAll(FRAGMENTS.values());
        out.addAll(List.of(BRIAR_SEEDBAG, AURELIA_PETAL, ROSEHIP_SYRUP, PYROFLUID_BUCKET));
        TREE_ITEMS.values().forEach(out::addAll);
        out.addAll(List.of(CAMPFIRE, BRAZIER));
        out.addAll(SPIKES.values());
        out.addAll(List.of(BLOODY_FABRIC, BLOODY_ROBE, BLOODY_LEGGINGS, BLOODY_BOOTS, VOID_SHEARS, VOID_FLINT_AND_STEEL, CRYING_OBELISK));
        ANVILS.values().forEach(out::addAll);
        out.addAll(List.of(THAUMIUM_WAND_ROD, VOID_WAND_ROD, THAUMIUM_STAFF_ROD, VOID_STAFF_ROD, HEROBRINES_SCYTHE, REVOLVER, RELOCATOR_PUSH, RELOCATOR_PULL, OVERCHANTER, ENTITY_DECONSTRUCTOR, NODE_MANIPULATOR, NODE_LINKER, AURA_LINKER, ALUMENTUM_FURNACE, CONCENTRATED_TAINT));
        out.addAll(NODE_FOCI.values());
        return out;
    }

    private TBItems() {
    }
}
