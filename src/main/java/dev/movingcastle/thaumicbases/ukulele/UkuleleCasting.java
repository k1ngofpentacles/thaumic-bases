package dev.movingcastle.thaumicbases.ukulele;

import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.spell.engine.SpellAnalyzer;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * U-2: the song gate, the ukulele battery and the song discount, all on {@link SpellCastEvent.Pre} (server).
 * <p>
 * Order of the {@code Pre} listeners: the gate runs first (HIGHEST) and cancels a song spell cast by anyone not playing; the host's
 * affordability check on the casting wand or bracelet has already happened before {@code Pre}. {@code BraceletCasting.discount} (2/3 for
 * a worn bracelet; stance casts skip it) runs at NORMAL; the battery runs after it (LOW), so the ukulele pays a cost the bracelet has
 * already cheapened.
 * <p>
 * The song discount: {@code DISCOUNT x} the songs' share of the spell's vis, taken off the cost when the ukulele's store pays anything.
 * A node's share of vis is {@code complexity x 0.2 x (k + 1) / 2 + nodeVis}, the analyzer's own terms ({@code SpellAnalyzer.run} and
 * {@code visit}: k is the part's occurrence count, 1 for the first); the spell's {@code visMultiplier} scales every node alike so it drops
 * out of the share.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class UkuleleCasting {
    /** The song discount: a quarter of the songs' share of the cost (the user's decision, ukulele-bracelet-decisions). */
    public static final float SONG_DISCOUNT = 0.25F;

    private UkuleleCasting() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void gate(SpellCastEvent.Pre event) {
        if (UkuleleStance.songsOf(event.spell()).isEmpty() || UkuleleStance.isPlaying(event.caster())) {
            return;
        }
        event.setCanceled(true);
        if (event.caster() instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.thaumicbases.song_needs_ukulele")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void battery(SpellCastEvent.Pre event) {
        if (!(event.caster() instanceof Player player) || player.level().isClientSide() || !UkuleleStance.isPlaying(player)
                || player.getAbilities().instabuild || event.visCost() <= 0.0F) {
            return;
        }
        ItemStack ukulele = player.getUseItem();
        int stored = RechargeAccess.storedVis(ukulele);
        if (stored <= 0) {
            return;
        }
        float share = songShare(event.spell(), player.level().registryAccess());
        float cost = event.visCost() * (1.0F - SONG_DISCOUNT * share);
        int pay = Math.min(stored, (int) Math.ceil(cost));
        if (pay > 0 && RechargeAccess.spendVis(ukulele, pay)) {
            event.setVisCost(Math.max(0.0F, cost - pay));
        }
    }

    /** A cost in vis with the song discount taken off: {@code vis * (1 - SONG_DISCOUNT * songShare)} (the player's ukulele payment and the mob's). */
    public static float discounted(float vis, Spell spell, HolderLookup.Provider registries) {
        return vis * (1.0F - SONG_DISCOUNT * songShare(spell, registries));
    }

    /** The songs' share (0..1) of the spell's vis, by the analyzer's own terms. */
    public static float songShare(Spell spell, HolderLookup.Provider registries) {
        float[] sums = new float[2];   // [song, all]
        walk(spell.root(), registries, new HashMap<>(), sums);
        return sums[1] <= 0.0F ? 0.0F : sums[0] / sums[1];
    }

    private static void walk(SpellNode node, HolderLookup.Provider registries, Map<ResourceKey<SpellPart>, Integer> counts, float[] sums) {
        if (!node.part().equals(Spell.ORIGIN)) {
            SpellPart part = Spells.part(registries, node.part()).orElse(null);
            if (part != null) {
                int count = counts.merge(node.part(), 1, Integer::sum);
                float vis = SpellAnalyzer.nodeComplexity(node, part, registries) * SpellAnalyzer.VIS_PER_COMPLEXITY * (count + 1) / 2.0F
                        + SpellAnalyzer.nodeVis(node, part, registries);
                sums[1] += vis;
                if (UkuleleStance.isSong(node.part().location())) {
                    sums[0] += vis;
                }
            }
        }
        for (SpellNode child : node.children()) {
            walk(child, registries, counts, sums);
        }
    }
}
