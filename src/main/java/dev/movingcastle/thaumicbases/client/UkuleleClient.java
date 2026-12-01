package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import dev.movingcastle.thaumicbases.ukulele.UkuleleMusic;
import dev.movingcastle.thaumicbases.ukulele.UkuleleStance;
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

    /** The graft cast's cue (phase 0 instant, 1 channel start, 2 channel end) at the headstock origin heading dir: the aiming look ({@link UkuleleAimLook}). */
    public static void onGraft(Player player, int phase, Vec3 origin, Vec3 dir) {
        UkuleleAimLook.graft(player, phase);
        graftSound(player, phase);
        if (System.getProperty("thaumicbases.ukulele.debug") != null) ThaumicBases.LOG.info("[tb qa ukulele] payload phase {} received", phase);
    }

    /** Ticks an accent keeps the local loop ducked (the accent is 0.65 s long). */
    private static final int ACCENT_TICKS = 13;
    /** The loop's volume while an accent or a channel sounds, and ticks to ease there and back (so it does not pump). */
    private static final float DUCK_VOLUME = 0.6F;
    private static final int DUCK_EASE_TICKS = 4;
    /** Ticks a channel bed takes to fade to silence at its end. */
    private static final int CHANNEL_FADE_TICKS = 3;
    /** The accent's volume per tune (cast-sounds notes, choice 1 B: no accent more than about 9 dB over its loop). */
    private static float accentVolume(UkuleleVariant v) {
        return switch (v) {
            case KNOWLEDGE -> 0.87F;
            case RESISTANCE -> 0.66F;
            case BUFFING -> 0.38F;
            default -> 1.0F;
        };
    }

    /** One channel bed per caster, by entity id. */
    private static final java.util.Map<Integer, ChannelSound> CHANNELS = new java.util.HashMap<>();
    /** The game tick until which the local player's loop is ducked for an accent. */
    private static long duckUntil;

    private static void graftSound(Player player, int phase) {
        Minecraft mc = Minecraft.getInstance();
        if (phase == 2) {
            ChannelSound ended = CHANNELS.remove(player.getId());
            if (ended != null) {
                ended.fadeOut();
            }
            return;
        }
        if (phase != 0 && phase != 1) {
            return;
        }
        UkuleleVariant tune = UkuleleStance.currentSong(player);
        if (tune == null) {
            tune = UkuleleVariant.SIMPLE;
        }
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), TBSounds.GUITAR_CAST.get(tune).get(),
                SoundSource.RECORDS, accentVolume(tune), 1.0F, false);
        if (player == mc.player) {
            duckUntil = player.level().getGameTime() + ACCENT_TICKS;
        }
        if (phase == 1) {
            ChannelSound old = CHANNELS.put(player.getId(), new ChannelSound(player, tune));
            if (old != null) {
                mc.getSoundManager().stop(old);
            }
            mc.getSoundManager().play(CHANNELS.get(player.getId()));
        }
    }

    /** True while the local player's own channel bed sounds (the loop stays ducked for the whole channel). */
    private static boolean localChannelling() {
        Player me = Minecraft.getInstance().player;
        return me != null && CHANNELS.containsKey(me.getId());
    }

    @Nullable
    private static UkuleleVariant playing(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof UkuleleItem ? UkuleleStance.currentSong(player) : null;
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

    /** The channelled cast's tremolo bed: loops at the caster, fades over three ticks when the channel ends or the caster stops playing. */
    private static final class ChannelSound extends AbstractTickableSoundInstance {
        private final Player player;
        private boolean fading;
        private int fadeLeft = CHANNEL_FADE_TICKS;

        ChannelSound(Player player, UkuleleVariant tune) {
            super(TBSounds.GUITAR_CHANNEL.get(tune).get(), SoundSource.RECORDS, player.getRandom());
            this.player = player;
            this.looping = true;
            this.delay = 0;
            this.volume = 1.0F;
            this.pitch = 1.0F;
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
        }

        void fadeOut() {
            this.fading = true;
        }

        @Override
        public void tick() {
            if (!this.fading && (!this.player.isAlive() || this.player.isRemoved() || !(this.player.isUsingItem()
                    && this.player.getUseItem().getItem() instanceof UkuleleItem))) {
                this.fading = true;
            }
            if (this.fading) {
                if (--this.fadeLeft <= 0) {
                    this.stop();
                    CHANNELS.remove(this.player.getId(), this);
                    return;
                }
                this.volume = (float) this.fadeLeft / CHANNEL_FADE_TICKS;
            }
            this.x = this.player.getX();
            this.y = this.player.getY();
            this.z = this.player.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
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
            // the duck: ease toward 0.6 while an accent sounds or a channel runs, back to full after
            float target = localChannelling() || this.player.level().getGameTime() < duckUntil ? DUCK_VOLUME : 1.0F;
            if (this.volume != target) {
                float step = (1.0F - DUCK_VOLUME) / DUCK_EASE_TICKS;
                this.volume = this.volume < target ? Math.min(target, this.volume + step) : Math.max(target, this.volume - step);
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
