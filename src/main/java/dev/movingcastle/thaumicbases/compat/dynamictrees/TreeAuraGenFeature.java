package dev.movingcastle.thaumicbases.compat.dynamictrees;

import com.dtteam.dynamictrees.api.configuration.ConfigurationProperty;
import com.dtteam.dynamictrees.api.network.MapSignal;
import com.dtteam.dynamictrees.systems.genfeature.GenFeature;
import com.dtteam.dynamictrees.systems.genfeature.GenFeatureConfiguration;
import com.dtteam.dynamictrees.systems.genfeature.context.PostGrowContext;
import com.dtteam.dynamictrees.systems.nodemapper.FindEndsNode;
import com.dtteam.dynamictrees.tree.TreeHelper;
import dev.movingcastle.thaumicbases.tree.TreeAura;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;

/**
 * {@code thaumicbases:tree_aura}: the peaceful, nether and ender trees' behaviour as a Dynamic Trees gen feature (property {@code kind}). Runs in
 * {@code postGrow}, which Dynamic Trees calls once per tree update (the rooty soil's random tick), so a tree costs one node walk per update and
 * nothing while idle; the pattern is Dynamic Trees' own {@code PodzolGenFeature}. One roll per update: one random branch end, then
 * {@link TreeAura#roll} scans down from it (design {@code tb-b6-design.md} section 3).
 */
public final class TreeAuraGenFeature extends GenFeature {
    public static final ConfigurationProperty<String> KIND = ConfigurationProperty.string("kind");

    public TreeAuraGenFeature(ResourceLocation registryName) {
        super(registryName);
    }

    @Override
    protected void registerProperties() {
        this.register(new ConfigurationProperty[] {KIND});
    }

    @Override
    protected GenFeatureConfiguration createDefaultConfiguration() {
        return super.createDefaultConfiguration().with(KIND, TreeAura.Kind.PEACEFUL.id);
    }

    @Override
    protected boolean postGrow(GenFeatureConfiguration configuration, PostGrowContext context) {
        LevelAccessor level = context.level();
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        FindEndsNode endFinder = new FindEndsNode();
        TreeHelper.startAnalysisFromRoot(level, context.pos(), new MapSignal(endFinder));
        List<BlockPos> ends = endFinder.getEnds();
        if (ends.isEmpty()) {
            return false;
        }
        TreeAura.Kind kind = TreeAura.Kind.byId(configuration.get(KIND));
        BlockPos end = ends.get(context.random().nextInt(ends.size()));
        return TreeAura.roll(server, end, kind, context.random(), 1.0);
    }
}
