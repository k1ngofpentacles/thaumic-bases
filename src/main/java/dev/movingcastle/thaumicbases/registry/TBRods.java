package dev.movingcastle.thaumicbases.registry;

import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.WandRodPrimalOnUpdate;
import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The thaumium and void wand rods (D9; {@code TBItems.java:198-213} of 1.3.1710.4: capacity 80 and 160, craft cost 6 and 16, both recharging every
 * primal as {@code WandRodPrimalOnUpdate}) and the two staffs the user added (F6, 2.5 times the capacity and the host's staff costs: 200 vis cost 15,
 * 400 vis cost 40). A rod is gated on its own research; a staff on the host's {@code staves}. The staffs use the rod's texture sheet, as the host's do.
 */
public final class TBRods {
    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, ThaumicBases.MODID);

    public static final int THAUMIUM_CAPACITY = 80;
    public static final int THAUMIUM_COST = 6;
    public static final int VOID_CAPACITY = 160;
    public static final int VOID_COST = 16;
    public static final int THAUMIUM_STAFF_CAPACITY = 200;
    public static final int THAUMIUM_STAFF_COST = 15;
    public static final int VOID_STAFF_CAPACITY = 400;
    public static final int VOID_STAFF_COST = 40;

    private static final ResourceLocation STAVES = ResourceLocation.fromNamespaceAndPath("thaumaturge", "staves");

    private static ResourceLocation sheet(String name) {
        return ThaumicBases.id("textures/models/wand_rod_" + name + ".png");
    }

    public static final DeferredHolder<WandRod, WandRod> THAUMIUM = RODS.register("thaumium", () -> new WandRod(THAUMIUM_CAPACITY, THAUMIUM_COST,
            sheet("thaumium"), new WandRodPrimalOnUpdate(), false, false, false, ThaumicBases.id("rod_thaumium")));
    public static final DeferredHolder<WandRod, WandRod> VOID = RODS.register("void", () -> new WandRod(VOID_CAPACITY, VOID_COST,
            sheet("void"), new WandRodPrimalOnUpdate(), false, false, false, ThaumicBases.id("rod_void")));
    public static final DeferredHolder<WandRod, WandRod> THAUMIUM_STAFF = RODS.register("thaumium_staff", () -> new WandRod(THAUMIUM_STAFF_CAPACITY,
            THAUMIUM_STAFF_COST, sheet("thaumium"), new WandRodPrimalOnUpdate(), false, true, false, STAVES));
    public static final DeferredHolder<WandRod, WandRod> VOID_STAFF = RODS.register("void_staff", () -> new WandRod(VOID_STAFF_CAPACITY,
            VOID_STAFF_COST, sheet("void"), new WandRodPrimalOnUpdate(), false, true, false, STAVES));

    private TBRods() {
    }
}
