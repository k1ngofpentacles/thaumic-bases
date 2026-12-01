package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import dev.movingcastle.thaumicbases.ukulele.UkuleleEffects;
import dev.movingcastle.thaumicbases.ukulele.UkuleleStance;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The Magical Ukulele and its eight variants (1.8.9 {@code ItemUkulele}). Held use lasts until released (no use animation); while it is
 * played the music and notes are client-side ({@code client/UkuleleClient}) and the variant's effect runs on the server through
 * {@link UkuleleEffects}. Vis is the host's rechargeable pool (decision D4 A): the recharge pedestal and the vis amulet fill it, and it
 * draws 1 vis from the aura every 5 ticks while in the hotbar or off hand (the original's step), when it has room.
 */
public final class UkuleleItem extends Item {
    /** Use duration: held for an hour, which the original's Integer.MAX_VALUE stood for (releasing ends it). */
    public static final int USE_TICKS = 72000;
    /** Ticks between self-recharge draws and the vis taken each time (the original's 5 and its base charge rate of 1 here). */
    public static final int RECHARGE_INTERVAL = 5;
    public static final int RECHARGE_VIS = 1;

    public UkuleleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level instanceof ServerLevel server && entity instanceof Player player) {
            play(server, player, stack, remaining);
        }
    }

    /**
     * Plain play (no graft): each song in the strumming bracelet's focus runs its area effect on its own interval, paid from this ukulele.
     * No bracelet in the main hand, no focus or no song: music only.
     */
    public static void play(ServerLevel level, Player player, ItemStack stack, int remaining) {
        for (UkuleleVariant song : UkuleleStance.songsOf(UkuleleStance.strummingFocus(player))) {
            UkuleleEffects.run(level, player, stack, song, remaining);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!level.isClientSide()) {
            UkuleleEffects.releaseResistance(stack);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() && slot < 9 && entity instanceof Player player && player.tickCount % RECHARGE_INTERVAL == 0) {
            RechargeAccess.drawFromAura(level, stack, player.blockPosition(), player, RECHARGE_VIS);
        }
    }

    /**
     * Client, looks only: the held ukulele does not dip and come back (the hand's re-equip animation) each time its vis changes, which
     * happens every few ticks while it is played or recharges. Changing slot or item still plays it.
     */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumicbases.simple_ukulele.desc").withStyle(ChatFormatting.GRAY));
    }
}
