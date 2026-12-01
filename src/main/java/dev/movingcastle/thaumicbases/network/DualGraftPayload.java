package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to the caster and every client tracking them: a dual graft's phase (U-3 B2). {@code phase} is the look's numbering: 1 channel start,
 * 2 channel end, 3 charge mark, 4 charge release (fired), 5 charge cancel (the mark ended without firing), 6 refused. {@code toneColor}: the
 * worn bracelet's spell colour (RGB). The client handler calls {@code DualCast.graft(entity, phase, toneColor)}.
 */
public record DualGraftPayload(int entityId, byte phase, int toneColor) implements CustomPacketPayload {
    public static final Type<DualGraftPayload> TYPE = new Type<>(ThaumicBases.id("dual_graft"));
    public static final StreamCodec<ByteBuf, DualGraftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DualGraftPayload::entityId,
            ByteBufCodecs.BYTE, DualGraftPayload::phase,
            ByteBufCodecs.INT, DualGraftPayload::toneColor,
            DualGraftPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DualGraftPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getEntity(payload.entityId()) instanceof LivingEntity entity) {
                dev.movingcastle.thaumicbases.client.DualCast.graft(entity, payload.phase(), payload.toneColor());
            }
        });
    }
}
