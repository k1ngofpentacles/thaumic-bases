package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.RevolverItem;
import dev.movingcastle.thaumicbases.menu.RevolverMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The player sneaked and pressed attack with the revolver in the main hand (the original: the sneaking swing with the player's own container open).
 * The server checks all of that again and opens the jar menu.
 */
public record OpenRevolverPayload() implements CustomPacketPayload {
    public static final Type<OpenRevolverPayload> TYPE = new Type<>(ThaumicBases.id("open_revolver"));
    public static final StreamCodec<ByteBuf, OpenRevolverPayload> STREAM_CODEC = StreamCodec.unit(new OpenRevolverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenRevolverPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.isShiftKeyDown()
                    && player.containerMenu instanceof InventoryMenu && player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof RevolverItem) {
                int slot = player.getInventory().selected;
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> new RevolverMenu(id, inv, slot),
                        Component.translatable("item.thaumicbases.revolver")), buf -> buf.writeVarInt(slot));
            }
        });
    }
}
