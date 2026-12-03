package dev.movingcastle.packtest;

import dev.movingcastle.thaumicbases.client.DualBlend;
import dev.movingcastle.thaumicbases.client.DualBlend.Carry;
import dev.movingcastle.thaumicbases.client.DualBlend.Weights;
import dev.movingcastle.thaumicbases.client.OffhandCastKeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Thaumic Bases U-5 part D: the dual cast's weights ({@link DualBlend}, pure). Every weight moves continuously through the join, the
 * contact, a charged release, the parting, and a graft restarted during a parting (the carry). Batch {@code bases_u5d_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesU5DTests {
    private static final float DT = 0.05F;
    private static final String[] NAMES = {"bracelet", "caster", "body", "light", "dip", "breath", "along", "back3", "camKick"};
    /** The most each may move in DT (their quickest slopes are a few times these). */
    private static final float[] STEP = {0.06F, 0.06F, 0.06F, 0.05F, 0.1F, 0.02F, 0.02F, 0.02F, 0.2F};
    private static final float NEVER = -1000.0F, FAR = Float.MAX_VALUE;

    private BasesU5DTests() {
    }

    private static float[] vals(Weights o) {
        return new float[] {o.bracelet, o.caster, o.body, o.light, o.dip, o.breath, o.along, o.back3, o.camKick};
    }

    private static void check(List<String> problems, String name, Weights a, Weights b, float t) {
        float[] x = vals(a), y = vals(b);
        for (int i = 0; i < x.length; i++) {
            if (Math.abs(x[i] - y[i]) > STEP[i]) {
                problems.add(name + " jumps at " + t + " in " + NAMES[i] + ": " + x[i] + " to " + y[i]);
            }
        }
    }

    private static void finish(GameTestHelper helper, List<String> problems) {
        if (problems.isEmpty()) {
            helper.succeed();
        } else {
            helper.fail(String.join("; ", problems.subList(0, Math.min(8, problems.size()))));
        }
    }

    @GameTest(batch = "bases_u5d_", template = "empty")
    public static void bases_u5d_starts_at_the_hold_and_every_weight_is_continuous(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Weights w = new Weights(), last = new Weights();
        // the first frame: both hands where they were (weight 0), no dip, no breath, no swell
        DualBlend.eval(last, 100.0F, 100.0F, NEVER, FAR, null);
        if (last.bracelet != 0.0F || last.caster != 0.0F || last.body != 0.0F || last.light != 1.0F || last.dip != 0.0F || last.breath != 0.0F) {
            problems.add("the first frame is not the pose that was: " + java.util.Arrays.toString(vals(last)));
        }
        // a plain cast: join, hold, parting
        for (float now = 100.0F + DT; now < 160.0F; now += DT) {
            DualBlend.eval(w, now, 100.0F, NEVER, now < 140.0F ? FAR : 140.0F, null);
            check(problems, "plain", last, w, now);
            copy(last, w);
        }
        if (w.bracelet != 0.0F || w.caster != 0.0F) {
            problems.add("the parting does not end at rest: " + w.bracelet + ", " + w.caster);
        }
        // the hold reaches both weights 1 at the contact tick (look round 2: DUAL_CONTACT, 8; the bracelet hand one tick sooner)
        DualBlend.eval(w, 100.0F + OffhandCastKeys.DUAL_CONTACT, 100.0F, NEVER, FAR, null);
        if (Math.abs(w.bracelet - 1.0F) > 1.0E-4F || Math.abs(w.caster - 1.0F) > 1.0E-4F) {
            problems.add("contact at tick " + OffhandCastKeys.DUAL_CONTACT + " is not both hands in place: " + w.bracelet + ", " + w.caster);
        }
        // a charged release at tick 30, the parting 7 ticks after it (as the graft sets it)
        DualBlend.eval(last, 100.0F, 100.0F, NEVER, FAR, null);
        boolean moved = false;
        for (float now = 100.0F + DT; now < 160.0F; now += DT) {
            DualBlend.eval(w, now, 100.0F, 130.0F, 137.0F, null);
            check(problems, "charged", last, w, now);
            moved |= w.along != 0.0F && w.camKick != 0.0F && w.back3 != 0.0F;
            copy(last, w);
        }
        if (!moved) {
            problems.add("the charged release moves nothing");
        }
        finish(helper, problems);
    }

    @GameTest(batch = "bases_u5d_", template = "empty")
    public static void bases_u5d_restart_during_a_parting_carries_what_was_drawn(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (float at : new float[] {0.5F, 1.0F, 2.0F, 3.5F, 5.0F, 7.0F}) {
            float parted = 140.0F, now0 = parted + at;
            Weights before = new Weights(), fresh = new Weights(), w = new Weights(), last = new Weights();
            DualBlend.eval(before, now0, 100.0F, NEVER, parted, null);
            DualBlend.eval(fresh, now0, 100.0F, NEVER, FAR, null);
            Carry carry = new Carry();
            DualBlend.capture(carry, before, fresh, now0);
            DualBlend.eval(last, now0, 100.0F, NEVER, FAR, carry);
            // the first frame after the restart is the frame that was drawn
            if (Math.abs(last.bracelet - before.bracelet) > 1.0E-4F || Math.abs(last.caster - before.caster) > 1.0E-4F) {
                problems.add("restart at " + at + " does not start from what was drawn: " + last.caster + " vs " + before.caster);
            }
            for (float now = now0 + DT; now < now0 + 20.0F; now += DT) {
                DualBlend.eval(w, now, 100.0F, NEVER, FAR, carry);
                check(problems, "restart at " + at, last, w, now);
                copy(last, w);
            }
            if (Math.abs(w.bracelet - 1.0F) > 1.0E-4F || Math.abs(w.caster - 1.0F) > 1.0E-4F) {
                problems.add("restart at " + at + " does not end held: " + w.bracelet + ", " + w.caster);
            }
        }
        finish(helper, problems);
    }

    private static void copy(Weights to, Weights from) {
        to.bracelet = from.bracelet;
        to.caster = from.caster;
        to.body = from.body;
        to.light = from.light;
        to.dip = from.dip;
        to.breath = from.breath;
        to.along = from.along;
        to.back3 = from.back3;
        to.camKick = from.camKick;
    }
}
