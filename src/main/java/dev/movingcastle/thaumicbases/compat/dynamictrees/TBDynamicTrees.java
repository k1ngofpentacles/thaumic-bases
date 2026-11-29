package dev.movingcastle.thaumicbases.compat.dynamictrees;

import com.dtteam.dynamictrees.event.RegistryEvent;
import com.dtteam.dynamictrees.systems.genfeature.GenFeature;
import com.dtteam.dynamictrees.tree.species.Species;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import dev.movingcastle.thaumicbases.tree.TBTree;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;

/**
 * Everything of ours that touches Dynamic Trees types. Loaded only when Dynamic Trees is ({@link #init} is called behind a mod-list check;
 * {@code OptionalTreeFeature} calls {@link #place} the same way). The species, families and leaves properties themselves are data
 * ({@code trees/thaumicbases/}); this class registers the {@code thaumicbases:tree_aura} gen feature they list and places a species for a sapling.
 */
public final class TBDynamicTrees {
    public static final String MOD_ID = "dynamictrees";
    public static final ResourceLocation TREE_AURA = ThaumicBases.id("tree_aura");
    /** Dynamic Trees names the blocks it generates after the path alone, in its own namespace: {@code dynamictrees:tb_golden_oak_branch}. */
    public static final String NAMESPACE = "dynamictrees";

    private TBDynamicTrees() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(EventPriority.NORMAL, false, RegistryEvent.class, TBDynamicTrees::onRegistry);
    }

    @SuppressWarnings("unchecked")
    private static void onRegistry(RegistryEvent<?> event) {
        if (event.isEntryOfType(GenFeature.class)) {
            ((RegistryEvent<GenFeature>) event).getRegistry().registerAll(new TreeAuraGenFeature(TREE_AURA));
        }
    }

    /** The species of a tree: {@code thaumicbases:tb_<tree>} (the namespaced id Dynamic Trees gives the file {@code trees/thaumicbases/species/tb_<tree>.json}). */
    public static ResourceLocation speciesId(TBTree tree) {
        return ThaumicBases.id(tree.dtName());
    }

    /**
     * A sapling's tree: the species' first stage (a twig on rooty soil with a leaf above it), which Dynamic Trees then grows as it grows its
     * own trees. Falls back to the vanilla tree when the log is not one of ours or the species is not loaded.
     */
    public static boolean place(FeaturePlaceContext<TreeConfiguration> context) {
        Block log = context.config().trunkProvider.getState(context.random(), context.origin()).getBlock();
        for (TBTree tree : TBTree.values()) {
            if (log == TBBlocks.LOGS.get(tree).get()) {
                Species species = Species.REGISTRY.get(speciesId(tree));
                if (species == null || !species.isValid()) {
                    break;
                }
                Level level = context.level().getLevel();
                return species.transitionToTree(level, context.origin());
            }
        }
        return Feature.TREE.place(context);
    }
}
