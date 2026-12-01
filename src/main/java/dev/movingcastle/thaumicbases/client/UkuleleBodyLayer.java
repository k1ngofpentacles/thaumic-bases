package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Third person: the ukulele across the chest of a player who is playing it, fixed to the body (so the strumming arm can move over it)
 * in {@link UkuleleArmPose#frame}. The copy in the hand is hidden meanwhile: the item model's {@code thaumicbases:playing} override
 * points at a model with no size in the hand (tools/gen_b4.py). Nothing is drawn unless the player is playing.
 */
public final class UkuleleBodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public UkuleleBodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        HumanoidArm arm = UkuleleStrum.strumArm(player);
        if (arm == null || player.isInvisible()) {
            return;
        }
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        float aim = UkuleleAimLook.aim(player, partialTick);
        pose.mulPose(UkuleleArmPose.frame(arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, aim, this.getParentModel().head.xRot));
        // the item renderer centres the model on (0.5, 0.5, 0.5); the frame is in the model's own coordinates
        pose.translate(0.5F, 0.5F, 0.5F);
        // no entity: the plain model, not the hidden one of the playing override
        Minecraft.getInstance().getItemRenderer().renderStatic(null, player.getUseItem(), ItemDisplayContext.NONE, false, pose, buffers,
                player.level(), light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
