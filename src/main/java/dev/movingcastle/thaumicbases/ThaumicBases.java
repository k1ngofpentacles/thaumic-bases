package dev.movingcastle.thaumicbases;

import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.bracelet.TBBracelets;
import dev.movingcastle.thaumicbases.enchantment.TBEnchantInfusion;
import dev.movingcastle.thaumicbases.network.TBNetwork;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import dev.movingcastle.thaumicbases.registry.TBCreativeTabs;
import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import dev.movingcastle.thaumicbases.registry.TBItems;
import dev.movingcastle.thaumicbases.registry.TBMaterials;
import dev.movingcastle.thaumicbases.registry.TBMenus;
import dev.movingcastle.thaumicbases.registry.TBRods;
import dev.movingcastle.thaumicbases.compat.dynamictrees.TBDynamicTrees;
import dev.movingcastle.thaumicbases.registry.TBFeatures;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thaumic Bases (Modbder, CC BY-SA 4.0) ported to NeoForge 1.21.1 on top of Thaumaturge. B1 is the tobacco: the crop, the Pestle
 * and Mortar, nine powders and the two smoking pipes.
 */
@Mod(ThaumicBases.MODID)
public final class ThaumicBases {
    public static final String MODID = "thaumicbases";
    public static final Logger LOG = LoggerFactory.getLogger("Thaumic Bases");

    public ThaumicBases(IEventBus modBus) {
        TBBracelets.init();   // registers the 13 bracelets and their rods before the registers are wired
        dev.movingcastle.thaumicbases.mobcast.BasesMoveTypes.init(modBus);   // B1: the three Castle Lib move types
        TBBlocks.BLOCKS.register(modBus);
        TBFeatures.FEATURES.register(modBus);
        TBFeatures.DECORATORS.register(modBus);
        if (ModList.get().isLoaded("dynamictrees")) {
            TBDynamicTrees.init(modBus);   // the tree_aura gen feature; every DT type stays behind this check
        }
        TBBlockEntities.TYPES.register(modBus);
        TBItems.ITEMS.register(modBus);
        TBMaterials.ARMOR_MATERIALS.register(modBus);
        TBMaterials.CAPS.register(modBus);
        TBBracelets.RODS.register(modBus);
        TBRods.RODS.register(modBus);
        TBMenus.MENUS.register(modBus);
        TBDataComponents.COMPONENTS.register(modBus);
        dev.movingcastle.thaumicbases.registry.TBAttachments.ATTACHMENTS.register(modBus);
        TBSounds.SOUNDS.register(modBus);
        TBEnchantInfusion.SERIALIZERS.register(modBus);
        dev.movingcastle.thaumicbases.revolver.RevolverUpgradeRecipe.SERIALIZERS.register(modBus);
        dev.movingcastle.thaumicbases.registry.TBEntities.TYPES.register(modBus);
        dev.movingcastle.thaumicbases.registry.TBSpellBehaviors.BEHAVIORS.register(modBus);
        // Nether tree infernum aspects (gen_b6.py): on top when Thaumic Additions or Forbidden Magic defines the aspect (Castle Lib shared helper, lq-119).
        modBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> dev.movingcastle.castlelib.shared.aspect.AddonAspectPacks.addIfAny(e, MODID,
                java.util.List.of("thaumadditions", "forbiddenmagic"), "resourcepacks/addon_infernum", "Thaumic Bases: infernum aspects"));
        modBus.addListener(BraceletApi::defaultComponents);
        modBus.addListener(TBItems::defaultComponents);
        modBus.addListener(TBNetwork::register);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) ->
                e.enqueueWork(() -> BraceletApi.addStance(dev.movingcastle.thaumicbases.ukulele.UkuleleStance.STANCE)));
        TBCreativeTabs.TABS.register(modBus);
    }

    /** An id in the common ({@code c:}) namespace, for the convention tags. */
    public static ResourceLocation cid(String path) {
        return ResourceLocation.fromNamespaceAndPath("c", path);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
