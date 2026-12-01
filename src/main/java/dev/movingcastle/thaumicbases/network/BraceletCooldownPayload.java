package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.client.BraceletHud;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** To the owner: the game time the cast key's own cooldown ends (0 = ready), sent when it is set. */
public record BraceletCooldownPayload(long endGameTime) implements CustomPacketPayload {
    public static final Type<BraceletCooldownPayload> TYPE = new Type<>(ThaumicBases.id("bracelet_cooldown"));
    public static final StreamCodec<ByteBuf, BraceletCooldownPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_LONG.map(BraceletCooldownPayload::new, BraceletCooldownPayload::endGameTime);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BraceletCooldownPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BraceletHud.received(payload.endGameTime()));
    }
}
