package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.RevolverItem;
import dev.movingcastle.thaumicbases.network.OpenRevolverPayload;
import dev.movingcastle.thaumicbases.revolver.RevolverUpgrade;
import dev.movingcastle.thaumicbases.revolver.Revolvers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The revolver's client side that is not drawing (Thaumic Bases 1.3.1710.4 {@code RevolverEvents}): sneaking with it in the main hand hides the crosshair and
 * narrows the view to {@code 0.9 / (Accuracy + 1)}; sneaking and pressing attack opens the jar menu instead of swinging.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class RevolverClient {
    private RevolverClient() {
    }

    private static boolean aiming(Player player) {
        return player != null && player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof RevolverItem;
    }

    /** Sneak and attack with the revolver in hand: the swing and the block break are cancelled and the server is asked to open the menu. */
    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isAttack() && event.getHand() == InteractionHand.MAIN_HAND && Minecraft.getInstance().screen == null && aiming(player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new OpenRevolverPayload());
        }
    }

    @SubscribeEvent
    public static void zoom(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        if (aiming(player)) {
            int accuracy = Revolvers.level(player.getMainHandItem(), RevolverUpgrade.ACCURACY);
            event.setNewFovModifier(event.getNewFovModifier() * 0.9F / (accuracy + 1));
        }
    }

    @SubscribeEvent
    public static void crosshair(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && aiming(Minecraft.getInstance().player)) {
            event.setCanceled(true);
        }
    }
}
