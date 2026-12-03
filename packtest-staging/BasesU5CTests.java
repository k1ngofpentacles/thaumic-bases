package dev.movingcastle.packtest;

import dev.movingcastle.thaumicbases.client.OffhandCastKeys.Third;
import dev.movingcastle.thaumicbases.client.OffhandWandStance;
import dev.movingcastle.thaumicbases.client.OffhandWandStance.Clock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Thaumic Bases U-5 part C: the third-person clock of the off-hand cast ({@link Clock}, pure). Nothing is set outright: not at the
 * start (a fresh cast, a second cast, a cast with no PREPARE), not at a release, not at the end (the last frame is all zero). Batch
 * {@code bases_u5c_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesU5CTests {
    private static final float DT = 0.05F;

    private BasesU5CTests() {
    }

    private interface Hold {
        boolean at(float time);
    }

    private static final String[] NAMES = {"arm", "draw", "above", "turn", "stride", "rear", "lean", "freeX", "freeZ", "overshoot", "kick",
            "flick", "shudder", "sway", "freeSway", "staffHandX", "staffTilt", "staffLift"};
    /** The most a field may move in one DT: the quickest moves are about 1.4 a tick (the lean's and the tilt's are in degrees: more). */
    private static final float[] STEP = {0.12F, 0.12F, 0.12F, 0.12F, 0.12F, 0.05F, 0.8F, 0.12F, 0.12F, 0.05F, 0.05F, 0.05F, 0.05F, 0.02F,
            0.03F, 0.1F, 3.0F, 0.5F};

    private static float[] vals(Third o) {
        return new float[] {o.arm, o.draw, o.wandAbove, o.turn, o.stride, o.rear, o.lean, o.freeX, o.freeZ, o.overshoot, o.kick, o.flick,
                o.shudder, o.sway, o.freeSway, o.staffHandX, o.staffTilt, o.staffLift};
    }

    /** Runs a clock over {@code [from, to]}; every step is checked against the one before (the first against {@code prev}). Returns the last frame. */
    private static Third run(List<String> problems, String name, Clock c, float from, float to, Hold holding, float rel, Third prev) {
        Third out = new Third(), last = new Third();
        boolean has = prev != null;
        if (has) {
            OffhandWandStance.copy(last, prev);
        }
        boolean ended = false;
        for (float t = from; t <= to; t += DT) {
            boolean ok = c.eval(out, t, holding.at(t), rel);
            if (has) {
                float[] a = vals(last), b = vals(out);
                for (int i = 0; i < a.length; i++) {
                    // the arm's targets (draw, the wand's angle above the look, the staff's hand angle) count only through the arm's weight
                    if ((i == 1 || i == 2 || i == 15) && a[0] < 0.01F && b[0] < 0.01F) {
                        continue;
                    }
                    if (Math.abs(a[i] - b[i]) > STEP[i]) {
                        problems.add(name + " jumps at " + t + " in " + NAMES[i] + ": " + a[i] + " to " + b[i]);
                    }
                }
            }
            OffhandWandStance.copy(last, out);
            has = true;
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

    private static void atRest(List<String> problems, String name, Third o) {
        float sum = 0.0F;
        for (float v : vals(o)) {
            sum += Math.abs(v);
        }
        // the staff's hand angle is an angle for the arm to take when it is up, not a pose: it is not part of "at rest"
        sum -= Math.abs(o.staffHandX);
        if (sum > 0.01F || o.arm > 0.001F) {
            problems.add(name + " does not end at rest: " + java.util.Arrays.toString(vals(o)));
        }
    }

    private static Clock clock(boolean channel, boolean staff, float id, boolean hasPrep, Third from) {
        Clock c = new Clock();
        c.channel = channel;
        c.staff = staff;
        c.id = id;
        c.hasPrep = hasPrep;
        c.from = from;
        return c;
    }

    private static void finish(GameTestHelper helper, List<String> problems) {
        if (problems.isEmpty()) {
            helper.succeed();
        } else {
            helper.fail(String.join("; ", problems.subList(0, Math.min(8, problems.size()))));
        }
    }

    @GameTest(batch = "bases_u5c_", template = "empty")
    public static void bases_u5c_instant_ends_at_rest_when_the_own_view_does(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // the own view's wand cast is over 19 ticks after its first fx, the staff's after 23
        Clock w = clock(false, false, 100, true, null);
        Third wEnd = run(problems, "wand", w, 100, 130, t -> false, Float.NaN, new Third());
        atRest(problems, "wand", wEnd);
        Clock s = clock(false, true, 100, true, null);
        Third sEnd = run(problems, "staff", s, 100, 130, t -> false, Float.NaN, new Third());
        atRest(problems, "staff", sEnd);
        Third mid = new Third();
        if (!clock(false, false, 0, true, null).eval(mid, 18.0F, false, Float.NaN) || clock(false, false, 0, true, null).eval(mid, 19.1F, false, Float.NaN)) {
            problems.add("the wand cast does not end at 19 ticks");
        }
        if (!clock(false, true, 0, true, null).eval(mid, 22.0F, false, Float.NaN) || clock(false, true, 0, true, null).eval(mid, 23.1F, false, Float.NaN)) {
            problems.add("the staff cast does not end at 23 ticks");
        }
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5c_", template = "empty")
    public static void bases_u5c_no_prepare_and_second_cast_blend_in(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // no PREPARE: the anticipation is skipped, so the arm is blended up from rest, not set
        run(problems, "wand without prepare", clock(false, false, 100, false, new Third()), 100, 130, t -> false, Float.NaN, new Third());
        run(problems, "staff without prepare", clock(false, true, 100, false, new Third()), 100, 130, t -> false, Float.NaN, new Third());
        // a second cast while the last is still drawn: from the frame that was drawn
        for (float at : new float[] {104.5F, 108.0F, 111.0F, 116.0F}) {
            Clock first = clock(false, false, 100, true, null);
            Third frame = new Third();
            for (float t = 100; t <= at; t += DT) {
                first.eval(frame, t, false, Float.NaN);
            }
            Third from = new Third();
            OffhandWandStance.copy(from, frame);
            run(problems, "second wand cast at " + at, clock(false, false, at, true, from), at, at + 25, t -> false, Float.NaN, frame);
            run(problems, "second wand cast without prepare at " + at, clock(false, false, at, false, from), at, at + 25, t -> false, Float.NaN, frame);
        }
        for (float at : new float[] {106.0F, 112.0F, 118.0F}) {
            Clock first = clock(false, true, 100, true, null);
            Third frame = new Third();
            for (float t = 100; t <= at; t += DT) {
                first.eval(frame, t, false, Float.NaN);
            }
            Third from = new Third();
            OffhandWandStance.copy(from, frame);
            run(problems, "second staff cast at " + at, clock(false, true, at, true, from), at, at + 30, t -> false, Float.NaN, frame);
        }
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5c_", template = "empty")
    public static void bases_u5c_channel_releases_without_a_step_and_pulses(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (boolean staff : new boolean[] {false, true}) {
            String n = staff ? "staff channel" : "wand channel";
            Clock c = clock(true, staff, 200, true, null);
            c.pulse = 10;
            Third end = run(problems, n, c, 200, 280, t -> t < 240, 240, new Third());
            atRest(problems, n, end);
            // a release the client never saw: the recovery begins where the loss is first seen
            Clock lost = clock(true, staff, 300, true, null);
            Third e2 = run(problems, n + " lost release", lost, 300, 380, t -> t < 330, Float.NaN, new Third());
            atRest(problems, n + " lost release", e2);
        }
        // the pulse shudder: present at a pulse, gone four ticks after it
        Clock with = clock(true, false, 0, true, null);
        with.pulse = 10;
        Clock without = clock(true, false, 0, true, null);
        Third a = new Third(), b = new Third();
        with.eval(a, 30.0F, true, Float.NaN);
        without.eval(b, 30.0F, true, Float.NaN);
        if (Math.abs(a.shudder - b.shudder) < 0.01F) {
            problems.add("no shudder at a pulse: " + a.shudder);
        }
        with.eval(a, 34.0F, true, Float.NaN);
        if (Math.abs(a.shudder) > 1.0E-4F) {
            problems.add("the shudder has not returned after 4 ticks: " + a.shudder);
        }
        // the hold: the stride widens to 1.1, the lean is 5 degrees, the free arm is out
        with.eval(a, 60.0F, true, Float.NaN);
        if (Math.abs(a.stride - 1.1F) > 0.01F || Math.abs(Math.abs(a.lean) - 5.0F) > 0.01F || a.freeZ < 0.29F) {
            problems.add("the channel's hold is off its numbers: stride " + a.stride + " lean " + a.lean + " freeZ " + a.freeZ);
        }
        finish(helper, problems);
    }
}
