package dev.movingcastle.thaumicbases.ukulele;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletGraft;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

/**
 * The ukulele's graft: the headstock spell is the aim, the strumming focus the tone. The combine itself is {@link BraceletGraft} (shared with
 * the dual graft, U-3 B2); this class only keeps the ukulele's names.
 */
public final class UkuleleGraft {
    private UkuleleGraft() {
    }

    @Nullable
    public static Spell build(Spell headstock, Spell strumming, HolderLookup.Provider registries) {
        return BraceletGraft.build(headstock, strumming, registries);
    }

    /** The graft spell, or null when either side yields nothing to cast (no delivery path, no effect). */
    @Nullable
    public static Spell build(Spell headstock, Spell strumming, Function<ResourceKey<SpellPart>, SpellPartKind> kinds) {
        return BraceletGraft.build(headstock, strumming, kinds);
    }

    /** Whether the spell holds an EFFECT node. */
    public static boolean hasEffect(Spell spell, Function<ResourceKey<SpellPart>, SpellPartKind> kinds) {
        return BraceletGraft.hasEffect(spell, kinds);
    }
}
