package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandRodPrimalOnUpdate;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletKind;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.registry.TBItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Thaumic Bases' thirteen casting bracelets (1.3's {@code ItemCastingBracelet}, {@code TBItems.java:196-213}). Capacities and
 * caps are the original's; the recharge is the host's {@link WandRodPrimalOnUpdate}, as 1.3's rods carried it (the thaumium, void and
 * primal rods restore all primals, the elemental ones one primal). The thaumium bracelet carries the thauminite cap (B3).
 */
public final class TBBracelets {
    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, ThaumicBases.MODID);
    /** Every Bases kind with its item, in the original's order. */
    public static final Map<BraceletKind, DeferredItem<CastingBracelet>> ITEMS = new LinkedHashMap<>();

    private static final String IRON = "minecraft:block/iron_block";
    private static final String GOLD = "minecraft:block/gold_block";
    private static final String THAUMIUM = "thaumaturge:block/metal_thaumium";
    private static final String VOID = "thaumaturge:block/metal_void";

    static {
        add("iron", 10, "thaumaturge:iron", IRON, IRON, Rarity.COMMON, null, false);
        add("gold", 15, "thaumaturge:gold", GOLD, GOLD, Rarity.COMMON, null, false);
        add("greatwood", 17, "thaumaturge:gold", "thaumaturge:block/plank_greatwood", GOLD, Rarity.COMMON, null, false);
        // 1.3 ItemCastingBracelet.java:51,182: the thaumium bracelet has the thauminite cap (registered in TBMaterials.CAPS)
        // B4 (1.8.9 meta 3): decision D1 A the brass cap (0.95, craft cost 4), D2 A the aura draw (1 vis per 20 ticks, the host vis amulet's
        // step), capacity 18 between greatwood 17 and thaumium 20 (1.8.9's 90 sat between greatwood 80 and thaumium 100). Greatwood rod: no recharge.
        // The band is Create's brass block; the kind is always registered, the cap recipe and research load only with Create (D3 A).
        addBrass();
        add("thaumium", 20, "thaumicbases:thauminite", THAUMIUM, GOLD, Rarity.COMMON, new WandRodPrimalOnUpdate(), false);
        add("silverwood", 23, "thaumaturge:thaumium", "thaumaturge:block/plank_silverwood", THAUMIUM, Rarity.UNCOMMON, null, false);
        add("reed", 23, "thaumaturge:thaumium", "thaumicbases:block/sugarcaneblock", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.AER), false);
        add("bone", 25, "thaumaturge:thaumium", "minecraft:block/bone_block_side", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.PERDITIO), false);
        add("obsidian", 25, "thaumaturge:thaumium", "minecraft:block/obsidian", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.TERRA), false);
        add("blaze", 25, "thaumaturge:thaumium", "thaumicbases:block/blazeblock", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.IGNIS), true);
        add("ice", 25, "thaumaturge:thaumium", "minecraft:block/packed_ice", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.AQUA), false);
        add("quartz", 25, "thaumaturge:thaumium", "minecraft:block/quartz_block_bottom", THAUMIUM, Rarity.UNCOMMON,
                new WandRodPrimalOnUpdate(TTAspects.ORDO), false);
        add("void", 27, "thaumaturge:thaumium", VOID, THAUMIUM, Rarity.UNCOMMON, new WandRodPrimalOnUpdate(), false);
        add("primal", 30, "thaumaturge:void", "thaumaturge:block/arcane_stone_1", VOID, Rarity.RARE, new WandRodPrimalOnUpdate(), false);
    }

    private TBBracelets() {
    }

    /** Ticks between the brass bracelet's aura draws (decision D2 A). */
    public static final int BRASS_DRAW_INTERVAL = 20;
    private static final String BRASS = "create:block/brass_block";

    private static void addBrass() {
        BraceletKind kind = BraceletKind.builder(ThaumicBases.id("brass")).capacity(18).cap("thaumicbases:brass").band(BRASS).rim(BRASS)
                .rarity(Rarity.COMMON).auraDraw(BRASS_DRAW_INTERVAL).build();
        ITEMS.put(kind, BraceletApi.register(TBItems.ITEMS, RODS, kind));
    }

    private static void add(String id, int capacity, String cap, String band, String rim, Rarity rarity,
                            com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate recharge, boolean glow) {
        BraceletKind.Builder b = BraceletKind.builder(ThaumicBases.id(id)).capacity(capacity).cap(cap).band(band).rim(rim)
                .rarity(rarity).recharge(recharge);
        if (glow) {
            b.glow();
        }
        BraceletKind kind = b.build();
        ITEMS.put(kind, BraceletApi.register(TBItems.ITEMS, RODS, kind));
    }

    /** The registered items, for the creative tab. */
    public static List<DeferredItem<CastingBracelet>> items() {
        return new ArrayList<>(ITEMS.values());
    }

    /** Touch to run the static registrations before the registries are wired. */
    public static void init() {
    }
}
