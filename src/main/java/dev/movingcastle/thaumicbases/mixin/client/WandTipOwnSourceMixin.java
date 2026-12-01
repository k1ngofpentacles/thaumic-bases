package dev.movingcastle.thaumicbases.mixin.client;

import dev.movingcastle.thaumicbases.client.WandTip;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wand tip (2 of 4): the own player's wand seen from outside (third person).
 * <p>
 * The host's beams, bolts and cast particles of the own player ask its wand source for the tip
 * ({@code WandTipTracker.WandSource.tip()}), which answers only in the own view and null otherwise; they then fall back to
 * points beside the hip or below the eyes. When it answers null and the own player's wand was drawn in third person this frame,
 * this answers with that drawn tip ({@link WandTip#own}). An answer the host gave is never touched.
 * <p>
 * Soft: string target and {@link Pseudo}, {@code require = 0}, nothing redirected or overwritten, no host code copied; the
 * host's record is read through its public accessors only, inside {@link WandTip}, which gives up for good on a linkage error.
 * Signature checked against Thaumaturge 1.1.1: {@code public Vec3 tip()} in the record
 * {@code com.leclowndu93150.thaumaturge.client.casters.WandTipTracker.WandSource} (accessors {@code player()}, {@code hand()}):
 * re-check on a host update. Client only.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.casters.WandTipTracker$WandSource", remap = false)
public abstract class WandTipOwnSourceMixin {
    @Inject(method = "tip()Lnet/minecraft/world/phys/Vec3;", require = 0, remap = false, cancellable = true, at = @At("RETURN"))
    private void thaumicbases$wandTipOwnSource(CallbackInfoReturnable<Vec3> cir) {
        if (cir.getReturnValue() == null) {
            Vec3 tip = WandTip.own(this);
            if (tip != null) {
                cir.setReturnValue(tip);
            }
        }
    }
}
