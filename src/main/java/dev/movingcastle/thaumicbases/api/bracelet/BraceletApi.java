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

    /** Thread-safe; call in common setup. */
    public static void addStance(BraceletStance stance) {
        STANCES.add(stance);
    }

    /** Thread-safe; call in common setup. */
    public static void addCastGate(BraceletCastGate gate) {
        GATES.add(gate);
    }

    // ------------------------------------------------------------------ internal

    /** The first stance that applies to the entity, or null. */
    @Nullable
    public static BraceletStance stanceOf(@Nullable LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        for (BraceletStance stance : STANCES) {
            if (stance.applies(entity)) {
                return stance;
            }
        }
        return null;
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
