package dev.movingcastle.packtest;

import dev.movingcastle.thaumicbases.client.OffhandCastKeys;
import dev.movingcastle.thaumicbases.client.OffhandCastKeys.Out;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Thaumic Bases U-5 part A: the pure keys, phases and eases of {@link OffhandCastKeys}. Every phase table is continuous at its
 * boundaries; at hold the tip is inside the view and the forearm's cut end outside it; the eases; the development switch is off.
 * Batch {@code bases_u5_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesU5KeysTests {
    private static final float EPS = 1.0E-3F;

    private BasesU5KeysTests() {
    }

    private static void continuity(List<String> problems, String name, Function<Float, Out> frame, float... boundaries) {
        for (float b : boundaries) {
            Out lo = new Out().copyFrom(frame.apply(b - EPS));
            Out hi = frame.apply(b + EPS);
            for (int i = 0; i < 9; i++) {
                if (Math.abs(lo.key[i] - hi.key[i]) > 1.0E-2F) {
                    problems.add(name + " jumps at " + b + " in key[" + i + "]: " + lo.key[i] + " to " + hi.key[i]);
                }
            }
            float[] cl = {lo.camPitch, lo.camRoll, lo.camZoom}, ch = {hi.camPitch, hi.camRoll, hi.camZoom};
            for (int i = 0; i < 3; i++) {
                if (Math.abs(cl[i] - ch[i]) > 1.0E-2F) {
                    problems.add(name + " camera jumps at " + b + " (" + i + "): " + cl[i] + " to " + ch[i]);
                }
            }
        }
    }

    private static void dualJump(List<String> problems, String name, OffhandCastKeys.Dual lo, OffhandCastKeys.Dual hi) {
        float[] a = {lo.bracelet, lo.caster, lo.light, lo.dip, lo.breath, lo.along, lo.back3, lo.camKick};
        float[] b = {hi.bracelet, hi.caster, hi.light, hi.dip, hi.breath, hi.along, hi.back3, hi.camKick};
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(a[i] - b[i]) > 1.0E-2F) {
                problems.add(name + " jumps in value " + i + ": " + a[i] + " to " + b[i]);
            }
        }
    }

    private static Out fp(int kind, float t, float rel, boolean held) {
        Out o = new Out();
        OffhandCastKeys.firstPerson(o, kind, t, rel, Float.NaN, held);
        return o;
    }

    private static boolean inView(float[] p) {
        float z = Math.abs(p[2]);
        return Math.abs(p[0]) < 1.245F * z && Math.abs(p[1]) < 0.70F * z && p[2] < 0;
    }

    private static float dist(float[] p, float x, float y, float z) {
        float dx = p[0] - x, dy = p[1] - y, dz = p[2] - z;
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void tipChecks(List<String> problems, String name, Out o, float factor, float x, float y, float z) {
        float[] tip = new float[3];
        OffhandCastKeys.tip(o.key, factor, tip);
        if (!inView(tip)) {
            problems.add(name + ": the tip is outside the view: " + tip[0] + ", " + tip[1] + ", " + tip[2]);
        }
        if (dist(tip, x, y, z) > 0.03F) {
            problems.add(name + ": the tip " + tip[0] + ", " + tip[1] + ", " + tip[2] + " is not within 0.03 of " + x + ", " + y + ", " + z);
        }
        float ez = Math.abs(o.key[OffhandCastKeys.EZ]);
        boolean outside = Math.abs(o.key[OffhandCastKeys.EX]) >= 1.245F * ez || Math.abs(o.key[OffhandCastKeys.EY]) >= 0.70F * ez;
        if (!outside) {
            problems.add(name + ": the forearm's cut end E is inside the view");
        }
    }

    @GameTest(batch = "bases_u5_", template = "empty")
    public static void bases_u5_keys_continuous(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        continuity(problems, "wand instant", t -> fp(OffhandCastKeys.WAND_INSTANT, t, Float.NaN, false), 2, 4, 5, 9, 12, 19);
        continuity(problems, "staff instant", t -> fp(OffhandCastKeys.STAFF_INSTANT, t, Float.NaN, false), 3, 5, 11, 14, 23);
        continuity(problems, "wand channel in", t -> fp(OffhandCastKeys.WAND_CHANNEL, t, Float.NaN, true), 2, 6);
        // the release at tick 30: before it held, after it the flick (2 ticks) and the recovery (7)
        continuity(problems, "wand channel release", r -> r < 0 ? fp(OffhandCastKeys.WAND_CHANNEL, 30 + r, Float.NaN, true)
                : fp(OffhandCastKeys.WAND_CHANNEL, 30 + r, r, false), 0, 2, 9);
        continuity(problems, "staff channel in", t -> fp(OffhandCastKeys.STAFF_CHANNEL, t, Float.NaN, true), 3, 5, 11);
        continuity(problems, "staff channel release", r -> r < 0 ? fp(OffhandCastKeys.STAFF_CHANNEL, 60 + r, Float.NaN, true)
                : fp(OffhandCastKeys.STAFF_CHANNEL, 60 + r, r, false), 0, 9);
        // the charged release: the charge ends at K1, then the release with the doubled kick
        continuity(problems, "charged release", r -> {
            Out o = new Out();
            if (r < 0) {
                OffhandCastKeys.charge(o, 1.0F);
            } else {
                OffhandCastKeys.releaseFrom(o, OffhandCastKeys.WAND_INSTANT, OffhandCastKeys.K1, r, 2.0F);
            }
            return o;
        }, 0, 2, 3, 7, 10, 17);
        // a second cast from the middle of the settle: starts on the current frame, then the same boundaries
        Out mid = fp(OffhandCastKeys.WAND_INSTANT, 6.5F, Float.NaN, false);
        float[] from = mid.key.clone();
        continuity(problems, "restart", r -> {
            Out o = new Out();
            OffhandCastKeys.releaseFrom(o, OffhandCastKeys.WAND_INSTANT, from, r, 1.0F);
            return o;
        }, 2, 3, 7, 10);
        Out start = new Out();
        OffhandCastKeys.releaseFrom(start, OffhandCastKeys.WAND_INSTANT, from, 0.0F, 1.0F);
        for (int i = 0; i < 9; i++) {
            if (Math.abs(start.key[i] - from[i]) > 1.0E-3F) {
                problems.add("a restart does not begin on the current frame at key[" + i + "]");
            }
        }
        TestSupport.done(helper, problems);
    }

    @GameTest(batch = "bases_u5_", template = "empty")
    public static void bases_u5_tip_in_view_at_hold(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        float w = OffhandCastKeys.TUNE[OffhandCastKeys.T_WAND_LEN], s = OffhandCastKeys.TUNE[OffhandCastKeys.T_STAFF_LEN];
        // look round 5 (own view on the corner frame): the wand's hold tip is the picture constant low and left of the crosshair;
        // the staff's is round 3's
        tipChecks(problems, "K3 (instant hold)", fp(OffhandCastKeys.WAND_INSTANT, 10.5F, Float.NaN, false), w, -0.566F, -0.336F, -1.706F);
        tipChecks(problems, "K3 (channel start of hold)", fp(OffhandCastKeys.WAND_CHANNEL, 6.0F, Float.NaN, true), w, -0.566F, -0.336F, -1.706F);
        tipChecks(problems, "S3 (instant hold)", fp(OffhandCastKeys.STAFF_INSTANT, 12.5F, Float.NaN, false), s, -0.30F, 0.21F, -1.50F);
        tipChecks(problems, "S3 (channel, breathing)", fp(OffhandCastKeys.STAFF_CHANNEL, 11.0F + 12.5F, Float.NaN, true), s, -0.30F, 0.21F, -1.50F);
        // the held channel breathes but the tip stays in view all along one period
        for (float t = 6.0F; t < 50.0F; t += 1.0F) {
            Out o = fp(OffhandCastKeys.WAND_CHANNEL, t, Float.NaN, true);
            float[] tip = new float[3];
            OffhandCastKeys.tip(o.key, w, tip);
            if (!inView(tip)) {
                problems.add("the breathing wand's tip leaves the view at " + t);
            }
        }
        // the carry key is the consult's (section 4's opening): G (-0.56, -0.52, -0.72), A upright, no arm; its elbow point is look
        // round 5's (-0.704, -0.875, -0.375: the stub's own length under the grip, on K1's line)
        float[] k0 = OffhandCastKeys.K0;
        if (Math.abs(k0[0] + 0.56F) > 1e-4F || Math.abs(k0[1] + 0.52F) > 1e-4F || Math.abs(k0[2] + 0.72F) > 1e-4F
                || Math.abs(k0[4] - 1.0F) > 1e-4F || Math.abs(k0[7] + 0.875F) > 1e-4F || Math.abs(k0[9] - 0.4F) > 1e-4F || k0[10] != 0.0F) {
            problems.add("K0 is not the consult's carry key");
        }
        TestSupport.done(helper, problems);
    }

    @GameTest(batch = "bases_u5_", template = "empty")
    public static void bases_u5_eases_and_switch(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        List<Function<Float, Float>> eases = List.of(OffhandCastKeys::out3, OffhandCastKeys::smooth, OffhandCastKeys::in2, OffhandCastKeys::back);
        String[] names = {"out3", "smooth", "in2", "back"};
        for (int i = 0; i < eases.size(); i++) {
            if (Math.abs(eases.get(i).apply(0.0F)) > 1.0E-6F) {
                problems.add(names[i] + "(0) is not 0");
            }
            if (Math.abs(eases.get(i).apply(1.0F) - 1.0F) > 1.0E-6F) {
                problems.add(names[i] + "(1) is not 1");
            }
        }
        float peak = 0.0F;
        for (int i = 0; i <= 1000; i++) {
            peak = Math.max(peak, OffhandCastKeys.back(i / 1000.0F));
        }
        if (peak < 1.05F || peak > 1.10F) {
            problems.add("back peaks at " + peak + ", not between 1.05 and 1.10");
        }
        if (OffhandCastKeys.legacy()) {
            problems.add("legacy() is true in the test run");
        }
        TestSupport.done(helper, problems);
    }

    @GameTest(batch = "bases_u5_", template = "empty")
    public static void bases_u5_third_person_and_dual(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        OffhandCastKeys.Third a = new OffhandCastKeys.Third(), b = new OffhandCastKeys.Third();
        float[] wand = {2, 4, 9, 12, 14, 17, 19};
        for (float t : wand) {
            OffhandCastKeys.wandInstant(a, t - EPS);
            OffhandCastKeys.wandInstant(b, t + EPS);
            third(problems, "wand instant at " + t, a, b);
        }
        float[] staff = {3, 5, 11, 14, 17, 18, 19, 22, 23};
        for (float t : staff) {
            OffhandCastKeys.staffInstant(a, t - EPS);
            OffhandCastKeys.staffInstant(b, t + EPS);
            third(problems, "staff instant at " + t, a, b);
        }
        float[] chan = {0, 2, 5, 7};
        for (float r : chan) {
            OffhandCastKeys.wandChannel(a, 40 + r - EPS, r - EPS, Float.NaN, r - EPS < 0);
            OffhandCastKeys.wandChannel(b, 40 + r + EPS, r + EPS, Float.NaN, false);
            third(problems, "wand channel release at " + r, a, b);
        }
        OffhandCastKeys.wandChannel(a, 6.0F - EPS, Float.NaN, Float.NaN, true);
        OffhandCastKeys.wandChannel(b, 6.0F + EPS, Float.NaN, Float.NaN, true);
        third(problems, "wand channel in", a, b);
        OffhandCastKeys.Dual d = new OffhandCastKeys.Dual();
        // look round 2 (kept by round 5): the join is DUAL_CONTACT ticks (8), the light back at 1 five ticks after it
        float contact = OffhandCastKeys.DUAL_CONTACT;
        if (contact != 8.0F || OffhandCastKeys.DUAL_DIP_TICKS != 6.0F) {
            problems.add("dual: the join is not 8 ticks with a 6 tick dip: " + contact + ", " + OffhandCastKeys.DUAL_DIP_TICKS);
        }
        OffhandCastKeys.dual(d, contact, Float.NaN, Float.NaN);
        if (Math.abs(d.light - 1.3F) > 1.0E-3F || d.bracelet < 0.999F || d.caster < 0.999F) {
            problems.add("dual: at contact (tick " + contact + ") the light is " + d.light + ", bracelet " + d.bracelet + ", caster " + d.caster);
        }
        OffhandCastKeys.dual(d, contact + 5.0F, Float.NaN, Float.NaN);
        if (Math.abs(d.light - 1.0F) > 1.0E-3F) {
            problems.add("dual: the light does not shrink to 1 five ticks after contact");
        }
        // the join (user: "jumps into the transition instead of being smooth like the ukulele"): every dual value is continuous
        // at every boundary of 4.4, from the cast's first tick (both hands at their own hold) through contact, charge and parting
        OffhandCastKeys.Dual lo = new OffhandCastKeys.Dual(), hi = new OffhandCastKeys.Dual();
        for (float bd : new float[] {0, 1, 5, 7, 8, 13, 14, 18}) {
            OffhandCastKeys.dual(lo, bd - EPS, Float.NaN, Float.NaN);
            OffhandCastKeys.dual(hi, bd + EPS, Float.NaN, Float.NaN);
            dualJump(problems, "dual join at " + bd, lo, hi);
        }
        for (float bd : new float[] {0, 2, 4, 10}) {
            OffhandCastKeys.dual(lo, 30, bd - EPS, Float.NaN);
            OffhandCastKeys.dual(hi, 30, bd + EPS, Float.NaN);
            dualJump(problems, "dual charged release at " + bd, lo, hi);
        }
        for (float bd : new float[] {0, 2, 5, 8}) {
            OffhandCastKeys.dual(lo, 30, Float.NaN, bd - EPS);
            OffhandCastKeys.dual(hi, 30, Float.NaN, bd + EPS);
            dualJump(problems, "dual parting at " + bd, lo, hi);
        }
        OffhandCastKeys.dual(lo, 0.0F, Float.NaN, Float.NaN);
        if (lo.bracelet > 1.0E-4F || lo.caster > 1.0E-4F || Math.abs(lo.light - 1.0F) > 1.0E-4F) {
            problems.add("dual: the cast does not start from both hands' own hold");
        }
        OffhandCastKeys.dual(d, 20.0F, Float.NaN, 8.0F);
        if (d.caster > 1.0E-3F || d.bracelet > 1.0E-3F) {
            problems.add("dual: both hands are not gone 8 ticks into the parting");
        }
        TestSupport.done(helper, problems);
    }

    private static void third(List<String> problems, String name, OffhandCastKeys.Third a, OffhandCastKeys.Third b) {
        float[][] pairs = {{a.arm, b.arm}, {a.draw, b.draw}, {a.wandAbove, b.wandAbove}, {a.turn, b.turn}, {a.stride, b.stride},
                {a.rear, b.rear}, {a.lean, b.lean}, {a.freeX, b.freeX}, {a.freeZ, b.freeZ}, {a.overshoot, b.overshoot},
                {a.kick, b.kick}, {a.flick, b.flick}, {a.sway, b.sway}, {a.staffHandX, b.staffHandX}, {a.staffTilt, b.staffTilt},
                {a.staffLift, b.staffLift}};
        for (int i = 0; i < pairs.length; i++) {
            if (Math.abs(pairs[i][0] - pairs[i][1]) > 0.05F) {
                problems.add(name + ": field " + i + " jumps " + pairs[i][0] + " to " + pairs[i][1]);
            }
        }
    }
}
