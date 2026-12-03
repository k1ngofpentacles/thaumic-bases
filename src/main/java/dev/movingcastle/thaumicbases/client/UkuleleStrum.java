package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ukulele.UkuleleStance;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The ukulele's playing motion, shared by first person ({@link UkuleleFirstPerson}), third person ({@link UkuleleArmPose},
 * {@link UkuleleBodyLayer}) and the proposed note pacing. Pure functions of the ticks the instrument has been played, so every viewer
 * sees the same stroke and the motion starts with the music.
 * <p>
 * The strumming hand swings like a pendulum, down on each beat and up between (one stroke every {@link #STROKE_TICKS}); the bar is the
 * island strum, "down, down-up, up-down-up": the strokes that sound are wide, the two that miss the strings are small.
 */
public final class UkuleleStrum {
    /** Ticks per stroke (an eighth note at 120 beats a minute) and strokes per bar. */
    public static final int STROKE_TICKS = 5;
    public static final int BAR_STROKES = 8;
    /** Which strokes of the bar sound: D . D U . U D U. */
    private static final boolean[] SOUNDS = {true, false, true, true, false, true, true, true};
    /** Width of a stroke that misses the strings, as a part of a sounding one. */
    private static final float GHOST = 0.3F;
    /** Ticks for the instrument and arms to come up into the playing pose. */
    public static final float RAISE_TICKS = 5.0F;
    /** Where the fretting hand sits along the neck in each bar (model units from its home, towards the head is negative). */
    private static final float[] CHORDS = {0.0F, -0.55F, 0.35F, -0.25F};
    /** Ticks the fretting hand takes to move to the next chord. */
    private static final float CHORD_MOVE_TICKS = 4.0F;

    private UkuleleStrum() {
    }

    /**
     * The arm that strums if {@code entity} is playing a ukulele, else null: the MAIN arm, whichever hand holds the instrument (U-2:
     * the ukulele is played from the off hand with a casting bracelet in the main hand, and the main arm strums; left-handed players
     * mirror). The other arm frets. Reads {@link UkuleleStance} (the lane's common reads), for any living entity.
     */
    public static HumanoidArm strumArm(LivingEntity entity) {
        if (!UkuleleStance.isPlaying(entity)) {
            return null;
        }
        return entity instanceof Player player ? UkuleleStance.strummingArm(player) : entity.getMainArm();
    }

    /** The casting bracelet on the strumming wrist (held in the main hand), or empty. */
    public static ItemStack strummingBracelet(LivingEntity entity) {
        if (entity instanceof Player player) {
            return UkuleleStance.strummingBracelet(player);
        }
        ItemStack main = entity.getMainHandItem();
        return main.getItem() instanceof CastingBracelet ? main : ItemStack.EMPTY;
    }

    /** The casting bracelet on the fretting wrist (worn in the Curios slot), the headstock caster, or empty. */
    public static ItemStack headstockBracelet(LivingEntity entity) {
        return entity instanceof Player player ? UkuleleStance.headstockBracelet(player) : BraceletApi.curio(entity); // slot-walk: memo
    }

    /** Ticks played so far, with the partial tick. */
    public static float time(LivingEntity entity) {
        return entity.getTicksUsingItem() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Whether stroke {@code index} of the bar sounds. */
    public static boolean sounds(int index) {
        return SOUNDS[Math.floorMod(index, BAR_STROKES)];
    }

    /** Whether a sounding stroke crosses the strings on this tick (the middle of the stroke). */
    public static boolean strikeAt(int ticks) {
        return ticks >= 0 && ticks % STROKE_TICKS == STROKE_TICKS / 2 && sounds(ticks / STROKE_TICKS);
    }

    private static float width(int index) {
        return sounds(index) ? 1.0F : GHOST;
    }

    /** The strumming hand across the strings: +1 above them, -1 below, 0 on them. Continuous; always within -1..1. */
    public static float strum(float time) {
        float t = Math.max(0.0F, time) / STROKE_TICKS;
        int index = Mth.floor(t);
        float part = t - index;
        float mid = width(index);
        float edge = part < 0.5F ? (width(index - 1) + mid) * 0.5F : (mid + width(index + 1)) * 0.5F;
        float amount = Mth.lerp(Math.abs(part - 0.5F) * 2.0F, mid, edge);
        return Mth.cos(t * Mth.PI) * amount;
    }

    /** The fretting hand along the neck, in model units from its home: a new chord each bar, reached in a quick slide. */
    public static float fret(float time) {
        float bars = Math.max(0.0F, time) / (STROKE_TICKS * BAR_STROKES);
        int bar = Mth.floor(bars);
        float into = (bars - bar) * STROKE_TICKS * BAR_STROKES / CHORD_MOVE_TICKS;
        float from = CHORDS[Math.floorMod(bar - 1, CHORDS.length)];
        float to = CHORDS[bar % CHORDS.length];
        return bar == 0 ? to : Mth.lerp(ease(Mth.clamp(into, 0.0F, 1.0F)), from, to);
    }

    /** 0 to 1 as the playing pose comes up. */
    public static float raise(float time) {
        return ease(Mth.clamp(time / RAISE_TICKS, 0.0F, 1.0F));
    }

    static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
