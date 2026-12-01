package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to the owner: a second off-hand bracelet was bounced back (Q3b, {@code BraceletEquipRefusedEvent}). The client handler calls
 * {@code DualCastFx.equipRefused(player, line)} with {@code message.thaumicbases.bracelet_equip_refused}. Carries nothing.
 */
public record BraceletEquipRefusedPayload() implements CustomPacketPayload {
    public static final Type<BraceletEquipRefusedPayload> TYPE = new Type<>(ThaumicBases.id("bracelet_equip_refused"));
    public static final StreamCodec<ByteBuf, BraceletEquipRefusedPayload> STREAM_CODEC = StreamCodec.unit(new BraceletEquipRefusedPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BraceletEquipRefusedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof LocalPlayer player) {
                dev.movingcastle.thaumicbases.client.DualCastFx.equipRefused(player, Component.translatable("message.thaumicbases.bracelet_equip_refused"));
            }
        });
    }
}
