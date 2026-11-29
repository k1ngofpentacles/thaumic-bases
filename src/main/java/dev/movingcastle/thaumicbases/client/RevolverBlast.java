package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.content.particle.CurlyWispParticleOptions;
import com.leclowndu93150.thaumaturge.content.particle.SparkParticleOptions;
import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import dev.movingcastle.thaumicbases.item.CrystalClusterItem;
import dev.movingcastle.thaumicbases.revolver.RevolverUpgrade;
import dev.movingcastle.thaumicbases.revolver.Revolvers;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The revolver's muzzle blast, ours (user, 2026-11-29: "an actual blast particle effect ... thaumaturgy-adjacent"). A real revolver throws
 * flash and smoke from the muzzle and, sideways, from the gap between cylinder and barrel; here the flash is arcane: the host's crackling
 * spark at the muzzle and at the gap, a short spray of its sparkles down the line of fire, and a little of its curling wisp as smoke, in
 * the red of the vis jar (purple with the Tainted upgrade, the six primal colours with Primal). Client only, spawned once per shot from
 * {@link RevolverMotion} when the shot is seen (the same moment the kick starts), so nothing runs while no revolver is drawn.
 */
public final class RevolverBlast {
    /** The model's muzzle and the gap in front of the cylinder (model units; the bore's axis is y 3.06). */
    static final float[] MUZZLE = {0.0F, 3.06F, -10.9F};
    static final float GAP_Z = -5.0F, GAP_OUT = 1.1F;
    /** Vis red, the wisp's starting grey-violet (it darkens by itself as the host's wisps do). */
    static final int RED = 0xFFFF3828, SMOKE = 0xFFB4AEC4;
    private static final int[] PRIMALS = {CrystalClusterItem.Kind.FIRE.color, CrystalClusterItem.Kind.WATER.color,
            CrystalClusterItem.Kind.EARTH.color, CrystalClusterItem.Kind.AIR.color, CrystalClusterItem.Kind.ORDER.color,
            CrystalClusterItem.Kind.ENTROPY.color};

    /** First person: the gun's model-to-view matrix of the last drawn frame (by hand: main, off), or null. */
    static final Matrix4f[] FIRST_FRAME = new Matrix4f[2];

    private RevolverBlast() {
    }

    /** One shot's blast for the revolver {@code stack} that {@code entity} holds. */
    static void spawn(LivingEntity entity, ItemStack stack, float aim) {
        Minecraft mc = Minecraft.getInstance();
        Level level = entity.level();
        boolean main = entity.getMainHandItem() == stack;
        HumanoidArm arm = main ? entity.getMainArm() : entity.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        Vec3 muzzle, gap, forward, right;
        Matrix4f frame = FIRST_FRAME[main ? 0 : 1];
        if (entity == mc.player && mc.options.getCameraType().isFirstPerson() && frame != null) {
            // where the drawn gun is: view space (x right, y up, -z ahead) carried into the world by the camera's axes
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 at = camera.getPosition();
            Vec3 look = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), camRight = new Vec3(camera.getLeftVector()).scale(-1.0);
            Vector3f m = frame.transformPosition(new Vector3f(MUZZLE[0], MUZZLE[1], MUZZLE[2]));
            Vector3f g = frame.transformPosition(new Vector3f(0.0F, MUZZLE[1], GAP_Z));
            muzzle = at.add(camRight.scale(m.x)).add(up.scale(m.y)).add(look.scale(-m.z));
            gap = at.add(camRight.scale(g.x)).add(up.scale(g.y)).add(look.scale(-g.z));
            forward = muzzle.subtract(gap).normalize();
            right = camRight;
        } else {
            // third person: from the eye along the look, by the arm's pose (RevolverArmPose): low and out when standing, on the line of sight when aiming
            Vec3 look = entity.getViewVector(1.0F);
            Vec3 flat = new Vec3(look.x, 0.0, look.z).normalize();
            right = new Vec3(-flat.z, 0.0, flat.x);
            Vec3 eye = entity.getEyePosition();
            Vec3 standing = eye.add(flat.scale(0.85)).add(right.scale(side * 0.36)).add(0.0, -0.62, 0.0);
            Vec3 aiming = eye.add(look.scale(1.15)).add(right.scale(side * 0.06)).add(0.0, -0.12, 0.0);
            muzzle = standing.lerp(aiming, aim);
            forward = look;
            gap = muzzle.subtract(forward.scale(0.33));
        }
        RandomSource random = entity.getRandom();
        Map<RevolverUpgrade, Integer> upgrades = Revolvers.upgrades(stack);
        boolean primal = upgrades.containsKey(RevolverUpgrade.PRIMAL);
        int base = upgrades.containsKey(RevolverUpgrade.TAINTED) ? 0xFF000000 | CrystalClusterItem.Kind.TAINTED.color : RED;
        // the flash: the crackle at the muzzle, smaller ones thrown sideways out of the cylinder gap
        level.addParticle(new SparkParticleOptions(tint(base, primal, random), 1.0F, 2.4F), muzzle.x, muzzle.y, muzzle.z, 0.0, 0.0, 0.0);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 at = gap.add(right.scale(s * GAP_OUT * 0.055));
            level.addParticle(new SparkParticleOptions(tint(base, primal, random), 0.8F, 0.9F), at.x, at.y, at.z, 0.0, 0.0, 0.0);
        }
        // the spray down the line of fire
        for (int i = 0; i < 7; i++) {
            Vec3 v = forward.scale(0.16 + random.nextDouble() * 0.2).add((random.nextDouble() - 0.5) * 0.08, (random.nextDouble() - 0.5) * 0.08,
                    (random.nextDouble() - 0.5) * 0.08);
            level.addParticle(new SparkleParticleOptions(tint(base, primal, random), 0.45F + random.nextFloat() * 0.35F, 0, 0.78F, 0.0F, 2, true),
                    muzzle.x, muzzle.y, muzzle.z, v.x, v.y, v.z);
        }
        // the smoke: a little, drifting up and on
        for (int i = 0; i < 3; i++) {
            Vec3 v = forward.scale(0.015 + random.nextDouble() * 0.02).add(0.0, 0.012 + random.nextDouble() * 0.01, 0.0);
            level.addParticle(new CurlyWispParticleOptions(SMOKE, 0.32F, 0.12F + random.nextFloat() * 0.05F, 1 + i, 0),
                    muzzle.x, muzzle.y, muzzle.z, v.x, v.y, v.z);
        }
    }

    private static int tint(int base, boolean primal, RandomSource random) {
        return primal ? 0xFF000000 | PRIMALS[random.nextInt(PRIMALS.length)] : base;
    }
}
