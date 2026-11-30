package dev.movingcastle.thaumicbases.mixin.client;

import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.movingcastle.thaumicbases.client.ResearchBackdrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder.Reference;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bug fix: the Thaumonomicon tab background of Thaumic Bases showed seams. The host draws a tab background with
 * {@code blitLegacyBackground}, which wraps the texture (GL REPEAT) while panning; our {@code thaumicbases:textures/researchback.png}
 * is the original non-tileable art. TC4 ({@code GuiResearchBrowser.genResearchBackground}) drew one window of a single copy, its offset
 * being the clamped map position mapped onto the remaining texture. This mixin does the same for {@code thaumicbases:} backgrounds only:
 * {@code renderBackgroundLayers} stores the host's clamp bounds, {@code blitLegacyBackground} then draws one clamped window.
 * All values are in the host's "256 units" (texels = units * size / 256). The overlay ({@code thaumaturge:}) is never touched.
 *
 * <p>Re-check on every Thaumaturge update: {@code blitLegacyBackground}, {@code renderBackgroundLayers}, {@code guiBounds*},
 * {@code screenZoom}, {@code activeCategory}. Per-frame cost for other tabs: one string compare.
 */
@Mixin(value = ThaumonomiconBrowserScreen.class, remap = false)
public abstract class BasesResearchBackgroundMixin {
    @Shadow
    @Nullable
    private Reference<IResearchCategory> activeCategory;
    @Shadow
    private float screenZoom;
    @Shadow
    private int guiBoundsLeft;
    @Shadow
    private int guiBoundsTop;
    @Shadow
    private int guiBoundsRight;
    @Shadow
    private int guiBoundsBottom;

    /** Virtual texture size for the blit: the window rounding error stays under a texel. */
    private static final int S = 4096;

    private static boolean thaumicbases$ours;
    private static int thaumicbases$locX;
    private static int thaumicbases$locY;
    private static int thaumicbases$loX;
    private static int thaumicbases$hiX;
    private static int thaumicbases$loY;
    private static int thaumicbases$hiY;

    @Inject(method = "renderBackgroundLayers", at = @At("HEAD"), remap = false, require = 0)
    private void thaumicbases$captureBounds(GuiGraphics graphics, int locX, int locY, CallbackInfo ci) {
        thaumicbases$ours = false;
        if (this.activeCategory == null) {
            return;
        }
        ResourceLocation bg = this.activeCategory.value().background();
        if (bg == null || !"thaumicbases".equals(bg.getNamespace())) {
            return;
        }
        thaumicbases$ours = true;
        thaumicbases$locX = locX;
        thaumicbases$locY = locY;
        thaumicbases$loX = ResearchBackdrop.lo(this.guiBoundsLeft, this.screenZoom);
        thaumicbases$hiX = ResearchBackdrop.hi(this.guiBoundsRight, this.screenZoom);
        thaumicbases$loY = ResearchBackdrop.lo(this.guiBoundsTop, this.screenZoom);
        thaumicbases$hiY = ResearchBackdrop.hi(this.guiBoundsBottom, this.screenZoom);
    }

    @Inject(method = "blitLegacyBackground", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void thaumicbases$singleCopy(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h,
                                                float offsetU, float offsetV, int size, CallbackInfo ci) {
        if (!"thaumicbases".equals(texture.getNamespace()) || !thaumicbases$ours) {
            return;
        }
        float fw = ResearchBackdrop.span(w, w, h);
        float fh = ResearchBackdrop.span(h, w, h);
        float tx = ResearchBackdrop.pan(thaumicbases$locX, thaumicbases$loX, thaumicbases$hiX);
        float ty = ResearchBackdrop.pan(thaumicbases$locY, thaumicbases$loY, thaumicbases$hiY);
        int uW = Math.round(fw * S);
        int vH = Math.round(fh * S);
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, w, h, tx * (S - uW), ty * (S - vH), uW, vH, S, S);
        ci.cancel();
    }
}
