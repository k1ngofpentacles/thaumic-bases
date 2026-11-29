package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The Activation focus' bound block as the original showed it: X, Y, Z and the dimension, on any stack carrying the component. */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class ActivationTooltip {
    private ActivationTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        GlobalPos bound = event.getItemStack().get(TBDataComponents.ACTIVATION_TARGET.get());
        if (bound == null) {
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.thaumicbases.activation.x", bound.pos().getX()));
        event.getToolTip().add(Component.translatable("tooltip.thaumicbases.activation.y", bound.pos().getY()));
        event.getToolTip().add(Component.translatable("tooltip.thaumicbases.activation.z", bound.pos().getZ()));
        event.getToolTip().add(Component.translatable("tooltip.thaumicbases.activation.dim", bound.dimension().location().toString()));
    }
}
