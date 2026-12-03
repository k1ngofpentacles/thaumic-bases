package dev.movingcastle.thaumicbases.mobcast;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.castlelib.mobcast.CastBudget;
import dev.movingcastle.castlelib.mobcast.CastMoveType;
import dev.movingcastle.castlelib.mobcast.CastRegistries;
import dev.movingcastle.castlelib.mobcast.MoveSpec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletGraft;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.bracelet.DualGraftCast;
import dev.movingcastle.thaumicbases.bracelet.OffhandWandCast;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import dev.movingcastle.thaumicbases.ukulele.UkuleleCasting;
import dev.movingcastle.thaumicbases.ukulele.UkuleleEffects;
import dev.movingcastle.thaumicbases.ukulele.UkuleleGraftCast;
import dev.movingcastle.thaumicbases.ukulele.UkuleleStance;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Thaumic Bases B1: the three Castle Lib move types. Each builds the spell with the code the player path uses, pays {@code ceil(vis * 100 - 1e-4)}
 * centivis (the summary's vis times the player path's factors) from the budget handed to {@code run}, and casts once with
 * {@code Spells.cast}. No research, chat, packet, cooldown, per-UUID state or stance. JSON fields: {@code "type": "thaumicbases:<id>"},
 * {@code "power"} (float, default 1).
 */
public final class BasesMoveTypes {
    public static final DeferredRegister<CastMoveType<?>> MOVE_TYPES = DeferredRegister.create(CastRegistries.MOVE_TYPE_KEY, ThaumicBases.MODID);

    public static final DeferredHolder<CastMoveType<?>, BraceletType> BRACELET = MOVE_TYPES.register("bracelet", BraceletType::new);
    public static final DeferredHolder<CastMoveType<?>, OffhandType> OFFHAND = MOVE_TYPES.register("offhand", OffhandType::new);
    public static final DeferredHolder<CastMoveType<?>, DualType> DUAL = MOVE_TYPES.register("dual", DualType::new);
    public static final DeferredHolder<CastMoveType<?>, UkuleleType> UKULELE = MOVE_TYPES.register("ukulele", UkuleleType::new);

    private BasesMoveTypes() {
    }

    public static void init(IEventBus modBus) {
        MOVE_TYPES.register(modBus);
    }

    private static <S> MapCodec<S> powerCodec(java.util.function.Function<Float, S> make, java.util.function.Function<S, Float> power) {
        return RecordCodecBuilder.mapCodec(i -> i.group(Codec.FLOAT.optionalFieldOf("power", 1.0F).forGetter(power)).apply(i, make));
    }

    /** What a move would cast: the spell, the focus stack it casts through, the cost in centivis and the telegraph colour. */
    public record Resolved(Spell spell, ItemStack focus, int cost, int colour) {
    }

    // ------------------------------------------------------------------ bracelet

    public record BraceletSpec(float power) implements MoveSpec {
        public static final MapCodec<BraceletSpec> CODEC = powerCodec(BraceletSpec::new, BraceletSpec::power);

        @Override
        public CastMoveType<?> type() {
            return BRACELET.get();
        }
    }

    /** The bracelet's tone: its socketed focus's spell, as a plain press casts it. Price: the vis times the bracelet's price factor. */
    @Nullable
    public static Resolved resolveBracelet(HolderLookup.Provider registries, ItemStack bracelet) {
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return null;
        }
        ItemStack focus = item.socketedFocus(bracelet);
        if (!FocusItems.isFocus(focus)) {
            return null;
        }
        Spell spell = Spells.spellOf(focus);
        if (spell == null) {
            return null;
        }
        SpellSummary summary = Spells.analyze(spell, Spells.tierOf(focus).orElse(null), registries, null);
        if (!summary.valid()) {
            return null;
        }
        return new Resolved(spell, focus, BasesMobCast.centivis(summary.vis() * BraceletCasting.priceFactor(bracelet)),
                FocusItems.color(focus, registries) & 0xFFFFFF);
    }

    /** Casts the bracelet's tone once at the target from {@code budget}; false when nothing was cast (nothing paid then). */
    public static boolean castBracelet(Mob mob, LivingEntity target, CastBudget budget, float power) {
        Resolved r = resolveBracelet(mob.level().registryAccess(), BasesMobCast.itemsOf(mob).bracelet());
        if (r == null || !budget.pay(r.cost())) {
            return false;
        }
        BasesMobCast.cast(mob, r.focus(), r.spell(), target, power);
        return true;
    }

    public static final class BraceletType implements CastMoveType<BraceletSpec> {
        @Override
        public MapCodec<BraceletSpec> codec() {
            return BraceletSpec.CODEC;
        }

        @Override
        public boolean canRun(Mob mob, BraceletSpec spec, LivingEntity target) {
            return resolveBracelet(mob.level().registryAccess(), BasesMobCast.itemsOf(mob).bracelet()) != null;
        }

        @Override
        public int telegraphTicks(BraceletSpec spec) {
            return BasesMobCast.BRACELET_TELEGRAPH_TICKS;
        }

        @Override
        public int costCentivis(Mob mob, BraceletSpec spec) {
            Resolved r = resolveBracelet(mob.level().registryAccess(), BasesMobCast.itemsOf(mob).bracelet());
            return r == null ? -1 : r.cost();
        }

        @Override
        public int colour(Mob mob, BraceletSpec spec) {
            Resolved r = resolveBracelet(mob.level().registryAccess(), BasesMobCast.itemsOf(mob).bracelet());
            return r == null ? 0x9966FF : r.colour();
        }

        @Override
        public void run(Mob mob, BraceletSpec spec, LivingEntity target, CastBudget budget) {
            castBracelet(mob, target, budget, spec.power());
        }
    }

    // ------------------------------------------------------------------ offhand

    public record OffhandSpec(float power) implements MoveSpec {
        public static final MapCodec<OffhandSpec> CODEC = powerCodec(OffhandSpec::new, OffhandSpec::power);

        @Override
        public CastMoveType<?> type() {
            return OFFHAND.get();
        }
    }

    /** The off-hand wand's pulse: grafted and amplified with the bracelet ({@code OffhandWandCast.planCore}), else the wand's own spell. */
    @Nullable
    public static Resolved resolveOffhand(HolderLookup.Provider registries, ItemStack off, ItemStack bracelet) {
        ItemStack wand = OffhandWandCast.wandOf(off);
        if (wand.isEmpty()) {
            return null;
        }
        OffhandWandCast.Plan plan = OffhandWandCast.mobPlan(registries, wand, bracelet);
        if (plan == null) {
            return null;
        }
        return new Resolved(plan.spell(), plan.focus(),
                BasesMobCast.centivis(plan.summary().vis() * OffhandWandCast.instantFactor(bracelet)),
                FocusItems.color(plan.focus(), registries) & 0xFFFFFF);
    }

    public static final class OffhandType implements CastMoveType<OffhandSpec> {
        private static Resolved resolve(Mob mob) {
            BasesMobCast.Items items = BasesMobCast.itemsOf(mob);
            return resolveOffhand(mob.level().registryAccess(), items.off(), items.bracelet());
        }

        @Override
        public MapCodec<OffhandSpec> codec() {
            return OffhandSpec.CODEC;
        }

        @Override
        public boolean canRun(Mob mob, OffhandSpec spec, LivingEntity target) {
            return resolve(mob) != null;
        }

        @Override
        public int telegraphTicks(OffhandSpec spec) {
            return BasesMobCast.OFFHAND_TELEGRAPH_TICKS;
        }

        @Override
        public int costCentivis(Mob mob, OffhandSpec spec) {
            Resolved r = resolve(mob);
            return r == null ? -1 : r.cost();
        }

        @Override
        public int colour(Mob mob, OffhandSpec spec) {
            Resolved r = resolve(mob);
            return r == null ? 0x9966FF : r.colour();
        }

        @Override
        public void run(Mob mob, OffhandSpec spec, LivingEntity target, CastBudget budget) {
            Resolved r = resolve(mob);
            if (r == null || !budget.pay(r.cost())) {
                return;
            }
            BasesMobCast.cast(mob, r.focus(), r.spell(), target, spec.power());
        }
    }

    // ------------------------------------------------------------------ ukulele

    public record UkuleleSpec(float power) implements MoveSpec {
        public static final MapCodec<UkuleleSpec> CODEC = powerCodec(UkuleleSpec::new, UkuleleSpec::power);

        @Override
        public CastMoveType<?> type() {
            return UKULELE.get();
        }
    }

    /**
     * One strum phrase: {@code songs} are the variants whose effect runs (once, around the mob), {@code bolt} the graft bolt of the headstock
     * bracelet (null: none), {@code cost} the effects' part plus the bolt's, in centivis.
     */
    public record UkuleleResolved(List<UkuleleVariant> songs, @Nullable Resolved bolt, int cost, int colour) {
        public boolean runnable() {
            return !this.songs.isEmpty() || this.bolt != null;
        }
    }

    /**
     * The strumming bracelet is the main-hand (else off-hand) bracelet, as the player's strumming bracelet; the headstock bracelet is the
     * mob's bracelet. Needs an ukulele in {@code instrument}; null when there is neither a song effect to run nor a bolt to cast.
     */
    @Nullable
    public static UkuleleResolved resolveUkulele(HolderLookup.Provider registries, ItemStack instrument, ItemStack main, ItemStack off, ItemStack headstock) {
        if (!(instrument.getItem() instanceof UkuleleItem)) {
            return null;
        }
        ItemStack strumming = main.getItem() instanceof CastingBracelet ? main : off;
        ItemStack strumFocus = strumming.getItem() instanceof CastingBracelet sb ? sb.socketedFocus(strumming) : ItemStack.EMPTY;
        List<UkuleleVariant> songs = new ArrayList<>(UkuleleStance.songsOf(strumFocus));
        songs.removeIf(song -> !UkuleleEffects.mobRuns(song));
        int cost = 0;
        for (UkuleleVariant song : songs) {
            cost += BasesMobCast.centivis(song.cost);
        }
        Resolved bolt = null;
        int colour = 0x9966FF;
        if (headstock.getItem() instanceof CastingBracelet) {
            UkuleleGraftCast.Plan plan = UkuleleGraftCast.planCore(registries, strumFocus, headstock, null, message -> { });
            if (plan != null && plan.graft()) {
                int boltCost = BasesMobCast.centivis(UkuleleCasting.discounted(plan.summary().vis(), plan.spell(), registries));
                colour = FocusItems.color(plan.focus(), registries) & 0xFFFFFF;
                bolt = new Resolved(plan.spell(), plan.focus(), boltCost, colour);
                cost += boltCost;
            }
        }
        UkuleleResolved resolved = new UkuleleResolved(songs, bolt, cost, colour);
        return resolved.runnable() ? resolved : null;
    }

    public static final class UkuleleType implements CastMoveType<UkuleleSpec> {
        private static UkuleleResolved resolve(Mob mob) {
            BasesMobCast.Items items = BasesMobCast.itemsOf(mob);
            return resolveUkulele(mob.level().registryAccess(), items.instrument(), items.main(), items.off(), items.bracelet());
        }

        @Override
        public MapCodec<UkuleleSpec> codec() {
            return UkuleleSpec.CODEC;
        }

        @Override
        public boolean canRun(Mob mob, UkuleleSpec spec, LivingEntity target) {
            return resolve(mob) != null;
        }

        @Override
        public int telegraphTicks(UkuleleSpec spec) {
            return BasesMobCast.UKULELE_TELEGRAPH_TICKS;
        }

        @Override
        public int costCentivis(Mob mob, UkuleleSpec spec) {
            UkuleleResolved r = resolve(mob);
            return r == null ? -1 : r.cost();
        }

        @Override
        public int colour(Mob mob, UkuleleSpec spec) {
            UkuleleResolved r = resolve(mob);
            return r == null ? 0x9966FF : r.colour();
        }

        @Override
        public void run(Mob mob, UkuleleSpec spec, LivingEntity target, CastBudget budget) {
            UkuleleResolved r = resolve(mob);
            if (r == null || !(mob.level() instanceof ServerLevel level) || !budget.pay(r.cost())) {
                return;
            }
            for (UkuleleVariant song : r.songs()) {
                UkuleleEffects.runOnce(level, mob, song);
            }
            if (r.bolt() != null) {
                BasesMobCast.cast(mob, r.bolt().focus(), r.bolt().spell(), target, spec.power());
            }
        }
    }

    // ------------------------------------------------------------------ dual

    public record DualSpec(float power) implements MoveSpec {
        public static final MapCodec<DualSpec> CODEC = powerCodec(DualSpec::new, DualSpec::power);

        @Override
        public CastMoveType<?> type() {
            return DUAL.get();
        }
    }

    /**
     * The held caster's spell grafted with the bracelet's tone ({@code DualGraftCast.buildGraft}), at the main spell style's share of the vis (DualGraftCast.visShare)
     * and the held caster's price factor. The player's research gate and its "an instant main-hand focus never combines" rule are not asked.
     */
    @Nullable
    public static Resolved resolveDual(HolderLookup.Provider registries, ItemStack main, ItemStack bracelet) {
        if (!(main.getItem() instanceof FocusCaster caster) || !(bracelet.getItem() instanceof CastingBracelet item)) {
            return null;
        }
        ItemStack mainFocus = caster.socketedFocus(main);
        ItemStack tone = item.socketedFocus(bracelet);
        if (!FocusItems.isFocus(mainFocus) || !FocusItems.isFocus(tone)) {
            return null;
        }
        Spell mainSpell = Spells.spellOf(mainFocus);
        Spell toneSpell = Spells.spellOf(tone);
        if (mainSpell == null || toneSpell == null || !BraceletGraft.hasEffect(toneSpell, registries)) {
            return null;
        }
        if (mainSpell.style() == CastStyle.INSTANT) {
            return null;   // as the player path (DualGraftCast.press): an instant main-hand focus never combines
        }
        DualGraftCast.Built built = DualGraftCast.buildGraft(mainFocus, mainSpell, tone, toneSpell, registries, null);
        if (built.failure() != null || !built.summary().valid()) {
            return null;
        }
        ItemStack focus = mainFocus.copy();
        Spells.setSpell(focus, built.graft());
        // priced per main-spell style, exactly as the player's dual (user, 2026-12-01)
        float share = DualGraftCast.visShare(mainFocus, mainSpell, registries, null);
        int cost = BasesMobCast.centivis(built.summary().vis() * share * BraceletCasting.priceFactor(main));
        return new Resolved(built.graft(), focus, cost, FocusItems.color(tone, registries) & 0xFFFFFF);
    }

    public static final class DualType implements CastMoveType<DualSpec> {
        private static Resolved resolve(Mob mob) {
            BasesMobCast.Items items = BasesMobCast.itemsOf(mob);
            return resolveDual(mob.level().registryAccess(), items.main(), items.bracelet());
        }

        @Override
        public MapCodec<DualSpec> codec() {
            return DualSpec.CODEC;
        }

        @Override
        public boolean canRun(Mob mob, DualSpec spec, LivingEntity target) {
            return resolve(mob) != null;
        }

        @Override
        public int telegraphTicks(DualSpec spec) {
            return BasesMobCast.DUAL_TELEGRAPH_TICKS;
        }

        @Override
        public int costCentivis(Mob mob, DualSpec spec) {
            Resolved r = resolve(mob);
            return r == null ? -1 : r.cost();
        }

        @Override
        public int colour(Mob mob, DualSpec spec) {
            Resolved r = resolve(mob);
            return r == null ? 0x9966FF : r.colour();
        }

        @Override
        public void run(Mob mob, DualSpec spec, LivingEntity target, CastBudget budget) {
            Resolved r = resolve(mob);
            if (r == null || !budget.pay(r.cost())) {
                return;
            }
            BasesMobCast.cast(mob, r.focus(), r.spell(), target, spec.power());
        }
    }
}
