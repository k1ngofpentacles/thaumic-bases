package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Refuses a graft of a tone focus onto a main-hand caster (dual casting), e.g. Concilium's shield foci. Register with
 * {@link BraceletApi#registerGraftGate}.
 */
@FunctionalInterface
public interface BraceletGraftGate {
    /** The refusal to show on the action bar, or null to let the graft go ahead. Nothing is cast or spent on a refusal. */
    @Nullable
    Component refuse(ServerPlayer player, ItemStack toneFocus);
}
