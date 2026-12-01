package dev.movingcastle.thaumicbases.ukulele;

import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStance;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStanceCast;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The ukulele stance (U-2): a casting bracelet in the main hand, the Magical Ukulele in the off hand. Common, pure reads of the player (the
 * client calls them too). Also the song helpers: which {@code thaumicbases:song_*} parts a focus holds. Design: ukulele-bracelet-design P9.
 */
public final class UkuleleStance {
    private static final String SONG_PREFIX = "song_";

    private UkuleleStance() {
    }

    /** Using a Magical Ukulele from either hand. */
    public static boolean isPlaying(@Nullable LivingEntity entity) {
        return entity != null && entity.isUsingItem() && entity.getUseItem().getItem() instanceof UkuleleItem;
    }

    /** Main hand a casting bracelet, off hand the ukulele. */
    public static boolean inStance(@Nullable LivingEntity entity) {
        return entity != null && entity.getMainHandItem().getItem() instanceof CastingBracelet
                && entity.getOffhandItem().getItem() instanceof UkuleleItem;
    }

    public static HumanoidArm strummingArm(Player player) {
        return player.getMainArm();
    }

    public static HumanoidArm frettingArm(Player player) {
        return player.getMainArm().getOpposite();
    }

    /** The main-hand bracelet, or empty. */
    public static ItemStack strummingBracelet(Player player) {
        ItemStack main = player.getMainHandItem();
        return main.getItem() instanceof CastingBracelet ? main : ItemStack.EMPTY;
    }

    /** The Curios bracelet, or empty. */
    public static ItemStack headstockBracelet(Player player) {
        return BraceletApi.curio(player);
    }

    /** The focus socketed in the strumming bracelet, or empty. */
    public static ItemStack strummingFocus(Player player) {
        ItemStack bracelet = strummingBracelet(player);
        return bracelet.getItem() instanceof CastingBracelet item ? item.socketedFocus(bracelet) : ItemStack.EMPTY;
    }

    /** The first song part in the strumming bracelet's focus spell, else SIMPLE (the tune and the note colour follow it). */
    public static UkuleleVariant currentSong(Player player) {
        List<UkuleleVariant> songs = songsOf(strummingFocus(player));
        return songs.isEmpty() ? UkuleleVariant.SIMPLE : songs.get(0);
    }

    /** The song part's variant, or null when the part is not a song. */
    @Nullable
    public static UkuleleVariant songVariant(ResourceLocation part) {
        if (!ThaumicBases.MODID.equals(part.getNamespace()) || !part.getPath().startsWith(SONG_PREFIX)) {
            return null;
        }
        String id = part.getPath().substring(SONG_PREFIX.length());
        for (UkuleleVariant v : UkuleleVariant.values()) {
            if (v != UkuleleVariant.SIMPLE && v.id.equals(id)) {
                return v;
            }
        }
        return null;
    }

    public static boolean isSong(ResourceLocation part) {
        return songVariant(part) != null;
    }

    /** The distinct variants of the song parts in a focus spell, in tree order (pre-order). */
    public static List<UkuleleVariant> songsOf(ItemStack focus) {
        if (focus == null || focus.isEmpty()) {
            return List.of();
        }
        Spell spell = Spells.spellOf(focus);
        return spell == null ? List.of() : songsOf(spell);
    }

    public static List<UkuleleVariant> songsOf(Spell spell) {
        List<UkuleleVariant> out = new ArrayList<>(2);
        collect(spell.root(), out);
        return out;
    }

    private static void collect(SpellNode node, List<UkuleleVariant> out) {
        UkuleleVariant v = songVariant(node.part().location());
        if (v != null && !out.contains(v)) {
            out.add(v);
        }
        for (SpellNode child : node.children()) {
            collect(child, out);
        }
    }

    /** Registered from {@code ThaumicBases} at common setup. A stance cast already runs on plain terms ({@code BraceletCasting}). */
    public static final BraceletStance STANCE = new BraceletStance() {
        @Override
        public boolean applies(LivingEntity entity) {
            return inStance(entity);
        }

        @Override
        public boolean allow(ServerPlayer player, ItemStack focus) {
            Spell spell = Spells.spellOf(focus);
            if (spell != null && spell.style() == CastStyle.CHARGED && isPlaying(player)) {
                player.displayClientMessage(Component.translatable("message.thaumicbases.no_charge_while_playing")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
                return false;
            }
            return true;
        }

        /** While playing (or while a graft channel still runs, so it can end): the graft cast; otherwise the plain stance cast. */
        @Override
        public BraceletStanceCast override(ServerPlayer player, ItemStack bracelet) {
            return isPlaying(player) || UkuleleGraftCast.active(player) ? UkuleleGraftCast.INSTANCE : null;
        }
    };

    /** The hand the ukulele is played from, or null. */
    @Nullable
    public static InteractionHand playingHand(LivingEntity entity) {
        return isPlaying(entity) ? entity.getUsedItemHand() : null;
    }
}
