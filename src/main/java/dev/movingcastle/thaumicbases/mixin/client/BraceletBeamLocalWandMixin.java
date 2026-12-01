package dev.movingcastle.thaumicbases.mixin.client;

import dev.movingcastle.thaumicbases.client.WandTip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The own player's bracelet beam beside an idle wand (the user, 2026-12-01: "Client mixin, next build").
 * <p>
 * For the own player the host gives a beam or bolt that is tagged with a hand the wand held in that hand, and a channelled beam
 * with such a wand ends itself on every tick its holder does not use that hand. A worn bracelet's cast-key channel is tagged with
 * the main hand and holds no use, so with a wand idle in the main hand the own client ended it every tick (a flicker, seen by the
 * own player only). Where the host has picked that wand, this answers "no wand" instead while the own player's bracelet arm is up
 * and the picked hand is not in use ({@link WandTip#notTheWands}): the beam is then built exactly as with an empty hand, from the
 * host's own point, and ends as that one does (the host's beam stop, or its age once the pulses stop).
 * <p>
 * Soft: string target and {@link Pseudo}, {@code require = 0}, one injection, nothing redirected or overwritten, no host code
 * copied. Called once per stream effect packet of the own player that names a held wand, never per tick or per frame; with no
 * bracelet cast running it returns after one null check and one empty-map check. Checked against Thaumaturge 1.1.1:
 * {@code private static WandTipTracker.WandSource localWand(LocalPlayer, ClientboundStreamEffectPayload)} in
 * {@code com.leclowndu93150.thaumaturge.client.network.StreamEffectClientHandler} (null: no local wand, the effect is anchored
 * to the entity): re-check on a host update. Client only.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.network.StreamEffectClientHandler", remap = false)
public abstract class BraceletBeamLocalWandMixin {
    @Inject(method = "localWand(Lnet/minecraft/client/player/LocalPlayer;"
            + "Lcom/leclowndu93150/thaumaturge/network/effect/ClientboundStreamEffectPayload;)"
            + "Lcom/leclowndu93150/thaumaturge/client/casters/WandTipTracker$WandSource;",
            require = 0, remap = false, cancellable = true, at = @At("RETURN"))
    private static void thaumicbases$braceletBeamLocalWand(CallbackInfoReturnable<Object> cir) {
        Object wand = cir.getReturnValue();
        if (wand != null && WandTip.notTheWands(wand)) {
            cir.setReturnValue(null);
        }
    }
}
