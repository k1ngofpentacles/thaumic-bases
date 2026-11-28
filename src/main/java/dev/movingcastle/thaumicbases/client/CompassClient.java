package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BeamInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.compass.SpawnerFinder;
import dev.movingcastle.thaumicbases.item.ThauminiteCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The Thauminite Compass while held in the main hand (1.8.9's {@code ItemSpawnerCompass.onUpdate} and {@code TBEventHandler}
 * client tick): the nearest loaded spawner is searched at once on the first held tick and then every 20 ticks, and a red beam from
 * in front of the eyes points to it each tick. Nothing at all runs on a tick when no compass is held, and the cache is dropped.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class CompassClient {
    private static final int RESCAN_TICKS = 20;
    private static final int COLOUR = 0xFF0000;
    // Deviations (user, 2026-11-28): reach, per-axis clamp 10 unchanged but divisor 20 -> 6 (longer, leans harder toward the spawner);
    // calmer flicker: a new beam every 2 ticks (was every tick) and age 8 -> 6 ticks, so at most three overlap (was up to eight).
    private static final double REACH_DIVISOR = 6.0;
    private static final int BEAM_EVERY = 2;
    private static final int BEAM_AGE = 6;
    private static final int BEAM_TYPE = 2;
    private static final float END_MOD = 0.08F;

    private static BlockPos target;
    private static ClientLevel scanned;
    private static int sinceScan;
    private static boolean held;

    private CompassClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !(player.getMainHandItem().getItem() instanceof ThauminiteCompassItem)) {
            if (held) {
                held = false;
                target = null;
                scanned = null;
            }
            return;
        }
        if (!held || scanned != mc.level || ++sinceScan >= RESCAN_TICKS) {
            held = true;
            scanned = mc.level;
            sinceScan = 0;
            target = SpawnerFinder.nearest(mc.level, player.getEyePosition(), mc.options.getEffectiveRenderDistance(),
                    SpawnerFinder.COMPASS_TARGETS);
        }
        if (target != null && player.tickCount % BEAM_EVERY == 0) {
            beam(player, target);
        }
    }

    /** {@code ItemSpawnerCompass.java:25-61}: each axis of (spawner centre - eye) is clamped to +-10, then divided by 20. */
    private static void beam(LocalPlayer player, BlockPos spawner) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double ox = Mth.clamp(spawner.getX() + 0.5 - eye.x, -10.0, 10.0) / REACH_DIVISOR;
        double oy = Mth.clamp(spawner.getY() + 0.5 - eye.y, -10.0, 10.0) / REACH_DIVISOR;
        double oz = Mth.clamp(spawner.getZ() + 0.5 - eye.z, -10.0, 10.0) / REACH_DIVISOR;
        BeamManager.addBeam(new BeamInstance(eye.x + look.x, eye.y + look.y, eye.z + look.z,
                eye.x + look.x + ox, eye.y + look.y + oy, eye.z + look.z + oz, COLOUR, BEAM_AGE, BEAM_TYPE, END_MOD, false, -1, false));
    }
}
