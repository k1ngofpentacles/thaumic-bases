package dev.movingcastle.thaumicbases.network;

import dev.movingcastle.thaumicbases.ThaumicBases;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to the caster and every client tracking them: the ukulele graft cast (design ukulele-bracelet-design P9). {@code phase}: 0 instant
 * cast, 1 channel start, 2 channel end. {@code origin} and {@code dir}: where the cast started and its heading. The client handler is
 * {@code UkuleleClient.onGraft}.
 */
public record UkuleleGraftPayload(int entityId, byte phase, Vec3 origin, Vec3 dir) implements CustomPacketPayload {
    public static final byte INSTANT = 0;
    public static final byte CHANNEL_START = 1;
    public static final byte CHANNEL_END = 2;
    public static final Type<UkuleleGraftPayload> TYPE = new Type<>(ThaumicBases.id("ukulele_graft"));
    private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, UkuleleGraftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, UkuleleGraftPayload::entityId,
            ByteBufCodecs.BYTE, UkuleleGraftPayload::phase,
            VEC, UkuleleGraftPayload::origin,
            VEC, UkuleleGraftPayload::dir,
            UkuleleGraftPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UkuleleGraftPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getEntity(payload.entityId()) instanceof Player caster) {
                dev.movingcastle.thaumicbases.client.UkuleleClient.onGraft(caster, payload.phase(), payload.origin(), payload.dir());
            }
        });
    }
}
