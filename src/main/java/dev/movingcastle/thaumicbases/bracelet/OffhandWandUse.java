package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * OH9 and OH10 (user, 2026-12-01): right-click casts nothing from an off-hand wand with a focus; the cast key is its only cast. The right-click
 * use is cancelled with a PASS result (both sides), so {@code ItemWand.use} never runs for it. Left alone: sneaking (the host's use stays
 * reachable), and a host node in view (the wand's node tapping). The node test is our own pick, as the host's is private.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class OffhandWandUse {
    private OffhandWandUse() {
    }

    @SubscribeEvent
    public static void rightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.OFF_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (!(stack.getItem() instanceof ItemWand wand) || stack.getItem() instanceof CastingBracelet
                || !FocusItems.isFocus(wand.socketedFocus(stack)) || player.isShiftKeyDown()) {
            return;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockEntity(block.getBlockPos()) instanceof BlockEntityNode) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.PASS);
    }
}
