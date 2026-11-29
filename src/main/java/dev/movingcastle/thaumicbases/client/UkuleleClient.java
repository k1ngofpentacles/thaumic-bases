package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import dev.movingcastle.thaumicbases.ukulele.UkuleleMusic;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The ukulele's music and notes (1.8.9 {@code ItemUkulele.onUsingTick} client half, {@code TBEventHandler.clientUkuleleSoundPlayDelay} and
 * {@code TBClient.GuitarSound}). The variant's track starts when the local player starts playing, loops seamlessly while playing
 * continues, follows the player and stops eight ticks after the playing stops. The original's restart timer ({@code soundDelays})
 * is replaced by the loop (user deviation, 2026-11-28). Every playing player sheds a note a beat ({@code spacedNotes}).
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class UkuleleClient {
    /** Ticks of not playing before the track is cut (the original's 8). */
    private static final int STOP_AFTER_TICKS = 8;
    @Nullable
    private static GuitarSound current;

    private UkuleleClient() {
    }

    @Nullable
    private static UkuleleVariant playing(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof UkuleleItem u ? u.variant() : null;
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            current = null;
            return;
        }
        UkuleleVariant variant = playing(player);
        GuitarSound c = current;
        UkuleleVariant live = c != null && !c.isStopped() && c.player == player && mc.getSoundManager().isActive(c) ? c.variant : null;
        if (UkuleleMusic.shouldStart(variant, live)) {
            if (c != null) {
                mc.getSoundManager().stop(c);
            }
            current = new GuitarSound(player, variant);
            mc.getSoundManager().play(current);
        }
    }

    @SubscribeEvent
    public static void notes(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() || playing(player) == null) {
            return;
        }
        String dev = System.getProperty(NOTES_PROPERTY);
        if ("off".equals(dev)) {
            return;   // the render harness's pose shots
        }
        if ("original".equals(dev)) {
            originalNotes(player);
        } else {
            spacedNotes(player);
        }
    }

    /** The original's notes ({@code ItemUkulele.java:86-98}): one each tick close in front of the player. Kept behind the property only. */
    private static void originalNotes(Player player) {
        RandomSource r = player.getRandom();
        Vec3 look = player.getLookAngle();
        player.level().addParticle(ParticleTypes.NOTE,
                player.getX() + look.x / 5.0D + (r.nextDouble() - r.nextDouble()) / 2.0D,
                player.getY() + 1.0D + look.y / 2.0D + (r.nextDouble() - r.nextDouble()) / 10.0D + 0.1D,
                player.getZ() + look.z / 2.0D + (r.nextDouble() - r.nextDouble()) / 5.0D,
                r.nextDouble(), r.nextDouble(), r.nextDouble());
    }

    /**
     * Development: "original" brings back the original's notes (one a tick, close to the face), "off" hides the notes (the render
     * harness's pose shots). Unset, the notes are the spaced ones below (user, 2026-11-28).
     */
    public static final String NOTES_PROPERTY = "thaumicbases.ukulele.notes";
    /** Ticks between notes: one a beat (two strokes), on the down stroke. */
    public static final int NOTE_TICKS = UkuleleStrum.STROKE_TICKS * 2;
    /** Ticks a note lives (the game's own is 6), so about two are in the air at once. */
    private static final int NOTE_LIFE = 16;

    /**
     * One note a beat, as the down stroke crosses the strings (the original shed twenty a second; the user asked for fewer, further
     * apart, each readable as a note). It leaves the instrument at the player's chest, on alternate sides, rises and drifts outwards
     * and ahead. In your own first-person view it starts 1.2 blocks ahead, below the crosshair, so it floats up past the instrument
     * and does not cover the view. The colour steps through the scale note by note.
     */
    private static void spacedNotes(Player player) {
        int ticks = player.getTicksUsingItem();
        if (ticks < 0 || ticks % NOTE_TICKS != UkuleleStrum.STROKE_TICKS / 2) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.particles().get() == net.minecraft.client.ParticleStatus.MINIMAL) {
            return;
        }
        int beat = ticks / NOTE_TICKS;
        double side = (beat & 1) == 0 ? 1.0D : -1.0D;
        double colour = (beat * 5 % 24) / 24.0D;
        RandomSource r = player.getRandom();
        Vec3 ahead;
        Vec3 at;
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            ahead = player.getLookAngle();
            at = player.getEyePosition().add(ahead.scale(1.2D)).add(0.0D, -0.55D, 0.0D);
        } else {
            ahead = Vec3.directionFromRotation(0.0F, player.yBodyRot);
            at = player.position().add(ahead.scale(0.5D)).add(0.0D, 1.05D, 0.0D);
        }
        Vec3 right = ahead.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        at = at.add(right.scale(side * (0.25D + r.nextDouble() * 0.15D)));
        net.minecraft.client.particle.Particle note = mc.particleEngine.createParticle(ParticleTypes.NOTE, at.x, at.y, at.z, colour, 0.0D, 0.0D);
        if (note != null) {
            // the note's own speed is straight up and soon spent; this one keeps rising a little longer and leaves to its side
            Vec3 drift = right.scale(side * 0.16D).add(ahead.scale(0.06D));
            note.setParticleSpeed(drift.x, 0.26D, drift.z);
            note.setLifetime(NOTE_LIFE);
        }
    }

    /** A track that follows the local player and ends when they stop playing. */
    private static final class GuitarSound extends AbstractTickableSoundInstance {
        private final Player player;
        private final UkuleleVariant variant;
        private int notPlaying;

        GuitarSound(Player player, UkuleleVariant variant) {
            super(TBSounds.GUITAR.get(variant).get(), SoundSource.RECORDS, player.getRandom());
            this.player = player;
            this.variant = variant;
            this.looping = true;
            this.delay = 0;
            this.volume = 1.0F;
            this.pitch = 1.0F;
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
        }

        @Override
        public void tick() {
            if (!this.player.isAlive() || this.player.isRemoved()) {
                this.stop();
                return;
            }
            if (playing(this.player) != null) {
                this.notPlaying = 0;
                this.x = this.player.getX();
                this.y = this.player.getY();
                this.z = this.player.getZ();
            } else if (++this.notPlaying >= STOP_AFTER_TICKS) {
                this.stop();
            }
        }

        /** A muted Records slider still starts the instance, so {@code isActive} holds and no new one starts every tick. */
        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
