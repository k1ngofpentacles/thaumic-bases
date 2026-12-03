package dev.movingcastle.thaumicbases.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.movingcastle.thaumicbases.client.BraceletCastState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The own player's channel beam through the off-hand wand (0.16.0).
 * <p>
 * For the own player the host ties a channelled beam to the wand in the hand the effect names, and ends it on any tick its holder
 * does not use that hand. The cast key's channel through the off-hand wand holds no item use (the server runs the pulses itself),
 * so the own client ended the beam on its first tick: one spark at the tip and no beam (the look tooling lane's real-cast shots,
 * 2026-12-01). While the own player holds such a channel ({@link BraceletCastState#offhandHolding}, from the server's HOLD to its
 * RELEASE), this check reads "using the off hand". The beam still ends on the host's own beam stop, which the server sends at
 * every end of the hold, and on the RELEASE, after which this check reads the real use again.
 * <p>
 * Soft: string target and {@link Pseudo}, {@code require = 0}, two calls wrapped in one method, nothing overwritten, no host code
 * copied. Only when the real answer is "not using"; otherwise the real answer passes through. Checked against Thaumaturge 1.1.1:
 * {@code public void tick()} in {@code com.leclowndu93150.thaumaturge.client.effect.instance.BeamInstance} calls
 * {@code LocalPlayer.isUsingItem()} and {@code LocalPlayer.getUsedItemHand()} on its wand source's player: re-check on a host
 * update. Client only.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.effect.instance.BeamInstance", remap = false)
public abstract class OffhandChannelBeamMixin {
    @WrapOperation(method = "tick", require = 0, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean thaumicbases$offhandChannelUsing(LocalPlayer player, Operation<Boolean> original) {
        boolean using = original.call(player);
        return using || BraceletCastState.offhandHolding(player);
    }

    @WrapOperation(method = "tick", require = 0, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUsedItemHand()Lnet/minecraft/world/InteractionHand;"))
    private InteractionHand thaumicbases$offhandChannelHand(LocalPlayer player, Operation<InteractionHand> original) {
        if (!player.isUsingItem() && BraceletCastState.offhandHolding(player)) {
            return InteractionHand.OFF_HAND;
        }
        return original.call(player);
    }
}
