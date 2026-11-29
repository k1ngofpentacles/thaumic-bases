package dev.movingcastle.thaumicbases.tree;

import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** The four saplings' {@link TreeGrower}s, each pointing at the configured feature {@code thaumicbases:<tree>_tree} (data; an {@code OptionalTreeFeature}). */
public final class TBTreeGrowers {
    private static final Map<TBTree, TreeGrower> GROWERS = new EnumMap<>(TBTree.class);

    static {
        for (TBTree t : TBTree.values()) {
            GROWERS.put(t, new TreeGrower(ThaumicBases.MODID + ":" + t.id, Optional.empty(), Optional.of(featureKey(t)), Optional.empty()));
        }
    }

    private TBTreeGrowers() {
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> featureKey(TBTree tree) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ThaumicBases.id(tree.id + "_tree"));
    }

    public static TreeGrower of(TBTree tree) {
        return GROWERS.get(tree);
    }
}
