package dev.movingcastle.thaumicbases.api.bracelet;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

/**
 * The graft (design ukulele-bracelet-design P2, A; moved here for dual casting, U-3 B2): the aim spell's deliveries, modifiers and flow parts
 * with its effects dropped, and under every delivery chain end the tone spell's effects (each with its own subtree). The ukulele's headstock
 * is the aim and its strumming focus the tone; in dual casting the main-hand caster's spell is the aim and the worn bracelet's the tone.
 * Pure; the kind of a part is a function so the tests can run it without a registry.
 * <p>
 * Where the strumming effects go: a chain end is a delivery with no delivery below it. Inside it, the first dropped headstock effect (in tree
 * order) is replaced by the strumming effects, so a modifier that sat above the headstock effect now sits above the strumming ones; a chain
 * end that had no effect gets them as direct children. Other headstock effects are dropped; a non-delivery node left with no children
 * because its effects were dropped is dropped too. Strumming effects are the topmost EFFECT nodes of the strumming spell at any depth, each
 * with its whole subtree.
 */
public final class BraceletGraft {
    private BraceletGraft() {
    }

    @Nullable
    public static Spell build(Spell headstock, Spell strumming, HolderLookup.Provider registries) {
        return build(headstock, strumming, key -> Spells.part(registries, key).map(SpellPart::kind).orElse(null));
    }

    /** The graft spell, or null when either side yields nothing to cast (no delivery path, no effect). */
    @Nullable
    public static Spell build(Spell headstock, Spell strumming, Function<ResourceKey<SpellPart>, SpellPartKind> kinds) {
        List<SpellNode> effects = new ArrayList<>();
        collectEffects(strumming.root(), kinds, effects);
        if (effects.isEmpty()) {
            return null;
        }
        boolean[] delivered = new boolean[1];
        List<SpellNode> children = new ArrayList<>();
        for (SpellNode child : headstock.root().children()) {
            children.addAll(walk(child, null, effects, kinds, delivered));
        }
        if (!delivered[0] || children.isEmpty()) {
            return null;
        }
        return new Spell(headstock.style(), headstock.root().withChildren(children));
    }

    /** Whether the spell holds an EFFECT node. */
    public static boolean hasEffect(Spell spell, HolderLookup.Provider registries) {
        return hasEffect(spell, key -> Spells.part(registries, key).map(SpellPart::kind).orElse(null));
    }

    /** Whether the spell holds an EFFECT node. */
    public static boolean hasEffect(Spell spell, Function<ResourceKey<SpellPart>, SpellPartKind> kinds) {
        List<SpellNode> out = new ArrayList<>();
        collectEffects(spell.root(), kinds, out);
        return !out.isEmpty();
    }

    private static void collectEffects(SpellNode node, Function<ResourceKey<SpellPart>, SpellPartKind> kinds, List<SpellNode> out) {
        if (kinds.apply(node.part()) == SpellPartKind.EFFECT) {
            out.add(node);
            return;
        }
        for (SpellNode child : node.children()) {
            collectEffects(child, kinds, out);
        }
    }

    private static boolean hasDeliveryBelow(SpellNode node, Function<ResourceKey<SpellPart>, SpellPartKind> kinds) {
        for (SpellNode child : node.children()) {
            if (kinds.apply(child.part()) == SpellPartKind.DELIVERY || hasDeliveryBelow(child, kinds)) {
                return true;
            }
        }
        return false;
    }

    /** {@code end}: the replacement state of the chain end this node sits in, or null outside one. */
    private static List<SpellNode> walk(SpellNode node, @Nullable boolean[] end, List<SpellNode> effects,
                                        Function<ResourceKey<SpellPart>, SpellPartKind> kinds, boolean[] delivered) {
        SpellPartKind kind = kinds.apply(node.part());
        if (kind == SpellPartKind.EFFECT) {
            if (end != null && !end[0]) {
                end[0] = true;
                return effects;
            }
            return List.of();
        }
        boolean isEnd = kind == SpellPartKind.DELIVERY && !hasDeliveryBelow(node, kinds);
        boolean[] state = isEnd ? new boolean[1] : (kind == SpellPartKind.DELIVERY ? null : end);
        if (kind == SpellPartKind.DELIVERY) {
            delivered[0] = true;
        }
        List<SpellNode> children = new ArrayList<>();
        for (SpellNode child : node.children()) {
            children.addAll(walk(child, state, effects, kinds, delivered));
        }
        if (isEnd && !state[0]) {
            children.addAll(effects);
        }
        if (kind != SpellPartKind.DELIVERY && children.isEmpty() && !node.children().isEmpty()) {
            return List.of();
        }
        return List.of(node.withChildren(children));
    }
}
