package dev.movingcastle.thaumicbases.tree;

import dev.movingcastle.thaumicbases.compat.dynamictrees.TBDynamicTrees;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.neoforged.fml.ModList;

/**
 * A tree configuration that grows the Dynamic Trees species when that mod is loaded and the vanilla tree otherwise (the pattern of the host's
 * {@code OptionalDynamicTreeFeature}; the code is ours). The species is found from the trunk block of the configuration.
 */
public final class OptionalTreeFeature extends Feature<TreeConfiguration> {
    public OptionalTreeFeature() {
        super(TreeConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<TreeConfiguration> context) {
        return ModList.get().isLoaded("dynamictrees") ? TBDynamicTrees.place(context) : Feature.TREE.place(context);
    }
}
