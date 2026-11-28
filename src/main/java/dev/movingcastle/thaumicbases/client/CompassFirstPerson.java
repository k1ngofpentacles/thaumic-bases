package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.ThauminiteCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * First person: the Thauminite Compass in the main hand is held like vanilla's one-handed filled map (the arm comes in
 * from the lower right, the ring lies face-up in the palm), as 1.8.9's {@code SpawnerCompassRenderer} drew an arm under it.
 * The arm is vanilla's {@code ItemInHandRenderer.renderPlayerArm} (private, so repeated here, as {@link BraceletFirstPerson}
 * does); the placement is {@code renderOneHandedMap}. The ring itself is drawn through its model's first-person display
 * transform. A compass in the off hand keeps the plain display transform. Nothing runs unless a compass is held.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class CompassFirstPerson {
    private CompassFirstPerson() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getItemStack().getItem() instanceof ThauminiteCompassItem)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        event.setCanceled(true);
        PoseStack pose = event.getPoseStack();
        HumanoidArm arm = player.getMainArm();
        boolean right = arm == HumanoidArm.RIGHT;
        float f = right ? 1.0F : -1.0F;
        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        pose.pushPose();
        pose.translate(f * 0.125F, -0.125F, 0.0F);
        if (!player.isInvisible()) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(f * 10.0F));
            drawArm(pose, event, player, renderer, right, f, equip, swing);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(f * 0.51F, -0.08F + equip * -1.2F, -0.75F);
        float root = Mth.sqrt(swing);
        float s = Mth.sin(root * Mth.PI);
        pose.translate(f * -0.5F * s, 0.4F * Mth.sin(root * Mth.TWO_PI) - 0.3F * s, -0.3F * Mth.sin(swing * Mth.PI));
        pose.mulPose(Axis.XP.rotationDegrees(s * -45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(f * s * -30.0F));
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, event.getItemStack(),
                right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right,
                pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        pose.popPose();
    }

    /** {@code ItemInHandRenderer.renderPlayerArm}. */
    private static void drawArm(PoseStack pose, RenderHandEvent event, LocalPlayer player, PlayerRenderer renderer,
                                boolean right, float f, float equip, float swing) {
        pose.pushPose();
        float root = Mth.sqrt(swing);
        float sx = -0.3F * Mth.sin(root * Mth.PI);
        float sy = 0.4F * Mth.sin(root * Mth.TWO_PI);
        float sz = -0.4F * Mth.sin(swing * Mth.PI);
        pose.translate(f * (sx + 0.64000005F), sy - 0.6F + equip * -0.6F, sz - 0.71999997F);
        pose.mulPose(Axis.YP.rotationDegrees(f * 45.0F));
        float s1 = Mth.sin(swing * swing * Mth.PI);
        float s2 = Mth.sin(root * Mth.PI);
        pose.mulPose(Axis.YP.rotationDegrees(f * s2 * 70.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(f * s1 * -20.0F));
        pose.translate(f * -1.0F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(f * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(f * -135.0F));
        pose.translate(f * 5.6F, 0.0F, 0.0F);
        if (right) {
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        } else {
            renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        }
        pose.popPose();
    }
}
