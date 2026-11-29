package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.tree.OptionalTreeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Worldgen features (B6): the sapling trees' optional Dynamic Trees feature. */
public final class TBFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ThaumicBases.MODID);

    public static final DeferredHolder<Feature<?>, OptionalTreeFeature> OPTIONAL_TREE = FEATURES.register("optional_tree", OptionalTreeFeature::new);

    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<?>> DECORATORS =
            DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, ThaumicBases.MODID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<?>,
            net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<dev.movingcastle.thaumicbases.tree.HeartLogDecorator>> HEART_LOG =
            DECORATORS.register("heart_log", () -> new net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<>(
                    dev.movingcastle.thaumicbases.tree.HeartLogDecorator.CODEC));

    private TBFeatures() {
    }
}
