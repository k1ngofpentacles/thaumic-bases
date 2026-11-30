package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.entity.AbstractLinkerBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * {@code onWandRightClick} of {@code TileNodeLinker} and {@code TileAuraLinker}: the first click stores the receiver on the wand (the data component
 * {@code link_pending}); the second click, on a device of the same kind, gives the receiver its link to the clicked device (the transmitter) and clears the
 * component. Like the original, a second click whose stored device is gone or of another kind does nothing and keeps the stored position.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class LinkerWand {
    private LinkerWand() {
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack wand = event.getItemStack();
        Level level = event.getLevel();
        if (!(wand.getItem() instanceof ItemWand) || !(level.getBlockState(event.getPos()).getBlock() instanceof TBLinkerBlock)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer player) {
            click(level, event.getPos(), wand, player);
        }
    }

    /** One wand click on a device; public for the pack test. Returns true when a link was made. */
    public static boolean click(Level level, BlockPos pos, ItemStack wand, ServerPlayer player) {
        GlobalPos pending = wand.get(TBDataComponents.LINK_PENDING.get());
        if (pending == null) {
            wand.set(TBDataComponents.LINK_PENDING.get(), GlobalPos.of(level.dimension(), pos));
            player.displayClientMessage(Component.translatable("message.thaumicbases.link_started"), false);
            return false;
        }
        if (pending.dimension() == level.dimension() && level.isLoaded(pending.pos())
                && level.getBlockEntity(pending.pos()) instanceof AbstractLinkerBlockEntity receiver
                && level.getBlockEntity(pos) != null && level.getBlockEntity(pos).getClass() == receiver.getClass()) {
            receiver.setLink(pos);
            wand.remove(TBDataComponents.LINK_PENDING.get());
            player.displayClientMessage(Component.translatable("message.thaumicbases.link_established"), false);
            return true;
        }
        if (!(pending.dimension() == level.dimension() && level.isLoaded(pending.pos())
                && level.getBlockEntity(pending.pos()) instanceof AbstractLinkerBlockEntity)) {
            // D3 fix: the original kept a stale receiver on the wand for good (the wand stuck); a stale one now restarts the link here
            wand.set(TBDataComponents.LINK_PENDING.get(), GlobalPos.of(level.dimension(), pos));
            player.displayClientMessage(Component.translatable("message.thaumicbases.link_started"), false);
        }
        return false;
    }
}
