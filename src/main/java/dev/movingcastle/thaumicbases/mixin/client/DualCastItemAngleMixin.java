package dev.movingcastle.thaumicbases.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.client.DualCastArmPose;
import dev.movingcastle.thaumicbases.client.OffhandWandLook;
import dev.movingcastle.thaumicbases.client.WandTip;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * U-3 dual casting look: the angle of the caster held in third person while a bracelet is joined to it.
 * <p>
 * The game draws a held item at a fixed right angle to the arm (this layer), the host draws its caster through its own item
 * renderer, and NeoForge has no event for an item held in third person: an arm pose alone can point the arm at the target with
 * the caster standing straight up, or level the caster with the arm hanging at the hip. So one call is injected just before the
 * item is drawn, where the pose stack is the hand's frame inside the layer's own push; {@link DualCastArmPose#tiltHeldItem}
 * returns at once unless that player is in a dual-cast stance, allocates nothing and only turns the stack's top entry.
 * <p>
 * The same call site is where {@link OffhandWandLook#heldItem} points the off-hand wand of a cast-key cast along the look and draws
 * its ring (0.16.0; one comparison for anything else), and where {@link WandTip#capture} notes where the tip of a host wand is drawn (any holder, any pose), for
 * the starts of the host's effects: one {@code instanceof} for any other item.
 * <p>
 * Vanilla class only, one inject, no redirect or overwrite, and it fails soft ({@code require = 0}): other mods change this
 * method too. When it does not apply, {@link DualCastArmPose} falls back to a stance that needs no say over the item's angle.
 * Client only (listed under {@code client} in {@code thaumicbases.mixins.json}).
 */
@Mixin(ItemInHandLayer.class)
public abstract class DualCastItemAngleMixin {
    @Inject(method = "renderArmWithItem", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Z"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void thaumicbases$dualCastAngle(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
            PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        DualCastArmPose.tiltHeldItem(entity, arm, pose);
        OffhandWandLook.heldItem(entity, stack, arm, pose, buffers);
        WandTip.capture(entity, stack, arm, pose);
    }
}
