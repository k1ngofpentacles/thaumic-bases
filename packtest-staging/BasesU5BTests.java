package dev.movingcastle.packtest;

import dev.movingcastle.thaumicbases.client.OffhandCastKeys;
import dev.movingcastle.thaumicbases.client.OffhandCastKeys.Out;
import dev.movingcastle.thaumicbases.client.OffhandWandFirstPerson.Cast;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Thaumic Bases U-5 part B: the clock of the off-hand wand's own view ({@link Cast}, pure). A cast never snaps: not at its start (a
 * second cast, a cast with no PREPARE), not at a release, not at the end (the last frame is the carry key the host draws). Batch
 * {@code bases_u5b_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesU5BTests {
    private static final float DT = 0.05F;
    /** The most a key value may move in one DT: the quickest move in the keys is about 0.4 a tick. */
    private static final float STEP = 0.06F;

    private BasesU5BTests() {
    }

    private interface Hold {
        boolean at(float time);
    }

    /** Runs a cast from {@code from} on, and checks each step against the one before (and the first against {@code prev}). */
    private static Out run(List<String> problems, String name, Cast c, float from, float to, Hold holding, float rel, float burst, Out prev) {
        Out out = new Out();
        Out last = prev == null ? null : new Out().copyFrom(prev);
        boolean ended = false;
        for (float t = from; t <= to; t += DT) {
            boolean ok = c.eval(out, t, holding.at(t), rel, burst);
            if (last != null) {
                for (int i = 0; i < 9; i++) {
                    // a unit axis turns about 0.08 per DT in the thrust; a snap is a whole key apart (0.4 and more)
                    if (Math.abs(out.key[i] - last.key[i]) > (i >= 3 && i <= 5 ? 2.0F * STEP : STEP)) {
                        problems.add(name + " jumps at " + t + " in key[" + i + "]: " + last.key[i] + " to " + out.key[i]);
                    }
                }
                float[] a = {last.camPitch, last.camRoll, last.camZoom * 20.0F}, b = {out.camPitch, out.camRoll, out.camZoom * 20.0F};
                for (int i = 0; i < 3; i++) {
                    if (Math.abs(a[i] - b[i]) > 0.12F) {
                        problems.add(name + " camera jumps at " + t + " (" + i + "): " + a[i] + " to " + b[i]);
                    }
                }
            }
            if (last == null) {
                last = new Out();
            }
            last.copyFrom(out);
            if (!ok) {
                ended = true;
                break;
            }
        }
        if (!ended) {
            problems.add(name + " did not end by " + to);
        }
        return last;
    }

    private static void atRest(List<String> problems, String name, Out o, float[] rest) {
        for (int i = 0; i < 9; i++) {
            if (Math.abs(o.key[i] - rest[i]) > 0.02F) {
                problems.add(name + " ends off the carry key in key[" + i + "]: " + o.key[i] + " vs " + rest[i]);
            }
        }
        if (Math.abs(o.key[OffhandCastKeys.ARM]) > 0.02F) {
            problems.add(name + " ends with an arm: " + o.key[OffhandCastKeys.ARM]);
        }
        if (Math.abs(o.camPitch) + Math.abs(o.camRoll) + Math.abs(o.camZoom) > 0.05F) {
            problems.add(name + " ends with the camera off: " + o.camPitch + " " + o.camRoll + " " + o.camZoom);
        }
    }

    private static Cast cast(int kind, boolean staff, float id, boolean hasPrep, Out restartFrom) {
        Cast c = new Cast();
        c.kind = kind;
        c.staff = staff;
        c.id = id;
        c.hasPrep = hasPrep;
        if (restartFrom != null) {
            c.restart = true;
            c.start.copyFrom(restartFrom);
        }
        return c;
    }

    private static void finish(GameTestHelper helper, List<String> problems) {
        if (problems.isEmpty()) {
            helper.succeed();
        } else {
            helper.fail(String.join("; ", problems.subList(0, Math.min(8, problems.size()))));
        }
    }

    @GameTest(batch = "bases_u5b_", template = "empty")
    public static void bases_u5b_instant_runs_to_the_carry_key(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Out w = run(problems, "wand", cast(Cast.INSTANT, false, 100, true, null), 100, 130, t -> false, Float.NaN, Float.NaN, null);
        atRest(problems, "wand", w, OffhandCastKeys.K0);
        Out s = run(problems, "staff", cast(Cast.INSTANT, true, 100, true, null), 100, 130, t -> false, Float.NaN, Float.NaN, null);
        atRest(problems, "staff", s, OffhandCastKeys.S0);
        // no PREPARE seen: the burst is the release, the cast thrusts from the carry key without a wind-up
        Out f = run(problems, "wand without prepare", cast(Cast.INSTANT, false, 100, false, null), 100, 130, t -> false, Float.NaN, 100, null);
        atRest(problems, "wand without prepare", f, OffhandCastKeys.K0);
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5b_", template = "empty")
    public static void bases_u5b_second_cast_blends_from_the_frame(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // a second cast during settle, hold and recovery: thrusts from the frame that was drawn, no step
        for (float at : new float[] {104.5F, 108.0F, 111.0F, 116.0F}) {
            Cast first = cast(Cast.INSTANT, false, 100, true, null);
            Out out = new Out();
            for (float t = 100; t <= at; t += DT) {
                first.eval(out, t, false, Float.NaN, Float.NaN);
            }
            Out frame = new Out().copyFrom(out);
            Cast second = cast(Cast.INSTANT, false, at, true, frame);
            run(problems, "second wand cast at " + at, second, at, at + 25, t -> false, Float.NaN, Float.NaN, frame);
            Cast third = cast(Cast.INSTANT, false, at, false, frame);
            run(problems, "second wand cast without prepare at " + at, third, at, at + 25, t -> false, Float.NaN, at, frame);
        }
        for (float at : new float[] {106.0F, 112.0F, 118.0F}) {
            Cast first = cast(Cast.INSTANT, true, 100, true, null);
            Out out = new Out();
            for (float t = 100; t <= at; t += DT) {
                first.eval(out, t, false, Float.NaN, Float.NaN);
            }
            Out frame = new Out().copyFrom(out);
            run(problems, "second staff cast at " + at, cast(Cast.INSTANT, true, at, true, frame), at, at + 30, t -> false, Float.NaN, Float.NaN, frame);
        }
        // a held cast begun while a cast is still drawn: cross-fades from its frame
        Cast first = cast(Cast.INSTANT, false, 100, true, null);
        Out out = new Out();
        for (float t = 100; t <= 107.0F; t += DT) {
            first.eval(out, t, false, Float.NaN, Float.NaN);
        }
        Out frame = new Out().copyFrom(out);
        Cast held = cast(Cast.CHANNEL, false, 107, true, frame);
        run(problems, "channel begun during settle", held, 107, 130, t -> t < 120, 120, Float.NaN, frame);
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5b_", template = "empty")
    public static void bases_u5b_channel_and_charge_release_without_a_step(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (boolean staff : new boolean[] {false, true}) {
            String n = staff ? "staff " : "wand ";
            Cast ch = cast(Cast.CHANNEL, staff, 200, true, null);
            ch.pulse = 10;
            Out end = run(problems, n + "channel", ch, 200, 260, t -> t < 230, 230, Float.NaN, null);
            atRest(problems, n + "channel", end, staff ? OffhandCastKeys.S0 : OffhandCastKeys.K0);
            // a charge let go at once and one that fires
            Cast fired = cast(Cast.CHARGE, staff, 300, true, null);
            fired.chargeTicks = 20.0F;
            Out e2 = run(problems, n + "charge fired", fired, 300, 360, t -> t < 330, 330, 330, null);
            atRest(problems, n + "charge fired", e2, staff ? OffhandCastKeys.S0 : OffhandCastKeys.K0);
            Cast weak = cast(Cast.CHARGE, staff, 400, true, null);
            weak.chargeTicks = 20.0F;
            Out e3 = run(problems, n + "charge too weak", weak, 400, 460, t -> t < 410, 410, Float.NaN, null);
            atRest(problems, n + "charge too weak", e3, staff ? OffhandCastKeys.S0 : OffhandCastKeys.K0);
        }
        // a channel the client lost the release of (state gone): it recovers from there, not from nothing
        Cast lost = cast(Cast.CHANNEL, false, 500, true, null);
        Out e4 = run(problems, "lost release", lost, 500, 560, t -> t < 520, Float.NaN, Float.NaN, null);
        atRest(problems, "lost release", e4, OffhandCastKeys.K0);
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5b_", template = "empty")
    public static void bases_u5b_pulse_shoves_the_grip_and_the_id_reads_the_cast(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Cast with = cast(Cast.CHANNEL, false, 0, true, null);
        with.pulse = 10;
        Cast without = cast(Cast.CHANNEL, false, 0, true, null);
        Out a = new Out(), b = new Out();
        with.eval(a, 30.0F, true, Float.NaN, Float.NaN);
        without.eval(b, 30.0F, true, Float.NaN, Float.NaN);
        float d = 0.0F;
        for (int i = 0; i < 3; i++) {
            d += Math.abs(a.key[i] - b.key[i]);
        }
        if (d < 0.005F) {
            problems.add("no pulse shove at a pulse: " + d);
        }
        with.eval(a, 34.0F, true, Float.NaN, Float.NaN);
        without.eval(b, 34.0F, true, Float.NaN, Float.NaN);
        if (Math.abs(a.key[0] - b.key[0]) + Math.abs(a.key[1] - b.key[1]) + Math.abs(a.key[2] - b.key[2]) > 1.0E-4F) {
            problems.add("the shove has not returned after 4 ticks");
        }
        float nan = Float.NaN;
        if (Cast.castId(10, 12, nan) != 10 || Cast.castId(10, 50, nan) != 50 || Cast.castId(10, 50, 49.5F) != 10
                || Cast.castId(nan, 5, nan) != 5 || Cast.castId(20, 12, nan) != 20) {
            problems.add("castId misreads a prepare, a burst without one, or a charged release");
        }
        if (!Float.isNaN(Cast.castId(nan, nan, nan))) {
            problems.add("castId of nothing is not NaN");
        }
        finish(helper, problems);
    }
}
