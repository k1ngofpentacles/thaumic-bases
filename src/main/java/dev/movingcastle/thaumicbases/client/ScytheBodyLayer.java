package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.item.HerobrinesScytheItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Third person: Herobrine's Scythe as a player carries and swings it, drawn in the body's space in the frame of
 * {@link dev.movingcastle.thaumicbases.item.ScytheReap.Pose#frame} (a hand cannot turn a shaft the way a wrist does, so the scythe is
 * not fixed to the hand; {@link ScytheArmPose} puts the hands on it). The copy in the hand is hidden meanwhile: the item model's
 * {@code thaumicbases:carried} override points at a model with no size in the hand (tools/gen_b7.py). Does nothing for a player
 * without a scythe in hand.
 */
public final class ScytheBodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public ScytheBodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (ScytheArmPose.carried == null) {
            return;
        }
        ScytheArmPose.carried = null;
        if (player.isInvisible()) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof HerobrinesScytheItem)) {
                continue;
            }
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            pose.pushPose();
            this.getParentModel().body.translateAndRotate(pose);
            // the frame's space has y up and x to the player's right; the model's has y down and x to the left
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.mulPose(ScytheArmPose.pose(player, arm).frame(arm == HumanoidArm.RIGHT ? 1.0F : -1.0F));
            // no entity: the plain model, not the hidden one of the carried override
            Minecraft.getInstance().getItemRenderer().renderStatic(null, stack, ItemDisplayContext.NONE, false, pose, buffers,
                    player.level(), light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
