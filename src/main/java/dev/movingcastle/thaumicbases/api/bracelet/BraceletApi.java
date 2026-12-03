package dev.movingcastle.thaumicbases.api.bracelet;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * The casting-bracelet API. Any mod registers its bracelets with {@link #register} from its own mod construction; Thaumic
 * Bases wires the fixed wand parts, the Curios slot, the cast key, the radial and the rendering for every registered kind.
 */
public final class BraceletApi {
    private static final ResourceLocation ROD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/wand_rod_greatwood.png");
    private static final Map<BraceletKind, Entry> KINDS = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final List<BraceletStance> STANCES = new CopyOnWriteArrayList<>();
    private static final List<BraceletCastGate> GATES = new CopyOnWriteArrayList<>();
    private static final List<BraceletGraftGate> GRAFT_GATES = new CopyOnWriteArrayList<>();

    private record Entry(DeferredItem<CastingBracelet> item, DeferredHolder<WandRod, WandRod> rod) {
    }

    private BraceletApi() {
    }

    /**
     * Registers the item {@code <ns>:<path>_bracelet} and the wand rod {@code <ns>:bracelet_<path>} in the caller's registers
     * (the namespace is the registers' own). Call it from the caller's mod construction, only for kinds that exist in this
     * game. The rod has no item, so it never shows up in wand assembly; it is a wand rod, not a staff, so a bracelet fits the
     * Arcane Workbench's wand slot.
     */
    public static DeferredItem<CastingBracelet> register(DeferredRegister.Items items, DeferredRegister<WandRod> rods,
                                                         BraceletKind kind) {
        DeferredHolder<WandRod, WandRod> rod = rods.register("bracelet_" + kind.id().getPath(),
                () -> new WandRod(kind.capacity(), 1, ROD_TEXTURE, kind.recharge(), kind.glow(), false, false));
        DeferredItem<CastingBracelet> item = items.register(kind.itemPath(),
                () -> new CastingBracelet(new Item.Properties().stacksTo(1).rarity(kind.rarity()), kind));
        KINDS.put(kind, new Entry(item, rod));
        return item;
    }

    /** Every registered kind, in registration order. */
    public static List<BraceletKind> kinds() {
        synchronized (KINDS) {
            return new ArrayList<>(KINDS.keySet());
        }
    }

    @Nullable
    public static BraceletKind kindOf(ItemStack stack) {
        return stack.getItem() instanceof CastingBracelet bracelet ? bracelet.kind() : null;
    }

    public static boolean isBracelet(ItemStack stack) {
        return stack.getItem() instanceof CastingBracelet;
    }

    /** The first bracelet in the entity's Curios slots, else one in the off hand, else empty. */
    public static ItemStack worn(@Nullable LivingEntity entity) {
        return BraceletCasting.worn(entity);
    }

    /** The first bracelet in the entity's Curios slots, or empty. */
    public static ItemStack curio(LivingEntity entity) {
        return BraceletCasting.curio(entity);
    }

    /** The bracelet the cast key uses: the main-hand one while a {@link BraceletStance} applies, else {@link #worn}. */
    public static ItemStack caster(@Nullable LivingEntity entity) {
        return BraceletCasting.caster(entity);
    }

    /** Whether a registered stance applies to the entity and the main hand holds a bracelet. */
    public static boolean inStance(@Nullable LivingEntity entity) {
        return BraceletCasting.mainHandStance(entity);
    }

    /** The bracelet whose cast runs on this thread, or empty. */
    public static ItemStack casting() {
        return BraceletCasting.casting();
    }

    /** One token per volley while its casts run, or null outside a volley. */
    @Nullable
    public static Object volleyToken() {
        return BraceletCasting.volleyToken();
    }

    /** Stops a keyed (held) channel, as when the focus changes. */
    public static void cancel(ServerPlayer player) {
        BraceletCasting.cancel(player);
    }

    /** What the cast key's press does on the server; the cast-key payload calls this. */
    public static void press(ServerPlayer player) {
        BraceletCasting.press(player);
    }

    /** What the cast key's release does on the server; the cast-key payload calls this. */
    public static void release(ServerPlayer player) {
        BraceletCasting.release(player);
    }

    /**
     * A mob's press (Thaumic Bases B1): casts the tone of its bracelet (kit loadout, else worn) once at {@code target}, paid from {@code budget}
     * ({@code ceil(vis * 100 - 1e-4)} centivis). No research, chat, cooldown or state. False when nothing was cast (no bracelet, no valid
     * spell, or the budget is short; nothing is paid then).
     */
    public static boolean press(net.minecraft.world.entity.Mob mob, LivingEntity target,
                                dev.movingcastle.castlelib.mobcast.CastBudget budget) {
        return dev.movingcastle.thaumicbases.mobcast.BasesMoveTypes.castBracelet(mob, target, budget, 1.0F);
    }

    /** A mob's release: does nothing today, a mob's press is one shot. Exists for symmetry with the player's. */
    public static void release(net.minecraft.world.entity.Mob mob) {
    }

    /** A mob's cancel: does nothing today, a mob's press keeps no state. Exists for symmetry with the player's. */
    public static void cancel(net.minecraft.world.entity.Mob mob) {
    }

    /** Thread-safe; call in common setup. */
    public static void addStance(BraceletStance stance) {
        STANCES.add(stance);
    }

    /** Thread-safe; call in common setup. */
    public static void addCastGate(BraceletCastGate gate) {
        GATES.add(gate);
    }

    /** Thread-safe; call in common setup. Asked by the dual graft (U-3 B2), not by the ukulele graft. */
    public static void registerGraftGate(BraceletGraftGate gate) {
        GRAFT_GATES.add(gate);
    }

    /** The first non-null refusal of a graft of this tone focus, or null when none refuses (server). */
    @Nullable
    public static Component graftRefusal(ServerPlayer player, ItemStack toneFocus) {
        for (BraceletGraftGate gate : GRAFT_GATES) {
            Component refusal = gate.refuse(player, toneFocus);
            if (refusal != null) {
                return refusal;
            }
        }
        return null;
    }

    /** Whether the cast key's own cooldown is running (separate from the host's right-click cooldown). */
    public static boolean onCooldown(LivingEntity entity) {
        return BraceletCasting.onCooldown(entity);
    }

    /** Ticks left on the cast key's own cooldown, 0 if ready. */
    public static int cooldown(LivingEntity entity) {
        return BraceletCasting.cooldown(entity);
    }

    /** Sets the cast key's own cooldown (0 clears); the owner's client is told. */
    public static void setCooldown(LivingEntity entity, int ticks) {
        BraceletCasting.setCooldown(entity, ticks);
    }

    /** Server: whether a cast-key channel (or charge) is held right now. */
    public static boolean vChannelling(LivingEntity entity) {
        return BraceletCasting.vChannelling(entity);
    }

    /**
     * Server side: the spell the cast key's held cast is casting right now (an off-hand hold's planned spell, the graft with Amplify or the
     * wand's own; or a bracelet's own hold: its focus's spell), or null when nothing is held. What Concilium's five-channel check reads.
     */
    @Nullable
    public static com.leclowndu93150.thaumaturge.api.spell.Spell vSpell(LivingEntity entity) {
        return BraceletCasting.vSpell(entity);
    }

    /**
     * True on this thread while an off-hand wand cast's Pre event and execution run. Concilium reads it so its five-channel guard does not
     * cancel the cast key's own off-hand pulses.
     */
    public static boolean offhandCasting() {
        return dev.movingcastle.thaumicbases.bracelet.OffhandWandCast.castingNow();
    }

    /**
     * The off-hand host wand (with a focus socketed, not a bracelet) the cast key casts through (0.16.0), else {@link ItemStack#EMPTY}. Empty
     * too while a main-hand stance (the drum's) takes the key.
     */
    public static ItemStack offhandWand(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        return dev.movingcastle.thaumicbases.bracelet.OffhandWandCast.wand(entity);
    }

    /** The main-hand caster stack while the entity is using it, else {@link ItemStack#EMPTY}. */
    public static ItemStack mainCaster(LivingEntity entity) {
        return BraceletCasting.mainCaster(entity);
    }

    // ------------------------------------------------------------------ internal

    /** The applying stance with the highest priority (ties: first registered), or null. */
    @Nullable
    public static BraceletStance stanceOf(@Nullable LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        BraceletStance best = null;
        for (BraceletStance stance : STANCES) {
            if (stance.applies(entity) && (best == null || stance.priority() > best.priority())) {
                best = stance;
            }
        }
        return best;
    }

    public static List<BraceletCastGate> gates() {
        return GATES;
    }

    /** Each registered bracelet's fixed wand parts: its own rod (capacity, recharge) and the Thaumaturge cap of its kind. */
    public static void defaultComponents(ModifyDefaultComponentsEvent event) {
        List<Map.Entry<BraceletKind, Entry>> all;
        synchronized (KINDS) {
            all = new ArrayList<>(KINDS.entrySet());
        }
        for (Map.Entry<BraceletKind, Entry> e : all) {
            BraceletKind kind = e.getKey();
            WandCap cap = TTWandParts.caps().get(kind.cap());
            if (cap == null) {
                throw new IllegalStateException("Missing wand cap " + kind.cap() + " for " + kind.itemPath());
            }
            WandParts parts = new WandParts(cap, e.getValue().rod().get(), false);
            event.modify(e.getValue().item().get(), builder -> builder.set(TTDataComponents.WAND_PARTS.get(), parts));
        }
    }
}
