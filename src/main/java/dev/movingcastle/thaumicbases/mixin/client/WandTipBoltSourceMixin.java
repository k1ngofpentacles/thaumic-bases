package dev.movingcastle.thaumicbases.mixin.client;

import com.leclowndu93150.thaumaturge.network.effect.ClientboundStreamEffectPayload;
import com.llamalad7.mixinextras.sugar.Local;
import dev.movingcastle.thaumicbases.client.WandTip;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Wand tip (3 of 4): where another player's bolt starts.
 * <p>
 * A bolt arrives with a start the server computed below the caster's eyes, and with the caster's id and hand when it leaves a
 * wand. The own player's bolt is moved by the host itself through its wand source (see {@code WandTipOwnSourceMixin}); another
 * player's keeps the server's point. This changes the one argument "start" where the host builds the bolt: the drawn tip of
 * that caster's wand ({@link WandTip#ofCaster}), or the server's point untouched (no wand named, caster not drawn lately).
 * <p>
 * Soft: string target and {@link Pseudo}, {@code require = 0}, one argument modified, nothing redirected or overwritten, no host
 * code copied. Checked against Thaumaturge 1.1.1: {@code private static void dispatch(ClientboundStreamEffectPayload)} in
 * {@code com.leclowndu93150.thaumaturge.client.network.StreamEffectClientHandler} builds
 * {@code new BoltInstance(Vec3 source, Vec3 target, int color, float width, WandTipTracker.WandSource)}; the payload's
 * {@code entityId()} and {@code wandHand()} (null when the effect names no wand): re-check on a host update. Client only.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.network.StreamEffectClientHandler", remap = false)
public abstract class WandTipBoltSourceMixin {
    @ModifyArg(method = "dispatch", require = 0, remap = false, index = 0, at = @At(value = "INVOKE",
            target = "Lcom/leclowndu93150/thaumaturge/client/effect/instance/BoltInstance;<init>(Lnet/minecraft/world/phys/Vec3;"
                    + "Lnet/minecraft/world/phys/Vec3;IF"
                    + "Lcom/leclowndu93150/thaumaturge/client/casters/WandTipTracker$WandSource;)V"))
    private static Vec3 thaumicbases$wandTipBoltSource(Vec3 source, @Local(argsOnly = true) ClientboundStreamEffectPayload payload) {
        return WandTip.ofCaster(payload.entityId(), payload.wandHand(), source);
    }
}
