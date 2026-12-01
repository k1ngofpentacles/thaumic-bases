package dev.movingcastle.thaumicbases.mixin.client;

import dev.movingcastle.thaumicbases.client.WandTip;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wand tip (4 of 4): where the stream of a node being drained ends when the drainer is seen from outside.
 * <p>
 * The host ends that stream at its tracked tip in the own view and otherwise at a computed point before the drainer's eyes.
 * This asks {@link WandTip#source} once the host has its point: the drawn tip of the wand in use, or the host's point untouched.
 * <p>
 * Soft: string target and {@link Pseudo}, {@code require = 0}, nothing redirected or overwritten, no host code copied.
 * Signature checked against Thaumaturge 1.1.1: {@code private static Vec3 drainHand(Player drainer, LocalPlayer viewer, float
 * partialTicks)} in {@code com.leclowndu93150.thaumaturge.client.render.blockentity.NodeRenderer}: re-check on a host update.
 * Client only.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.render.blockentity.NodeRenderer", remap = false)
public abstract class WandTipDrainMixin {
    @Inject(method = "drainHand(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/player/LocalPlayer;F)"
            + "Lnet/minecraft/world/phys/Vec3;", require = 0, remap = false, cancellable = true, at = @At("RETURN"))
    private static void thaumicbases$wandTipDrain(Player drainer, LocalPlayer viewer, float partialTicks,
            CallbackInfoReturnable<Vec3> cir) {
        Vec3 host = cir.getReturnValue();
        Vec3 point = WandTip.source(drainer, host);
        if (point != host) {
            cir.setReturnValue(point);
        }
    }
}
