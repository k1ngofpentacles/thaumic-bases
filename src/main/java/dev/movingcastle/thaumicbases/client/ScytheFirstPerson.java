package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.item.ScytheReap;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * First person with Herobrine's Scythe: the resting view is the item model's own display transform at the game's place for a held
 * item; the reaping stroke ({@link ScytheReap#first}) moves it from there and back, in place of the game's swing. Called from the
 * item's client extension ({@code applyForgeHandTransform}), so only while the scythe is drawn in the hand.
 */
public final class ScytheFirstPerson {
    private ScytheFirstPerson() {
    }

    static void transform(PoseStack pose, LocalPlayer player, HumanoidArm arm, float equip) {
        // a first-person arm drawn before this ran the arm pose: this copy is the one to draw
        ScytheArmPose.carried = null;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float time = ScytheSwing.time(player, arm);
        if (time >= 0.0F) {
            pose.mulPose(ScytheReap.first(time, ScytheSwing.from(player), side));
        }
        // the game lowers a held item while its attack recharges, which would hide the stroke: not after a swing of the scythe
        boolean recharging = ScytheSwing.sinceSwing(player) < player.getCurrentItemAttackStrengthDelay() + 2.0F;
        pose.translate(side * 0.56F, -0.52F + (recharging ? 0.0F : equip * -0.6F), -0.72F);
    }
}
