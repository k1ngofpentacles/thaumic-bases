package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to every client tracking the caster (and the caster): a bracelet cast happened, so raise that player's casting
 * arm and spray particles in the spell's colour. {@link #BURST}: one cast (the arm goes up, then down);
 * {@link #HOLD} / {@link #RELEASE}: a channelled or charged spell starts and stops. {@code mainHand}: the cast came from
 * a bracelet held in the main hand (that arm rises); otherwise the off arm (worn, or in the shield slot). {@code offhandWand}
 * (0.16.0, OH2): the cast goes through a wand in the off hand, empowered by the worn bracelet.
 */
public record BraceletFxPayload(int entityId, byte mode, int color, boolean mainHand, boolean offhandWand) implements CustomPacketPayload {
    public static final byte BURST = 0;
    public static final byte HOLD = 1;
    public static final byte RELEASE = 2;
    /**
     * Sent just before a cast-key cast reaches the host, so the client knows a bracelet cast is starting before the
     * host's own spell packets arrive (packets on one connection are handled in order). No arm, no particles.
     */
    public static final byte PREPARE = 3;
    public static final Type<BraceletFxPayload> TYPE = new Type<>(ThaumicBases.id("bracelet_fx"));
    public static final StreamCodec<ByteBuf, BraceletFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BraceletFxPayload::entityId,
            ByteBufCodecs.BYTE, BraceletFxPayload::mode,
            ByteBufCodecs.INT, BraceletFxPayload::color,
            ByteBufCodecs.BOOL, BraceletFxPayload::mainHand,
            ByteBufCodecs.BOOL, BraceletFxPayload::offhandWand,
            BraceletFxPayload::new);

    /** A cast that does not go through an off-hand wand. */
    public BraceletFxPayload(int entityId, byte mode, int color, boolean mainHand) {
        this(entityId, mode, color, mainHand, false);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BraceletFxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> dev.movingcastle.thaumicbases.client.BraceletCastState.receive(payload));
    }
}
