package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.bracelet.TBBracelets;
import dev.movingcastle.thaumicbases.item.MortarItem;
import dev.movingcastle.thaumicbases.item.SmokingPipeItem;
import dev.movingcastle.thaumicbases.item.TobaccoItem;
import java.util.ArrayList;
import java.util.EnumMap;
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

    /** Creative tab order. */
    public static List<DeferredItem<? extends Item>> inTabOrder() {
        List<DeferredItem<? extends Item>> out = new ArrayList<>(List.of(TOBACCO_SEEDS, TOBACCO_LEAVES, MORTAR));
        out.addAll(POWDERS.values());
        out.add(GREATWOOD_PIPE);
        out.add(SILVERWOOD_PIPE);
        out.addAll(TBBracelets.items());
        return out;
    }

    private TBItems() {
    }
}
