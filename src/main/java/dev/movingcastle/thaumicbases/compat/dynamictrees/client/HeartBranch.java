package dev.movingcastle.thaumicbases.compat.dynamictrees.client;

import com.dtteam.dynamictrees.model.geometry.BranchBlockModelGeometry;
import com.dtteam.dynamictrees.model.loader.ThickBranchBlockModelLoader;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * E10: the peaceful tree's heart on one block of a grown Dynamic Trees tree, with no new block and no mixin. The model {@code thaumicbases:heart_branch}
 * wraps two of Dynamic Trees' own thick-branch models (plain bark, heart bark). {@code getModelData} (which NeoForge calls for every block's model, and
 * which Dynamic Trees' branch model already uses for its connections) marks the block when the block under it is the same branch and the one under that is
 * rooty soil: the trunk block two above the soil, a player's eye height; its quads then come from the heart model.
 */
public final class HeartBranch {
    public static final ModelProperty<Boolean> HEART = new ModelProperty<>();

    private HeartBranch() {
    }

    public static final class Loader implements IGeometryLoader<Geometry> {
        private final ThickBranchBlockModelLoader dt = new ThickBranchBlockModelLoader();

        @Override
        public Geometry read(JsonObject model, JsonDeserializationContext context) throws JsonParseException {
            BranchBlockModelGeometry plain = dt.read(model, context);
            JsonObject heartJson = model.deepCopy();
            JsonObject textures = heartJson.getAsJsonObject("textures");
            textures.add("bark", textures.get("bark_heart"));
            return new Geometry(plain, dt.read(heartJson, context));
        }
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        private final BranchBlockModelGeometry plain;
        private final BranchBlockModelGeometry heart;

        Geometry(BranchBlockModelGeometry plain, BranchBlockModelGeometry heart) {
            this.plain = plain;
            this.heart = heart;
        }

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState state,
                ItemOverrides overrides) {
            return new Baked(plain.bake(context, baker, sprites, state, overrides), heart.bake(context, baker, sprites, state, overrides));
        }
    }

    static final class Baked implements IDynamicBakedModel {
        private final BakedModel plain;
        private final BakedModel heart;

        Baked(BakedModel plain, BakedModel heart) {
            this.plain = plain;
            this.heart = heart;
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand, @NotNull ModelData data,
                @Nullable RenderType renderType) {
            BakedModel use = Boolean.TRUE.equals(data.get(HEART)) ? heart : plain;
            return use.getQuads(state, side, rand, data, renderType);
        }

        @Override
        public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ModelData data) {
            ModelData base = plain.getModelData(level, pos, state, data);   // Dynamic Trees' connection data
            boolean face = level.getBlockState(pos.below()).is(state.getBlock()) && TreeHelper.isRooty(level.getBlockState(pos.below(2)));
            return base.derive().with(HEART, face).build();
        }

        @Override
        public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
            return plain.getRenderTypes(state, rand, data);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return plain.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return plain.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return plain.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return plain.isCustomRenderer();
        }

        @Override
        public @NotNull TextureAtlasSprite getParticleIcon() {
            return plain.getParticleIcon();
        }

        @Override
        public @NotNull ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
