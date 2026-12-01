package dev.movingcastle.thaumicbases.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** All custom packets (the bracelet cast key, its focus swap and its cast fx). */
public final class TBNetwork {
    private static final String VERSION = "1";

    private TBNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(BraceletCastPayload.TYPE, BraceletCastPayload.STREAM_CODEC, BraceletCastPayload::handle);
        registrar.playToClient(BraceletFxPayload.TYPE, BraceletFxPayload.STREAM_CODEC, BraceletFxPayload::handle);
        registrar.playToServer(BraceletFocusPayload.TYPE, BraceletFocusPayload.STREAM_CODEC, BraceletFocusPayload::handle);
        registrar.playToClient(UkuleleGraftPayload.TYPE, UkuleleGraftPayload.STREAM_CODEC, UkuleleGraftPayload::handle);
        registrar.playToClient(DualGraftPayload.TYPE, DualGraftPayload.STREAM_CODEC, DualGraftPayload::handle);
        registrar.playToClient(BraceletEquipRefusedPayload.TYPE, BraceletEquipRefusedPayload.STREAM_CODEC, BraceletEquipRefusedPayload::handle);
        registrar.playToClient(BraceletCooldownPayload.TYPE, BraceletCooldownPayload.STREAM_CODEC, BraceletCooldownPayload::handle);
        registrar.playToServer(OpenRevolverPayload.TYPE, OpenRevolverPayload.STREAM_CODEC, OpenRevolverPayload::handle);
    }
}
