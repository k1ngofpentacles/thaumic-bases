package dev.movingcastle.packtest;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.JsonOps;
import dev.movingcastle.castlelib.mobcast.CastBudget;
import dev.movingcastle.castlelib.mobcast.CastMoveType;
import dev.movingcastle.castlelib.mobcast.CastRegistries;
import dev.movingcastle.castlelib.mobcast.MoveSpec;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.bracelet.DualGraftCast;
import dev.movingcastle.thaumicbases.bracelet.OffhandWandCast;
import dev.movingcastle.thaumicbases.mobcast.BasesMoveTypes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Thaumic Bases B1 part A: the mob entry points (move types {@code thaumicbases:bracelet}, {@code offhand}, {@code dual}, and the mob forms of
 * {@code BraceletApi}). The zombie's kit comes from this test mod's data (capacity 50 vis, no moves). Batch {@code bases_b1_}.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesB1MobTests {
    private static final String TT = "thaumaturge";
    /** Ticks to let a cast settle before the target is read. */
    private static final int SETTLE = 5;
    private static String LAST_EVENTS = "";

    private BasesB1MobTests() {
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

    private static ItemStack fireBolt() {
        return fireBolt(CastStyle.INSTANT);
    }

    /** A dual needs a charged or channelled main-hand spell: the player path refuses an instant one, and so does the mob path. */
    private static ItemStack chargedBolt() {
        return fireBolt(CastStyle.CHARGED);
    }

    private static ItemStack fireBolt(CastStyle style) {
        ItemStack focus = new ItemStack(TTItems.FOCUS_3.get());
        Spells.setSpell(focus, new Spell(style,
                new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(), List.of(node("bolt", node("fire"))))));
        return focus;
    }

    private static ItemStack wandWith(ItemStack focus) {
        ItemStack wand = TestSupport.fullWand();
        ((FocusCaster) wand.getItem()).socketFocus(wand, focus);
        return wand;
    }

    private static ItemStack bracelet(ItemStack focus) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicbases", "iron_bracelet")));
        WandVisHelper.fill(stack);
        ((CastingBracelet) stack.getItem()).socketFocus(stack, focus);
        return stack;
    }

    private static Zombie zombie(GameTestHelper helper, double x, ItemStack main, ItemStack off) {
        return zombie(helper, x, 4.5D, main, off);
    }

    private static Zombie zombie(GameTestHelper helper, double x, double zz, ItemStack main, ItemStack off) {
        Zombie z0 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(x, 2.0D, zz));
        Zombie z = z0;
        z.setItemSlot(EquipmentSlot.MAINHAND, main);
        z.setItemSlot(EquipmentSlot.OFFHAND, off);
        return z;
    }

    /** Runs the move once from a mob with this loadout at a target 3 blocks away; reports the cost, what the budget lost and the target's damage. */
    private record Outcome(int cost, int paid, Zombie caster, Zombie target, float health0, boolean canRun) {
        float damage() {
            return health0 - target.getHealth();
        }

        /** The cast landed: the target is hurt or alight (a fire effect). */
        boolean hit() {
            return damage() > 0.0F || target.isOnFire();
        }
    }

    private static <S extends MoveSpec> Outcome run(GameTestHelper helper, CastMoveType<S> type, S spec, ItemStack main, ItemStack off,
                                                    int storedOverride) {
        Zombie caster = zombie(helper, 1.5D, main, off);
        Zombie target = zombie(helper, 4.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        CastBudget budget = CastBudget.of(caster);
        if (storedOverride >= 0) {
            caster.setData(CastBudget.STORED, storedOverride);
        }
        int before = budget.stored();
        int cost = type.costCentivis(caster, spec);
        boolean can = type.canRun(caster, spec, target);
        float health = target.getHealth();
        StringBuilder seen = new StringBuilder();
        java.util.function.Consumer<com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre> pre =
                e -> seen.append("Pre(").append(e.caster() == caster).append(",c=").append(e.isCanceled()).append(") ");
        java.util.function.Consumer<com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Post> post = e -> seen.append("Post ");
        java.util.function.Consumer<com.leclowndu93150.thaumaturge.api.spell.event.SpellNodeEvent> nodeEvent = e -> seen.append("Node ");
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre.class, pre);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Post.class, post);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, com.leclowndu93150.thaumaturge.api.spell.event.SpellNodeEvent.class, nodeEvent);
        try {
            type.run(caster, spec, target, budget);
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(pre);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(post);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(nodeEvent);
        }
        LAST_EVENTS = seen.toString() + " now(hp=" + target.getHealth() + ",fire=" + target.getRemainingFireTicks() + ",hurtTime=" + target.hurtTime + ",ticks=" + helper.getTick() + ",targetAlive=" + target.isAlive() + ")";
        return new Outcome(cost, before - budget.stored(), caster, target, health, can);
    }

    private static void judge(List<String> problems, String name, Outcome o) {
        expect(problems, o.canRun(), name + ": canRun is false");
        expect(problems, o.cost() > 0, name + ": the cost is " + o.cost());
        expect(problems, o.paid() == o.cost(), name + ": paid " + o.paid() + ", costCentivis said " + o.cost());
        expect(problems, o.hit(), name + ": the target was not hit (target " + o.target().position() + " hp " + o.target().getHealth() + ", caster " + o.caster().position() + " hp " + o.caster().getHealth() + ") events: " + LAST_EVENTS);
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_bracelet_move_casts_and_pays(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Outcome o = run(helper, BasesMoveTypes.BRACELET.get(), new BasesMoveTypes.BraceletSpec(1.0F), ItemStack.EMPTY, bracelet(fireBolt()), -1);
        helper.runAfterDelay(SETTLE, () -> {
            judge(problems, "bracelet", o);
            TestSupport.done(helper, problems);
        });
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_offhand_move_casts_and_pays(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Outcome o = run(helper, BasesMoveTypes.OFFHAND.get(), new BasesMoveTypes.OffhandSpec(1.0F), ItemStack.EMPTY, wandWith(fireBolt()), -1);
        helper.runAfterDelay(SETTLE, () -> {
            judge(problems, "offhand (wand alone)", o);
            TestSupport.done(helper, problems);
        });
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_dual_move_casts_and_pays(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Outcome o = run(helper, BasesMoveTypes.DUAL.get(), new BasesMoveTypes.DualSpec(1.0F), wandWith(chargedBolt()), bracelet(fireBolt()), -1);
        var registries = helper.getLevel().registryAccess();
        expect(problems, BasesMoveTypes.resolveDual(registries, wandWith(fireBolt()), bracelet(fireBolt())) == null,
                "the mob dual combined an instant main-hand spell (the player path refuses it)");
        helper.runAfterDelay(SETTLE, () -> {
            judge(problems, "dual", o);
            TestSupport.done(helper, problems);
        });
    }

    /** User (2026-12-01): a mob's calming and buffing songs reach the mob's own side (nearby mobs), never players. */
    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_mob_songs_reach_its_side_never_players(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Zombie caster = zombie(helper, 1.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        Zombie ally = zombie(helper, 3.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        net.minecraft.world.entity.animal.Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(2.5D, 2.0D, 2.5D));
        // no player in the arena: a mock server player trips Modonomicon's book sync in GameTests. Players are excluded by type
        // (the mob side is a Mob query; a Player is never a Mob), so the passive cow stands in for "not its side".
        var level = helper.getLevel();
        dev.movingcastle.thaumicbases.ukulele.UkuleleEffects.runOnce(level, caster, dev.movingcastle.thaumicbases.ukulele.UkuleleVariant.BUFFING);
        dev.movingcastle.thaumicbases.ukulele.UkuleleEffects.runOnce(level, caster, dev.movingcastle.thaumicbases.ukulele.UkuleleVariant.CALMING);
        var strength = net.minecraft.world.effect.MobEffects.DAMAGE_BOOST;
        var ward = com.leclowndu93150.thaumaturge.registry.TTMobEffects.WARP_WARD;
        expect(problems, caster.hasEffect(strength) && ally.hasEffect(strength), "buffing missed the mob's side (caster "
                + caster.hasEffect(strength) + ", ally " + ally.hasEffect(strength) + ")");
        expect(problems, caster.hasEffect(ward) && ally.hasEffect(ward), "calming missed the mob's side");
        expect(problems, !cow.hasEffect(strength), "a hostile mob's song reached a passive animal (not its side)");
        TestSupport.done(helper, problems);
    }

    /** The mob dual is priced per main-spell style, as the player's (DualGraftCast.visShare): charged 0.625, pulse/channel pulseInterval/20. */
    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_dual_cost_follows_the_main_spell_style(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        var registries = helper.getLevel().registryAccess();
        for (CastStyle style : CastStyle.values()) {
            if (style == CastStyle.INSTANT) {
                continue;
            }
            ItemStack main = wandWith(fireBolt(style));
            ItemStack band = bracelet(fireBolt());
            var r = BasesMoveTypes.resolveDual(registries, main, band);
            if (r == null) {
                problems.add(style + ": the mob dual did not resolve");
                continue;
            }
            ItemStack mainFocus = ((FocusCaster) main.getItem()).socketedFocus(main);
            Spell mainSpell = Spells.spellOf(mainFocus);
            ItemStack tone = ((CastingBracelet) band.getItem()).socketedFocus(band);
            var built = DualGraftCast.buildGraft(mainFocus, mainSpell, tone, Spells.spellOf(tone), registries, null);
            float share = DualGraftCast.visShare(mainFocus, mainSpell, registries, null);
            if (style == CastStyle.CHARGED) {
                expect(problems, share == DualGraftCast.MIN_CHARGE_VIS_SHARE, "charged share " + share);
            }
            int want = (int) Math.ceil(built.summary().vis() * share
                    * dev.movingcastle.thaumicbases.bracelet.BraceletCasting.priceFactor(main) * 100.0F - 1e-4);
            expect(problems, r.cost() == want, style + ": the mob dual costs " + r.cost() + ", the player's share gives " + want);
        }
        TestSupport.done(helper, problems);
    }

    /**
     * Curios on a mob: with a datapack giving zombies the bracelet slot (the test pack's curios/entities/zombie.json, as Concilium's would),
     * a bracelet in that slot is the mob's worn bracelet and the bracelet move casts from it.
     */
    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_curios_bracelet_on_a_mob(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Zombie caster = zombie(helper, 1.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        var inv = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(caster);
        if (inv.isEmpty() || inv.get().getStacksHandler("bracelet").isEmpty()) {
            problems.add("a zombie has no Curios bracelet slot even with the entities file (Curios cannot hold it on a mob)");
            TestSupport.done(helper, problems);
            return;
        }
        ItemStack band = bracelet(fireBolt());
        inv.get().setEquippedCurio("bracelet", 0, band);
        expect(problems, dev.movingcastle.thaumicbases.bracelet.BraceletCasting.worn(caster).getItem() instanceof CastingBracelet,
                "the Curios bracelet is not the mob's worn bracelet");
        Zombie target = zombie(helper, 4.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        var spec = new BasesMoveTypes.BraceletSpec(1.0F);
        expect(problems, BasesMoveTypes.BRACELET.get().canRun(caster, spec, target), "the bracelet move cannot run from a Curios bracelet");
        TestSupport.done(helper, problems);
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_an_empty_budget_pays_and_casts_nothing(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Outcome b = run(helper, BasesMoveTypes.BRACELET.get(), new BasesMoveTypes.BraceletSpec(1.0F), ItemStack.EMPTY, bracelet(fireBolt()), 0);
        Outcome o = run(helper, BasesMoveTypes.OFFHAND.get(), new BasesMoveTypes.OffhandSpec(1.0F), ItemStack.EMPTY, wandWith(fireBolt()), 0);
        Outcome d = run(helper, BasesMoveTypes.DUAL.get(), new BasesMoveTypes.DualSpec(1.0F), wandWith(chargedBolt()), bracelet(fireBolt()), 0);
        helper.runAfterDelay(SETTLE, () -> {
            for (Outcome r : new Outcome[] {b, o, d}) {
                expect(problems, r.paid() == 0, "an empty budget paid " + r.paid());
                expect(problems, !r.hit(), "an empty budget still cast (damage " + r.damage() + ")");
                expect(problems, r.cost() > 0, "the cost was " + r.cost());
            }
            TestSupport.done(helper, problems);
        });
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_the_bracelet_api_forms_press_for_a_mob(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        Zombie caster = zombie(helper, 1.5D, 4.5D, ItemStack.EMPTY, bracelet(fireBolt()));
        Zombie target = zombie(helper, 4.5D, 4.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        CastBudget budget = CastBudget.of(caster);
        int before = budget.stored();
        expect(problems, BraceletApi.press(caster, target, budget), "BraceletApi.press(mob) did not cast with a full budget");
        expect(problems, budget.stored() < before, "BraceletApi.press(mob) paid nothing");
        BraceletApi.release(caster);
        BraceletApi.cancel(caster);
        Zombie other = zombie(helper, 4.5D, 7.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        caster.setData(CastBudget.STORED, 0);
        expect(problems, !BraceletApi.press(caster, other, budget), "BraceletApi.press(mob) cast with an empty budget");
        helper.runAfterDelay(SETTLE, () -> {
            expect(problems, target.getHealth() < target.getMaxHealth() || target.isOnFire(), "BraceletApi.press(mob) hit nothing");
            expect(problems, other.getHealth() == other.getMaxHealth() && !other.isOnFire(), "BraceletApi.press(mob) with an empty budget hit the target");
            TestSupport.done(helper, problems);
        });
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_the_mob_path_builds_the_player_paths_spell(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        var registries = helper.getLevel().registryAccess();
        ItemStack wandFocus = fireBolt();
        ItemStack tone = new ItemStack(TTItems.FOCUS_3.get());
        Spells.setSpell(tone, new Spell(CastStyle.INSTANT,
                new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(), List.of(node("projectile", node("fire"))))));
        ItemStack wand = wandWith(wandFocus);
        ItemStack bracelet = bracelet(tone);
        // off hand, grafted
        OffhandWandCast.Plan core = OffhandWandCast.planCore(registries, null, wandFocus, bracelet, tone, null);
        BasesMoveTypes.Resolved mob = BasesMoveTypes.resolveOffhand(registries, wand, bracelet);
        expect(problems, core != null && mob != null, "an off-hand plan is missing: core " + core + ", mob " + mob);
        if (core != null && mob != null) {
            expect(problems, core.spell().equals(mob.spell()), "the off-hand spells differ");
        }
        // dual
        ItemStack mainFocus = chargedBolt();
        DualGraftCast.Built built = DualGraftCast.buildGraft(mainFocus, Spells.spellOf(mainFocus), tone, Spells.spellOf(tone), registries, null);
        BasesMoveTypes.Resolved dual = BasesMoveTypes.resolveDual(registries, wandWith(mainFocus), bracelet);
        expect(problems, built.graft() != null && dual != null, "a dual graft is missing: " + built.failure());
        if (built.graft() != null && dual != null) {
            expect(problems, built.graft().equals(dual.spell()), "the dual grafts differ");
        }
        TestSupport.done(helper, problems);
    }

    private static SpellNode nodeNs(String ns, String part, SpellNode... children) {
        return new SpellNode(ResourceKey.create(SpellPart.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(ns, part)),
                Optional.<ResourceKey<IAspect>>empty(), new LinkedHashMap<>(), List.of(children));
    }

    /** The strumming focus: the love song (a bolt holds one effect, so the graft's only effect is the song too). */
    private static ItemStack strumFocus() {
        ItemStack focus = new ItemStack(TTItems.FOCUS_3.get());
        Spells.setSpell(focus, new Spell(CastStyle.INSTANT, new SpellNode(Spell.ORIGIN, Optional.empty(), java.util.Map.of(),
                List.of(nodeNs("thaumicbases", "song_love")))));
        return focus;
    }

    /** Counts the casts the mob makes while {@code body} runs. */
    private static int castsBy(Mob mob, Runnable body) {
        int[] n = {0};
        java.util.function.Consumer<com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre> pre = e -> {
            if (e.caster() == mob) {
                n[0]++;
            }
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre.class, pre);
        try {
            body.run();
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(pre);
        }
        return n[0];
    }

    private static ItemStack headstockFocus() {
        return fireBolt();
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_ukulele_move_plays_the_song_and_casts_the_graft(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // main hand: strumming bracelet; off hand: the headstock bracelet (the mob's worn one); the kit gives the instrument
        ItemStack strumBracelet = bracelet(strumFocus());
        ItemStack headBracelet = bracelet(headstockFocus());
        Zombie caster = zombie(helper, 1.5D, 4.5D, strumBracelet, headBracelet);
        Zombie target = zombie(helper, 4.5D, 4.5D, ItemStack.EMPTY, ItemStack.EMPTY);
        net.minecraft.world.entity.animal.Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(1.5D, 2.0D, 0.5D));
        var registries = helper.getLevel().registryAccess();
        BasesMoveTypes.UkuleleResolved r = BasesMoveTypes.resolveUkulele(registries,
                new ItemStack(dev.movingcastle.thaumicbases.registry.TBItems.UKULELE.get()), strumBracelet, headBracelet, headBracelet);
        expect(problems, r != null && r.bolt() != null && r.songs().size() == 1, "the ukulele resolution is wrong: " + r);
        CastBudget budget = CastBudget.of(caster);
        var type = BasesMoveTypes.UKULELE.get();
        var spec = new BasesMoveTypes.UkuleleSpec(1.0F);
        int before = budget.stored();
        int cost = type.costCentivis(caster, spec);
        expect(problems, type.canRun(caster, spec, target), "canRun is false");
        if (r != null) {
            expect(problems, cost == r.cost() && cost == 100 + r.bolt().cost(), "cost " + cost + " is not the song (100) plus the bolt " + r.bolt().cost());
        }
        float health = target.getHealth();
        // the love song picks a random animal within 16, which can be a neighbouring arena's: count the lovers around the caster
        int lovers = lovers(helper, caster);
        int casts = castsBy(caster, () -> type.run(caster, spec, target, budget));
        expect(problems, casts == 1, "the phrase cast " + casts + " bolts, not 1");
        expect(problems, before - budget.stored() == cost, "paid " + (before - budget.stored()) + ", costCentivis said " + cost);
        expect(problems, lovers(helper, caster) == lovers + 1, "the love song did not reach an animal around the mob");
        // then an empty budget: the same phrase does nothing
        caster.setData(CastBudget.STORED, 0);
        int loversEmpty = lovers(helper, caster);
        int castsEmpty = castsBy(caster, () -> type.run(caster, spec, target, budget));
        expect(problems, budget.stored() == 0, "an empty budget paid");
        expect(problems, castsEmpty == 0, "an empty budget cast");
        expect(problems, lovers(helper, caster) == loversEmpty, "an empty budget still played the song");
        helper.runAfterDelay(SETTLE, () -> {
            TestSupport.done(helper, problems);
        });
    }

    /** Animals in love within the love song's reach of the caster (16 across, 4 up and down, as UkuleleEffects.love). */
    private static int lovers(GameTestHelper helper, Zombie caster) {
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                caster.getBoundingBox().inflate(17.0D, 5.0D, 17.0D), net.minecraft.world.entity.animal.Animal::isInLove).size();
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_ukulele_mob_graft_equals_the_player_plan_core(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        var registries = helper.getLevel().registryAccess();
        ItemStack strum = strumFocus();
        ItemStack head = bracelet(headstockFocus());
        var why = new ArrayList<String>();
        var plan = dev.movingcastle.thaumicbases.ukulele.UkuleleGraftCast.planCore(registries, strum, head, null, m -> why.add(m.getString()));
        BasesMoveTypes.UkuleleResolved r = BasesMoveTypes.resolveUkulele(registries,
                new ItemStack(dev.movingcastle.thaumicbases.registry.TBItems.UKULELE.get()), bracelet(strum), ItemStack.EMPTY, head);
        expect(problems, plan != null && plan.graft() && r != null && r.bolt() != null, "a graft plan is missing: " + why + " plan " + plan);
        if (plan != null && r != null && r.bolt() != null) {
            expect(problems, plan.spell().equals(r.bolt().spell()), "the ukulele grafts differ");
        }
        // no instrument: nothing; no bracelet and no song effect: nothing
        expect(problems, BasesMoveTypes.resolveUkulele(registries, ItemStack.EMPTY, bracelet(strum), ItemStack.EMPTY, head) == null,
                "resolved without an ukulele");
        expect(problems, BasesMoveTypes.resolveUkulele(registries, new ItemStack(dev.movingcastle.thaumicbases.registry.TBItems.UKULELE.get()),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY) == null, "resolved with neither a song nor a bracelet");
        TestSupport.done(helper, problems);
    }

    @GameTest(batch = "bases_b1_", template = "empty")
    public static void bases_b1_the_move_types_are_registered_and_round_trip(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String id : new String[] {"bracelet", "offhand", "dual", "ukulele"}) {
            expect(problems, CastRegistries.MOVE_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath("thaumicbases", id)),
                    "thaumicbases:" + id + " is not in castlelib:cast_move_type");
        }
        MoveSpec[] specs = {new BasesMoveTypes.BraceletSpec(2.5F), new BasesMoveTypes.OffhandSpec(2.5F), new BasesMoveTypes.DualSpec(2.5F), new BasesMoveTypes.UkuleleSpec(2.5F)};
        for (MoveSpec spec : specs) {
            var json = CastRegistries.MOVE_SPEC_CODEC.codec().encodeStart(JsonOps.INSTANCE, spec).result();
            expect(problems, json.isPresent(), spec + " does not encode");
            if (json.isPresent()) {
                var back = CastRegistries.MOVE_SPEC_CODEC.codec().parse(JsonOps.INSTANCE, json.get()).result();
                expect(problems, back.isPresent() && back.get().equals(spec), spec + " does not round-trip: " + json.get());
            }
        }
        var bare = new com.google.gson.JsonObject();
        bare.addProperty("type", "thaumicbases:dual");
        var parsed = CastRegistries.MOVE_SPEC_CODEC.codec().parse(JsonOps.INSTANCE, bare).result();
        expect(problems, parsed.isPresent() && parsed.get().equals(new BasesMoveTypes.DualSpec(1.0F)), "power does not default to 1");
        TestSupport.done(helper, problems);
    }
}
