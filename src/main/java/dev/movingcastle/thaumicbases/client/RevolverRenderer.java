package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.revolver.RevolverUpgrade;
import dev.movingcastle.thaumicbases.revolver.Revolvers;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Draws Thaumaturge's Revolver: the original's OBJ ({@code models/revolver/revolver.obj}, nine groups) with its five textures and the four upgrade
 * override sets, the barrel turning by the eased rotation, and in first person with a jar loaded a red pulse on the middle metal ({@code RenderRevolver}).
 * Where it sits in each view is {@link RevolverPose}. Part texture sets: 0 handle, 1 barrel, 2 dark metal, 3 gun, 4 press; later upgrades win.
 */
public final class RevolverRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation OBJ = ThaumicBases.id("models/item/revolver.obj");
    private static final String[] BASE = {"handle", "barrel", "dark_metal", "gun", "press"};
    private static RevolverRenderer instance;
    private static Map<String, List<float[][]>> groups;

    /** The drawn barrel angle and the tick it was eased to, per stack (the original kept it per stack in its NBT); ItemStack has
     *  identity equality, so the weak map holds one entry per live stack and drops it with the stack. */
    private static final Map<ItemStack, double[]> RENDERED = new java.util.WeakHashMap<>();

    private RevolverRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static RevolverRenderer get() {
        if (instance == null) {
            instance = new RevolverRenderer();
        }
        return instance;
    }

    public static final class Extensions implements IClientItemExtensions {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return RevolverRenderer.get();
        }

        /** A player holding it gets the one-hand hold ({@link RevolverArmPose}); other holders keep the display transform. */
        @Override
        public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity entity,
                net.minecraft.world.InteractionHand hand, ItemStack stack) {
            return RevolverArmPose.HOLD.getValue();
        }
    }

    /** Dropped on resource reload so an edited mesh is picked up. */
    public static void clear() {
        groups = null;
    }

    private static ResourceLocation tex(String name) {
        return ThaumicBases.id("textures/item/revolver/" + name + ".png");
    }

    private static Map<String, List<float[][]>> mesh() {
        if (groups != null) {
            return groups;
        }
        Map<String, List<float[][]>> out = new LinkedHashMap<>();
        List<float[]> v = new ArrayList<>();
        List<float[]> vt = new ArrayList<>();
        Resource resource = Minecraft.getInstance().getResourceManager().getResource(OBJ).orElse(null);
        if (resource == null) {
            ThaumicBases.LOG.warn("Missing revolver mesh {}", OBJ);
            return groups = out;
        }
        try (BufferedReader in = new BufferedReader(new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
            List<float[][]> cur = null;
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.trim().split("\\s+");
                switch (p[0]) {
                    case "o", "g" -> cur = out.computeIfAbsent(p[1], k -> new ArrayList<>());
                    case "v" -> v.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                    case "vt" -> vt.add(new float[]{Float.parseFloat(p[1]), 1.0F - Float.parseFloat(p[2])});
                    case "f" -> {
                        if (cur == null) {
                            break;
                        }
                        int n = p.length - 1;
                        float[][] face = new float[4][];
                        for (int i = 0; i < 4; i++) {
                            String[] idx = p[1 + Math.min(i, n - 1)].split("/");
                            float[] pos = v.get(Integer.parseInt(idx[0]) - 1);
                            float[] uv = idx.length > 1 && !idx[1].isEmpty() ? vt.get(Integer.parseInt(idx[1]) - 1) : new float[]{0, 0};
                            face[i] = new float[]{pos[0], pos[1], pos[2], uv[0], uv[1], 0, 0, 0};
                        }
                        flatten(face);
                        cur.add(face);
                    }
                    default -> {
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            ThaumicBases.LOG.warn("Could not read revolver mesh {}", OBJ, e);
        }
        return groups = out;
    }

    /** Each face lit by its own normal (the 1.7.10 loader had none in the file either). */
    private static void flatten(float[][] f) {
        float ax = f[1][0] - f[0][0], ay = f[1][1] - f[0][1], az = f[1][2] - f[0][2];
        float bx = f[2][0] - f[0][0], by = f[2][1] - f[0][1], bz = f[2][2] - f[0][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-6F) {
            nx = 0;
            ny = 1;
            nz = 0;
        } else {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        for (float[] q : f) {
            q[5] = nx;
            q[6] = ny;
            q[7] = nz;
        }
    }

    private static void part(String group, PoseStack pose, VertexConsumer out, int argb, int light) {
        List<float[][]> faces = mesh().get(group);
        if (faces == null) {
            return;
        }
        PoseStack.Pose last = pose.last();
        for (float[][] face : faces) {
            for (float[] q : face) {
                out.addVertex(last, q[0], q[1], q[2]).setColor(argb).setUv(q[3], q[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, q[5], q[6], q[7]);
            }
        }
    }

    /** The texture of each of the five parts: the base set, then each upgrade's override (the original's {@code getOverridePartTexture}). */
    static String[] textures(ItemStack stack) {
        String[] t = BASE.clone();
        Map<RevolverUpgrade, Integer> up = Revolvers.upgrades(stack);
        for (RevolverUpgrade u : RevolverUpgrade.values()) {
            if (!up.containsKey(u)) {
                continue;
            }
            switch (u) {
                case ELDRITCH -> t[2] = "dark_metal_eldritch";
                case PRIMAL -> t[3] = "gun_primal";
                case TAINTED -> t[3] = "gun_tainted";
                case VOID -> t[0] = "handle_void";
                default -> {
                }
            }
        }
        return t;
    }

    private static float barrelAngle(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        float target = Revolvers.barrel(stack);
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        double[] state = RENDERED.computeIfAbsent(stack, s -> new double[]{target, now});
        float rendered = (float) state[0];
        long renderedTick = (long) state[1];
        if (now != renderedTick) {
            rendered = RevolverPose.ease(rendered, target, now - renderedTick);
            renderedTick = now;
        } else if (rendered > target) {
            rendered = target;
        }
        state[0] = rendered;
        state[1] = renderedTick;
        // between client ticks the drawn angle moves on by the share of a step already elapsed
        return Math.min(target, rendered + (rendered < target ? RevolverPose.BARREL_STEP * partial : 0.0F));
    }

    private static RevolverPose.Pose poseFor(ItemDisplayContext context, boolean sneaking) {
        return switch (context) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> sneaking ? RevolverPose.FIRST_SNEAKING : RevolverPose.FIRST_STANDING;
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> RevolverPose.THIRD;
            case GUI -> RevolverPose.GUI;
            case FIXED -> RevolverPose.FIXED;
            default -> RevolverPose.GROUND;
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        boolean first = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        boolean sneaking = first && mc.player != null && mc.player.isShiftKeyDown();
        RevolverPose.Pose p = poseFor(context, sneaking);
        float wrist = 0.0F, wristYaw = 0.0F;
        if (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            // a player posed by RevolverArmPose: the gun along the forearm, turned at the wrist
            float[] posed = RevolverArmPose.takeWrist(context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
            if (posed != null) {
                p = RevolverPose.THIRD_ALIGNED;
                wrist = posed[0];
                wristYaw = posed[1];
            }
        }
        float side = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND ? -1.0F : 1.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);   // vanilla centred the cube on the origin of the model: undo it
        pose.translate(side * p.x(), p.y(), p.z());
        pose.mulPose(Axis.ZP.rotationDegrees(side * p.rz()));
        pose.mulPose(Axis.YP.rotationDegrees(side * (p.ry() + wristYaw)));
        pose.mulPose(Axis.XP.rotationDegrees(p.rx() + wrist));
        pose.scale(p.scale(), p.scale(), p.scale());
        pose.translate(-p.pivot()[0], -p.pivot()[1], -p.pivot()[2]);
        drawModel(stack, pose, buffers, light, first);
        pose.popPose();
    }

    /** The gun in its own model units (muzzle toward -z, top +y), with {@code pulse} for the red glow of a loaded jar (first person). */
    void drawModel(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, boolean first) {
        Minecraft mc = Minecraft.getInstance();
        String[] t = textures(stack);
        part("Cylinder", pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[0]))), -1, light);
        part("Plane", pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[0]))), -1, light);
        float rot = barrelAngle(stack);
        double r = Math.toRadians(rot);
        pose.pushPose();
        pose.translate(0.0, RevolverPose.BARREL_HEIGHT, 0.0);
        pose.translate(0.0, -Math.cos(r) * RevolverPose.BARREL_RADIUS, 0.0);
        pose.translate(Math.sin(r) * RevolverPose.BARREL_RADIUS, 0.0, 0.0);
        pose.mulPose(Axis.ZP.rotationDegrees(rot));
        part("rBarrel_Cube.001", pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[1]))), -1, light);
        pose.popPose();
        VertexConsumer metal = buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[2])));
        part("Cube.003_Cube.004", pose, metal, -1, light);
        part("Cube.002_Cube.003", pose, metal, -1, light);
        part("Cube_Cube.001", pose, metal, -1, light);
        VertexConsumer gun = buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[3])));
        part("Cylinder.002", pose, gun, -1, light);
        part("Plane.001", pose, gun, -1, light);
        part("Cube.001_Cube.005", pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(t[4]))), -1, light);
        if (first && !Revolvers.jar(stack).isEmpty() && mc.player != null) {
            float alpha = RevolverPose.pulseAlpha(mc.player.tickCount + mc.getTimer().getGameTimeDeltaPartialTick(false));
            pose.pushPose();
            pose.scale(RevolverPose.PULSE_SCALE, RevolverPose.PULSE_SCALE, RevolverPose.PULSE_SCALE);
            pose.translate(RevolverPose.PULSE_OFFSET[0], RevolverPose.PULSE_OFFSET[1], RevolverPose.PULSE_OFFSET[2]);
            int argb = ((int) (alpha * 255.0F) << 24) | 0xFF0000;
            part("Cube_Cube.001", pose, buffers.getBuffer(RenderType.entityTranslucent(tex(t[2]))), argb, light);
            pose.popPose();
        }
    }

    /** Which textures a stack uses, by part (for the harness and the tests). */
    public static Map<String, String> textureMap(ItemStack stack) {
        Map<String, String> m = new HashMap<>();
        String[] t = textures(stack);
        String[] names = {"handle", "barrel", "metal", "gun", "press"};
        for (int i = 0; i < 5; i++) {
            m.put(names[i], t[i]);
        }
        return m;
    }
}
