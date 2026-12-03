package dev.movingcastle.packtest;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

/** Thaumic Bases 0.16.0 part P2a: the cast key through an off-hand wand (instant spells). Batch {@code bases_u4_}. */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesU4Tests {
    private static final String TT = "thaumaturge";

    private BasesU4Tests() {
    }

    private static void expect(List<String> problems, boolean ok, String what) {
        if (!ok) {
            problems.add(what);
        }
    }

    private static SpellNode node(String part, SpellNode... children) {
        return new SpellNode(ResourceKey.create(SpellPart.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(TT, part)),
                Optional.<ResourceKey<IAspect>>empty(), new LinkedHashMap<>(), List.of(children));
    }

    private static ItemStack focus(net.minecraft.world.item.Item item, SpellNode... children) {
        ItemStack focus = new ItemStack(item);
        Spells.setSpell(focus, new Spell(CastStyle.INSTANT, new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(), List.of(children))));
        return focus;
    }

    private static ItemStack frostBolt(net.minecraft.world.item.Item item) {
        return focus(item, node("bolt", node("frost")));
    }

    /** A wand spell far deeper and dearer than its small tier: twelve nested bolts. */
    private static ItemStack deepBolts(net.minecraft.world.item.Item item) {
        SpellNode chain = node("bolt", node("frost"));
        for (int i = 0; i < 11; i++) {
            chain = node("bolt", chain);
        }
        return focus(item, chain);
    }

    private static ItemStack fireProjectile(net.minecraft.world.item.Item item) {
        return focus(item, node("projectile", node("fire")));
    }

    private static ItemStack wandWith(ItemStack focus) {
        ItemStack wand = TestSupport.fullWand();
        ((FocusCaster) wand.getItem()).socketFocus(wand, focus);
        return wand;
    }

    private static ItemStack bracelet(String kind, ItemStack focus) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicbases", kind + "_bracelet")));
        WandVisHelper.fill(stack);
        ((CastingBracelet) stack.getItem()).socketFocus(stack, focus);
        return stack;
    }

    private static ServerPlayer player(GameTestHelper helper, String prefix) {
        ServerPlayer p = TestSupport.player(helper, prefix);
        Vec3 at = helper.absoluteVec(new Vec3(1.5D, 2.0D, 1.5D));
        p.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        p.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
        TestSupport.grantResearch(p);
        TestSupport.grantAspects(p, 100);
        return p;
    }

    private static void wear(ServerPlayer player, ItemStack bracelet) {
        CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.getStacksHandler("bracelet"))
                .orElseThrow(() -> new GameTestAssertException("players have no Curios bracelet slot"))
                .getStacks().setStackInSlot(0, bracelet);
    }

    private static int totalVis(ItemStack stack) {
        int sum = 0;
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            sum += WandVisHelper.getVis(stack, primal);
        }
        return sum;
    }

    private static void setAllVis(ItemStack stack, int centivis) {
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            WandVisHelper.storeVis(stack, primal, centivis);
        }
    }

    private static final class Watch {
        final List<Spell> cast = new ArrayList<>();
        private final Consumer<SpellCastEvent.Post> onPost;

        Watch(ServerPlayer player) {
            this.onPost = e -> {
                if (e.caster() == player) {
                    cast.add(e.spell());
                }
            };
            NeoForge.EVENT_BUS.addListener(this.onPost);
        }

        void close() {
            NeoForge.EVENT_BUS.unregister(this.onPost);
        }
    }

    private static boolean has(SpellNode node, String part) {
        if (node.part().location().getPath().equals(part)) {
            return true;
        }
        for (SpellNode child : node.children()) {
            if (has(child, part)) {
                return true;
            }
        }
        return false;
    }

    private static int amplifyLevel(SpellNode node) {
        if (node.part().location().getPath().equals("amplify")) {
            return node.settings().getOrDefault("level", 1);
        }
        for (SpellNode child : node.children()) {
            int level = amplifyLevel(child);
            if (level > 0) {
                return level;
            }
        }
        return 0;
    }

    /** OH10: no bracelet: V casts the off-hand wand at the host's price; V's cooldown is set, the host's is not. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_wand_alone(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4a");
        ItemStack wand = wandWith(fireProjectile(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        int before = totalVis(wand);
        Watch watch = new Watch(p);
        try {
            BraceletApi.press(p);
        } finally {
            watch.close();
        }
        expect(problems, totalVis(p.getOffhandItem()) < before, "the wand lost no vis");
        expect(problems, BraceletApi.cooldown(p) > 0, "V's cooldown was not set");
        expect(problems, p.getData(TTAttachments.CASTER_COOLDOWN) == 0L, "the host's cooldown changed");
        expect(problems, watch.cast.size() == 1, "expected one cast, saw " + watch.cast.size());
        expect(problems, BraceletApi.offhandWand(p) == p.getOffhandItem(), "the API did not name the off-hand wand");
        TestSupport.done(helper, problems);
    }

    private static void graftCase(List<String> problems, GameTestHelper helper, String prefix, String kind, int level) {
        ServerPlayer p = player(helper, prefix);
        ItemStack wand = wandWith(frostBolt(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack worn = bracelet(kind, fireProjectile(TTItems.FOCUS_3.get()));
        wear(p, worn);
        int wandBefore = totalVis(wand);
        int braceletBefore = totalVis(worn);
        Watch watch = new Watch(p);
        try {
            BraceletApi.press(p);
        } finally {
            watch.close();
        }
        expect(problems, watch.cast.size() == 1, kind + ": expected one cast, saw " + watch.cast.size());
        if (!watch.cast.isEmpty()) {
            SpellNode root = watch.cast.get(0).root();
            expect(problems, has(root, "bolt") && !has(root, "projectile"), kind + ": the wand's delivery (bolt) was not kept");
            expect(problems, has(root, "fire") && !has(root, "frost"), kind + ": the bracelet's effect (fire) was not grafted in");
            expect(problems, amplifyLevel(root) == level, kind + ": Amplify level " + amplifyLevel(root) + ", expected " + level);
        }
        expect(problems, totalVis(worn) < braceletBefore, kind + ": the bracelet paid nothing");
        expect(problems, totalVis(p.getOffhandItem()) == wandBefore, kind + ": the wand paid though the bracelet held enough");
        expect(problems, BraceletApi.cooldown(p) > 0, kind + ": V's cooldown was not set");
    }

    /** OH2, OH5, OH6, OH3/OH7: the wand's delivery, the bracelet's effect, Amplify at the rarity's level (iron COMMON 1, void UNCOMMON 2). */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_graft_and_amplify(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        graftCase(problems, helper, "u4g1", "iron", 1);
        graftCase(problems, helper, "u4g2", "void", 2);
        TestSupport.done(helper, problems);
    }

    /** OH6: bracelet first; the wand pays only the rest; with both short nothing is spent and nothing is cast. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_pay_order(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // nearly empty bracelet: it empties as far as it holds, the wand pays the rest
        ServerPlayer p = player(helper, "u4p1");
        ItemStack wand = wandWith(frostBolt(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack worn = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
        setAllVis(worn, 1);
        wear(p, worn);
        int wandBefore = totalVis(wand);
        Watch watch = new Watch(p);
        try {
            BraceletApi.press(p);
        } finally {
            watch.close();
        }
        expect(problems, watch.cast.size() == 1, "nearly empty bracelet: expected one cast, saw " + watch.cast.size());
        expect(problems, totalVis(p.getOffhandItem()) < wandBefore, "nearly empty bracelet: the wand paid nothing");
        expect(problems, totalVis(worn) < 5, "nearly empty bracelet: it was not emptied first, " + totalVis(worn));
        // both short
        ServerPlayer q = player(helper, "u4p2");
        ItemStack wand2 = wandWith(frostBolt(TTItems.FOCUS_3.get()));
        setAllVis(wand2, 1);
        q.setItemInHand(InteractionHand.OFF_HAND, wand2);
        ItemStack worn2 = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
        setAllVis(worn2, 1);
        wear(q, worn2);
        int w2 = totalVis(wand2);
        int b2 = totalVis(worn2);
        Watch watch2 = new Watch(q);
        try {
            BraceletApi.press(q);
        } finally {
            watch2.close();
        }
        expect(problems, watch2.cast.isEmpty(), "both short: something was cast");
        expect(problems, totalVis(q.getOffhandItem()) == w2 && totalVis(worn2) == b2, "both short: vis was spent");
        expect(problems, BraceletApi.cooldown(q) == 0, "both short: V's cooldown was set");
        TestSupport.done(helper, problems);
    }

    /**
     * The host's order (SpellCasting.cast): Pre, then the payment. A Pre that a gate cancels (Concilium's RingGate, AegisCover, Riposte,
     * Bash) leaves the off-hand graft's vis where it was and sets no cooldown (chief's triage, 2026-12-01: it was paid before Pre).
     */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_cancelled_pre_spends_nothing(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4cp");
        ItemStack wand = wandWith(frostBolt(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack worn = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
        wear(p, worn);
        int wandBefore = totalVis(wand);
        int braceletBefore = totalVis(worn);
        Consumer<SpellCastEvent.Pre> cancel = e -> {
            if (e.caster() == p) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(cancel);
        Watch watch = new Watch(p);
        try {
            BraceletApi.press(p);
        } finally {
            NeoForge.EVENT_BUS.unregister(cancel);
            watch.close();
        }
        expect(problems, watch.cast.isEmpty(), "a cancelled Pre still cast " + watch.cast.size());
        expect(problems, totalVis(worn) == braceletBefore, "the bracelet paid " + (braceletBefore - totalVis(worn)) + " for a cancelled Pre");
        expect(problems, totalVis(p.getOffhandItem()) == wandBefore, "the wand paid " + (wandBefore - totalVis(p.getOffhandItem())) + " for a cancelled Pre");
        expect(problems, BraceletApi.cooldown(p) == 0, "a cancelled Pre set V's cooldown");
        TestSupport.done(helper, problems);
    }

    /** A graft over the two foci's complexity is refused with nothing spent. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_too_complex_refused(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4c");
        ItemStack wand = wandWith(deepBolts(TTItems.FOCUS_1.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack worn = bracelet("void", fireProjectile(TTItems.FOCUS_1.get()));
        wear(p, worn);
        var reg = p.level().registryAccess();
        Spell graft = dev.movingcastle.thaumicbases.api.bracelet.BraceletGraft.build(
                Spells.spellOf(deepBolts(TTItems.FOCUS_1.get())), Spells.spellOf(fireProjectile(TTItems.FOCUS_1.get())), reg);
        expect(problems, graft != null, "precondition: no graft");
        int w = totalVis(wand);
        int b = totalVis(worn);
        Watch watch = new Watch(p);
        try {
            BraceletApi.press(p);
        } finally {
            watch.close();
        }
        // The two FOCUS_1 foci hold more than their tier: the plan's limit (the foci's complexity sum) must refuse or, if the host tier allows
        // it, the cast happens; the precondition below makes the test say which.
        var summary = Spells.analyze(graft, null, reg, p);
        int limit = Spells.tierOf(fireProjectile(TTItems.FOCUS_1.get())).map(t -> t.complexity()).orElse(0) * 2;
        var wandTier = Spells.tierOf(fireProjectile(TTItems.FOCUS_1.get())).orElse(null);
        boolean over = summary.complexity() > limit || summary.depth() > Spells.tierOf(fireProjectile(TTItems.FOCUS_1.get())).map(t -> t.depth()).orElse(0);
        expect(problems, over, "precondition: the graft (" + summary.complexity() + ") is not over the limit " + limit);
        if (over) {
            expect(problems, watch.cast.isEmpty(), "a too complex graft was cast");
            expect(problems, totalVis(p.getOffhandItem()) == w && totalVis(worn) == b, "a refused plan spent vis");
            expect(problems, BraceletApi.cooldown(p) == 0, "a refused plan set V's cooldown");
        }
        TestSupport.done(helper, problems);
    }

    /** OH9: right-click casts nothing from an off-hand wand with a focus (the use is cancelled with PASS); sneaking leaves it to the host. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_right_click(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4r");
        p.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
        PlayerInteractEvent.RightClickItem plain = new PlayerInteractEvent.RightClickItem(p, InteractionHand.OFF_HAND);
        NeoForge.EVENT_BUS.post(plain);
        expect(problems, plain.isCanceled(), "right-click with the off-hand wand was not cancelled");
        expect(problems, plain.getCancellationResult() == net.minecraft.world.InteractionResult.PASS, "the cancellation result is not PASS");
        p.setShiftKeyDown(true);
        PlayerInteractEvent.RightClickItem sneak = new PlayerInteractEvent.RightClickItem(p, InteractionHand.OFF_HAND);
        NeoForge.EVENT_BUS.post(sneak);
        expect(problems, !sneak.isCanceled(), "sneaking right-click was cancelled");
        p.setShiftKeyDown(false);
        p.setItemInHand(InteractionHand.MAIN_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
        PlayerInteractEvent.RightClickItem main = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        NeoForge.EVENT_BUS.post(main);
        expect(problems, !main.isCanceled(), "a main-hand right-click was cancelled");
        TestSupport.done(helper, problems);
    }

    // ------------------------------------------------------------------ P2b: held styles (channel and charged)

    private static ItemStack styled(net.minecraft.world.item.Item item, CastStyle style, SpellNode... children) {
        ItemStack focus = new ItemStack(item);
        Spells.setSpell(focus, new Spell(style, new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(), List.of(children))));
        return focus;
    }

    private static ItemStack channelFocus(net.minecraft.world.item.Item item) {
        return styled(item, CastStyle.CHANNELED, node("bolt", node("frost")));
    }

    private static ItemStack chargeFocus(net.minecraft.world.item.Item item) {
        return styled(item, CastStyle.CHARGED, node("bolt", node("frost")));
    }

    /** Fires the press now, one server tick event per game tick for {@code ticks} ticks, then the release, then {@code after}. */
    private static void hold(GameTestHelper helper, ServerPlayer p, int ticks, Runnable duringTick, Runnable afterRelease) {
        Ticker ticker = TICKERS.get(helper);
        if (ticker == null) {
            throw new IllegalStateException("hold(...) needs Ticker.of(helper) at the start of the test");
        }
        BraceletApi.press(p);
        for (int i = 1; i <= ticks; i++) {
            ticker.after(i, () -> {
                dev.movingcastle.thaumicbases.bracelet.BraceletCasting.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
                duringTick.run();
            });
        }
        ticker.after(ticks + 1, () -> {
            BraceletApi.release(p);
            afterRelease.run();
        });
    }

    private static final java.util.Map<GameTestHelper, Ticker> TICKERS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * One test's own task queue, run once per test tick. Vanilla keeps {@code runAfterDelay} tasks in a hash map that it walks while
     * running them; a task that schedules many more (a hold started from another hold's release) can make the map rehash mid-walk
     * and run a task twice (seen 2026-12-01 as a flaky {@code bases_u4_charged}). Here new tasks go into this list instead. Register
     * with {@link #of} in the test body, before any task runs.
     */
    private static final class Ticker implements Runnable {
        private final GameTestHelper helper;
        private final List<Object[]> tasks = new ArrayList<>();

        private Ticker(GameTestHelper helper) {
            this.helper = helper;
        }

        static Ticker of(GameTestHelper helper) {
            Ticker ticker = new Ticker(helper);
            TICKERS.put(helper, ticker);
            helper.onEachTick(ticker);
            return ticker;
        }

        void after(long delay, Runnable task) {
            tasks.add(new Object[] {helper.getTick() + delay, task});
        }

        @Override
        public void run() {
            long now = helper.getTick();
            List<Runnable> due = new ArrayList<>();
            tasks.removeIf(task -> {
                if ((Long) task[0] <= now) {
                    due.add((Runnable) task[1]);
                    return true;
                }
                return false;
            });
            due.forEach(Runnable::run);
        }
    }

    private static final class Ended {
        final List<Integer> used = new ArrayList<>();
        final Consumer<dev.movingcastle.thaumicbases.api.bracelet.BraceletChannelEndedEvent> listener;

        Ended(ServerPlayer player) {
            this.listener = e -> {
                if (e.player() == player) {
                    used.add(e.ticksUsed());
                }
            };
            NeoForge.EVENT_BUS.addListener(this.listener);
        }

        void close() {
            NeoForge.EVENT_BUS.unregister(this.listener);
        }
    }

    /** OH4, OH10: no bracelet, a channelled wand spell pulses while V is held, at the host's price; the release ends it once and sets no cooldown. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 200)
    public static void bases_u4_channel_alone(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4h1");
        ItemStack wand = wandWith(channelFocus(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        int before = totalVis(wand);
        Watch watch = new Watch(p);
        Ended ended = new Ended(p);
        BraceletApi.press(p);
        expect(problems, BraceletApi.vChannelling(p), "vChannelling is false while the off-hand wand holds");
        expect(problems, totalVis(wand) == before && watch.cast.isEmpty(), "the press itself spent or cast");
        BraceletApi.release(p);   // reset: a fresh hold below
        ended.used.clear();
        watch.cast.clear();
        p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
        hold(helper, p, 30, () -> { }, () -> {
            watch.close();
            ended.close();
            expect(problems, !BraceletApi.vChannelling(p), "vChannelling stayed true after the release");
            expect(problems, !watch.cast.isEmpty(), "no pulse was cast");
            expect(problems, totalVis(p.getOffhandItem()) < before, "the wand lost no vis");
            expect(problems, ended.used.size() == 1, "the ended event fired " + ended.used.size() + " times");
            // a channel's release sets no cooldown, as the host's and the bracelet's own V channel (chief's triage, 2026-12-01)
            expect(problems, BraceletApi.cooldown(p) == 0, "a channel release set V's cooldown " + BraceletApi.cooldown(p));
            expect(problems, p.getData(TTAttachments.CASTER_COOLDOWN) == 0L, "the host's cooldown changed");
            TestSupport.done(helper, problems);
        });
    }

    /** OH4, OH6: a grafted channel: the bracelet pays each pulse first; a hold nobody can pay casts nothing and spends nothing. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 200)
    public static void bases_u4_channel_graft(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4h2");
        ItemStack wand = wandWith(channelFocus(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack worn = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
        wear(p, worn);
        int wandBefore = totalVis(wand);
        int braceletBefore = totalVis(worn);
        Watch watch = new Watch(p);
        // second player: both stores nearly empty
        ServerPlayer q = player(helper, "u4h3");
        ItemStack wand2 = wandWith(channelFocus(TTItems.FOCUS_3.get()));
        setAllVis(wand2, 1);
        q.setItemInHand(InteractionHand.OFF_HAND, wand2);
        ItemStack worn2 = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
        setAllVis(worn2, 1);
        wear(q, worn2);
        int w2 = totalVis(wand2);
        int b2 = totalVis(worn2);
        Watch watch2 = new Watch(q);
        Ended ended2 = new Ended(q);
        hold(helper, q, 30, () -> { }, () -> {
            watch2.close();
            ended2.close();
            expect(problems, watch2.cast.isEmpty(), "an unpayable channel cast " + watch2.cast.size() + " pulses");
            expect(problems, totalVis(q.getOffhandItem()) == w2 && totalVis(worn2) == b2, "an unpayable channel spent vis");
            expect(problems, ended2.used.size() == 1, "the unpayable hold's ended event fired " + ended2.used.size() + " times");
        });
        hold(helper, p, 30, () -> { }, () -> {
            watch.close();
            expect(problems, !watch.cast.isEmpty(), "no grafted pulse was cast");
            if (!watch.cast.isEmpty()) {
                SpellNode root = watch.cast.get(0).root();
                expect(problems, has(root, "fire") && has(root, "bolt") && amplifyLevel(root) == 2, "the graft's shape is wrong");
            }
            expect(problems, totalVis(worn) < braceletBefore, "the bracelet paid nothing");
            expect(problems, totalVis(p.getOffhandItem()) == wandBefore, "the wand paid though the bracelet held enough");
            expect(problems, BraceletApi.cooldown(p) == 0, "a grafted channel release set V's cooldown " + BraceletApi.cooldown(p));
            TestSupport.done(helper, problems);
        });
    }

    private static float firstPower(List<Float> powers) {
        return powers.isEmpty() ? -1.0F : powers.get(0);
    }

    /** OH4: a charged wand spell, alone or grafted: nothing on the press; the release fires once, stronger for a longer hold. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 300)
    public static void bases_u4_charged(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4h4");
        ItemStack wand = wandWith(chargeFocus(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        int chargeTicks = Spells.analyze(Spells.spellOf(chargeFocus(TTItems.FOCUS_3.get())), null, p.level().registryAccess(), p).chargeTicks();
        int shortHold = Math.max(2, (int) Math.ceil(chargeTicks * 0.4));
        int longHold = chargeTicks * 2;
        List<Float> powers = new ArrayList<>();
        Consumer<SpellCastEvent.Pre> pre = e -> {
            if (e.caster() == p) {
                powers.add(e.power());
            }
        };
        NeoForge.EVENT_BUS.addListener(pre);
        Watch watch = new Watch(p);
        int before = totalVis(wand);
        hold(helper, p, shortHold, () -> {
            if (!watch.cast.isEmpty() || totalVis(p.getOffhandItem()) != before) {
                problems.add("the charge fired or spent before the release");
            }
        }, () -> {
            expect(problems, watch.cast.size() == 1, "alone: the short hold fired " + watch.cast.size() + " times");
            expect(problems, totalVis(p.getOffhandItem()) < before, "alone: the release spent nothing");
            expect(problems, BraceletApi.cooldown(p) > 0, "alone: V's cooldown was not set");
            p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
            float shortPower = firstPower(powers);
            powers.clear();
            hold(helper, p, longHold, () -> { }, () -> {
                expect(problems, watch.cast.size() == 2, "alone: after the long hold " + watch.cast.size() + " casts in all");
                expect(problems, firstPower(powers) > shortPower, "alone: power did not grow with the hold (" + shortPower + " then " + firstPower(powers) + ")");
                // graft
                p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
                ItemStack worn = bracelet("void", fireProjectile(TTItems.FOCUS_3.get()));
                wear(p, worn);
                int braceletBefore = totalVis(worn);
                int wandBefore = totalVis(p.getOffhandItem());
                watch.cast.clear();
                powers.clear();
                hold(helper, p, shortHold, () -> { }, () -> {
                    expect(problems, watch.cast.size() == 1, "graft: the short hold fired " + watch.cast.size() + " times");
                    expect(problems, totalVis(worn) < braceletBefore, "graft: the bracelet paid nothing");
                    expect(problems, totalVis(p.getOffhandItem()) == wandBefore, "graft: the wand paid though the bracelet held enough");
                    float graftShort = firstPower(powers);
                    powers.clear();
                    p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
                    hold(helper, p, longHold, () -> { }, () -> {
                        expect(problems, firstPower(powers) > graftShort, "graft: power did not grow with the hold");
                        // too short a hold fires nothing
                        watch.cast.clear();
                        p.setData(TBAttachments.BRACELET_COOLDOWN, 0L);
                        hold(helper, p, 1, () -> { }, () -> {
                            watch.close();
                            NeoForge.EVENT_BUS.unregister(pre);
                            expect(problems, watch.cast.isEmpty(), "a hold below the minimum charge fired");
                            TestSupport.done(helper, problems);
                        });
                    });
                });
            });
        });
    }

    /** Cancel: the off-hand item swapped mid-hold ends the hold; nothing more is spent. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 200)
    public static void bases_u4_cancel_on_swap(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4h5");
        ItemStack wand = wandWith(channelFocus(TTItems.FOCUS_3.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        Watch watch = new Watch(p);
        BraceletApi.press(p);
        expect(problems, BraceletApi.vChannelling(p), "the hold did not start");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
        dev.movingcastle.thaumicbases.bracelet.BraceletCasting.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        expect(problems, !BraceletApi.vChannelling(p), "the hold survived the swap");
        int spent = totalVis(wand);
        helper.runAfterDelay(30, () -> {
            dev.movingcastle.thaumicbases.bracelet.BraceletCasting.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
            watch.close();
            expect(problems, watch.cast.isEmpty() && totalVis(wand) == spent, "something was cast or spent after the swap");
            TestSupport.done(helper, problems);
        });
    }

    // ------------------------------------------------------------------ P4: fx contract, volley, node exemption, vSpell, marker

    private static List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> mine(
            List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> all, ServerPlayer p) {
        List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> out = new ArrayList<>();
        for (var payload : all) {
            if (payload.entityId() == p.getId()) {
                out.add(payload);
            }
        }
        return out;
    }

    private static void fxShape(List<String> problems, String label, List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> got,
                                byte... modes) {
        expect(problems, got.size() >= modes.length, label + ": expected at least " + modes.length + " payloads, got " + got.size());
        for (int i = 0; i < Math.min(modes.length, got.size()); i++) {
            expect(problems, got.get(i).mode() == modes[i], label + ": payload " + i + " has mode " + got.get(i).mode() + ", wanted " + modes[i]);
        }
        for (var payload : got) {
            expect(problems, payload.offhandWand() && !payload.mainHand(), label + ": a payload of mode " + payload.mode() + " is not offhandWand and not mainHand");
        }
    }

    /** The fx payloads of an off-hand wand cast carry offhandWand (and not mainHand), in order: PREPARE first. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 200)
    public static void bases_u4_fx_offhand_flag(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> all = new ArrayList<>();
        dev.movingcastle.thaumicbases.bracelet.BraceletCasting.fxSpy = all::add;
        ServerPlayer c = null;
        try {
            ServerPlayer a = player(helper, "u4f1");
            a.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
            BraceletApi.press(a);
            fxShape(problems, "alone instant", mine(all, a), dev.movingcastle.thaumicbases.network.BraceletFxPayload.PREPARE,
                    dev.movingcastle.thaumicbases.network.BraceletFxPayload.BURST);
            ServerPlayer b = player(helper, "u4f2");
            b.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
            ItemStack worn = bracelet("void", frostBolt(TTItems.FOCUS_3.get()));
            wear(b, worn);
            BraceletApi.press(b);
            List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> got = mine(all, b);
            fxShape(problems, "graft instant", got, dev.movingcastle.thaumicbases.network.BraceletFxPayload.PREPARE,
                    dev.movingcastle.thaumicbases.network.BraceletFxPayload.BURST);
            int want = com.leclowndu93150.thaumaturge.content.spell.item.FocusItems.color(
                    ((CastingBracelet) worn.getItem()).socketedFocus(worn), b.registryAccess());
            for (var payload : got) {
                expect(problems, payload.color() == want, "graft instant: colour " + Integer.toHexString(payload.color()) + " is not the bracelet focus's " + Integer.toHexString(want));
            }
            c = player(helper, "u4f3");
            c.setItemInHand(InteractionHand.OFF_HAND, wandWith(channelFocus(TTItems.FOCUS_3.get())));
        } catch (RuntimeException e) {
            dev.movingcastle.thaumicbases.bracelet.BraceletCasting.fxSpy = null;
            throw e;
        }
        ServerPlayer held = c;
        hold(helper, held, 10, () -> { }, () -> {
            try {
                dev.movingcastle.thaumicbases.bracelet.BraceletCasting.fxSpy = null;
                List<dev.movingcastle.thaumicbases.network.BraceletFxPayload> got = mine(all, held);
                fxShape(problems, "channel hold", got, dev.movingcastle.thaumicbases.network.BraceletFxPayload.PREPARE,
                        dev.movingcastle.thaumicbases.network.BraceletFxPayload.HOLD);
                expect(problems, !got.isEmpty() && got.get(got.size() - 1).mode() == dev.movingcastle.thaumicbases.network.BraceletFxPayload.RELEASE,
                        "channel hold: the last payload is not RELEASE");
            } finally {
                dev.movingcastle.thaumicbases.bracelet.BraceletCasting.fxSpy = null;
            }
            TestSupport.done(helper, problems);
        });
    }

    /** The terrasteel volley through the off-hand graft: several casts, V's cooldown three times the plan's, the token closed. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_volley_graft(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        net.minecraft.world.item.Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicconcilium", "terrasteel_bracelet"));
        if (item == net.minecraft.world.item.Items.AIR) {
            System.out.println("bases_u4_volley_graft: skipped, thaumicconcilium:terrasteel_bracelet is not loaded");
            helper.succeed();
            return;
        }
        ServerPlayer p = player(helper, "u4v");
        ItemStack worn = new ItemStack(item);
        WandVisHelper.fill(worn);
        ((CastingBracelet) worn.getItem()).socketFocus(worn, frostBolt(TTItems.FOCUS_3.get()));
        wear(p, worn);
        p.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
        Watch watch = new Watch(p);
        BraceletApi.press(p);
        watch.close();
        expect(problems, watch.cast.size() > 1 && watch.cast.size() <= 10, "the volley cast " + watch.cast.size() + " times");
        if (!watch.cast.isEmpty()) {
            int cooldown = Spells.analyze(watch.cast.get(0), null, p.registryAccess(), null).cooldown();
            expect(problems, BraceletApi.cooldown(p) == cooldown * 3, "V's cooldown is " + BraceletApi.cooldown(p) + ", wanted " + cooldown * 3);
        }
        expect(problems, BraceletApi.volleyToken() == null, "the volley token stayed open");
        TestSupport.done(helper, problems);
    }

    /** A node in reach lets the host's wand use through (no cancel); with none in reach it is cancelled. */
    @GameTest(batch = "bases_u4_", template = "empty")
    public static void bases_u4_right_click_node(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        ServerPlayer p = player(helper, "u4n");
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(p.getX(), p.getEyeY(), p.getZ() + 2.0D);
        level.setBlock(at, com.leclowndu93150.thaumaturge.registry.TTBlocks.NODE.get().defaultBlockState(), 3);
        try {
            p.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
            net.minecraft.world.phys.HitResult hit = p.pick(p.blockInteractionRange(), 1.0F, false);
            boolean hits = hit instanceof net.minecraft.world.phys.BlockHitResult block && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    && block.getBlockPos().equals(at);
            expect(problems, hits, "player.pick does not hit the node block (hit " + hit + "): the exemption can never fire");
            if (hits) {
                PlayerInteractEvent.RightClickItem near = new PlayerInteractEvent.RightClickItem(p, InteractionHand.OFF_HAND);
                NeoForge.EVENT_BUS.post(near);
                expect(problems, !near.isCanceled(), "right-click at a node was cancelled");
            }
            level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(at.offset(5, 0, 0), com.leclowndu93150.thaumaturge.registry.TTBlocks.NODE.get().defaultBlockState(), 3);
            PlayerInteractEvent.RightClickItem away = new PlayerInteractEvent.RightClickItem(p, InteractionHand.OFF_HAND);
            NeoForge.EVENT_BUS.post(away);
            expect(problems, away.isCanceled(), "right-click with the node moved away was not cancelled");
        } finally {
            level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(at.offset(5, 0, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        TestSupport.done(helper, problems);
    }

    /** During a hold vChannelling is true and vSpell is the hold's spell; after the release false and null. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 300)
    public static void bases_u4_vchannelling_hold(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        int[] finished = {0};
        ServerPlayer a = player(helper, "u4c1");
        a.setItemInHand(InteractionHand.OFF_HAND, wandWith(channelFocus(TTItems.FOCUS_3.get())));
        ServerPlayer b = player(helper, "u4c2");
        b.setItemInHand(InteractionHand.OFF_HAND, wandWith(channelFocus(TTItems.FOCUS_3.get())));
        wear(b, bracelet("void", fireProjectile(TTItems.FOCUS_3.get())));
        ServerPlayer c = player(helper, "u4c3");
        c.setItemInHand(InteractionHand.OFF_HAND, wandWith(chargeFocus(TTItems.FOCUS_3.get())));
        Runnable done = () -> {
            if (++finished[0] == 3) {
                TestSupport.done(helper, problems);
            }
        };
        for (Object[] row : new Object[][] {{a, "alone", CastStyle.CHANNELED}, {b, "graft", CastStyle.CHANNELED}, {c, "charge", CastStyle.CHARGED}}) {
            ServerPlayer p = (ServerPlayer) row[0];
            String label = (String) row[1];
            CastStyle style = (CastStyle) row[2];
            boolean[] bad = new boolean[2];
            hold(helper, p, 15, () -> {
                if (!BraceletApi.vChannelling(p)) {
                    bad[0] = true;
                }
                Spell s = BraceletApi.vSpell(p);
                if (s == null || s.style() != style) {
                    bad[1] = true;
                }
            }, () -> {
                expect(problems, !bad[0], label + ": vChannelling was false during the hold");
                expect(problems, !bad[1], label + ": vSpell was null or not " + style + " during the hold");
                expect(problems, !BraceletApi.vChannelling(p), label + ": vChannelling true after the release");
                expect(problems, BraceletApi.vSpell(p) == null, label + ": vSpell not null after the release");
                done.run();
            });
        }
    }

    /** offhandCasting() is true inside the Pre of an off-hand cast (alone instant, graft instant, channel pulse) and false outside. */
    @GameTest(batch = "bases_u4_", template = "empty", timeoutTicks = 200)
    public static void bases_u4_offhand_casting_marker(GameTestHelper helper) {
        Ticker.of(helper);
        List<String> problems = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        ServerPlayer[] who = new ServerPlayer[1];
        Consumer<SpellCastEvent.Pre> listener = e -> {
            if (e.caster() == who[0]) {
                seen.add(Boolean.toString(BraceletApi.offhandCasting()));
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            expect(problems, !BraceletApi.offhandCasting(), "true outside any cast");
            ServerPlayer a = player(helper, "u4m1");
            who[0] = a;
            a.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
            BraceletApi.press(a);
            expect(problems, !seen.isEmpty() && !seen.contains("false"), "alone instant: marker seen " + seen);
            seen.clear();
            ServerPlayer b = player(helper, "u4m2");
            who[0] = b;
            b.setItemInHand(InteractionHand.OFF_HAND, wandWith(fireProjectile(TTItems.FOCUS_3.get())));
            wear(b, bracelet("void", frostBolt(TTItems.FOCUS_3.get())));
            BraceletApi.press(b);
            expect(problems, !seen.isEmpty() && !seen.contains("false"), "graft instant: marker seen " + seen);
            expect(problems, !BraceletApi.offhandCasting(), "true after the graft cast");
            seen.clear();
            ServerPlayer c = player(helper, "u4m3");
            who[0] = c;
            c.setItemInHand(InteractionHand.OFF_HAND, wandWith(channelFocus(TTItems.FOCUS_3.get())));
            hold(helper, c, 30, () -> { }, () -> {
                NeoForge.EVENT_BUS.unregister(listener);
                expect(problems, !seen.isEmpty() && !seen.contains("false"), "channel pulse: marker seen " + seen);
                expect(problems, !BraceletApi.offhandCasting(), "true after the hold");
                TestSupport.done(helper, problems);
            });
        } catch (RuntimeException e) {
            NeoForge.EVENT_BUS.unregister(listener);
            throw e;
        }
    }
}
