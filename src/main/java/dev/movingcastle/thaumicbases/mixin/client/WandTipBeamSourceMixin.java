package dev.movingcastle.thaumicbases.mixin.client;

import dev.movingcastle.thaumicbases.client.WandTip;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wand tip (1 of 4): where a beam and its swirl start when the caster is seen from outside.
 * <p>
 * Thaumaturge starts a beam seen from outside at a computed point beside the caster's hip
 * ({@code BeamAnchor.castPoint(LivingEntity, float)}, client), whatever the arms do, and has no event or setter for it. The user
 * wants every effect that leaves a wand to leave its tip (2026-12-01). This asks {@link WandTip#source} once the host has
 * computed its own point: the tip of that entity's wand as drawn this frame, or the host's point untouched (no wand drawn
 * lately, or the own view).
 * <p>
 * Soft in every way: the target is named by string and marked {@link Pseudo} (a host without the class is tolerated), the inject
 * has {@code require = 0} (a host without the method, or with another signature, is tolerated), nothing is redirected or
 * overwritten, and no host code is copied. Without it the beam starts beside the hip as the host draws it.
 * Signature checked against Thaumaturge 1.1.1: {@code public static Vec3 castPoint(LivingEntity caster, float partialTick)} in
 * {@code com.leclowndu93150.thaumaturge.client.effect.instance.BeamAnchor}: re-check on a host update.
 * Client only (listed under {@code client} in {@code thaumicbases.mixins.json}).
 * <p>
 * Castle Lib 0.7.9.5+ injects into the same method ({@code BeamAnchorCastTipMixin}, its shared {@code CastTip}) for the casts it
 * poses. lq-199: where {@code CastTip} has an answer this inject steps aside, so the result does not depend on which of the two
 * runs first; Bases only fills the starts Castle Lib leaves alone (the cast key's cast through the off-hand wand, wand casts with
 * no Castle Lib cast pose).
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.effect.instance.BeamAnchor", remap = false)
public abstract class WandTipBeamSourceMixin {
    @Inject(method = "castPoint(Lnet/minecraft/world/entity/LivingEntity;F)Lnet/minecraft/world/phys/Vec3;", require = 0,
            remap = false, cancellable = true, at = @At("RETURN"))
    private static void thaumicbases$wandTipBeamSource(LivingEntity caster, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (WandTip.castleLibAnswers(caster, partialTick)) {
            return; // lq-199: Castle Lib's CastTip owns this start; its own inject on castPoint sets it, whichever runs first
        }
        Vec3 host = cir.getReturnValue();
        Vec3 point = WandTip.source(caster, host);
        if (point != host) {
            cir.setReturnValue(point);
        }
    }
}
