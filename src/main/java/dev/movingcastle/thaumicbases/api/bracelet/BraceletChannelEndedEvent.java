package dev.movingcastle.thaumicbases.api.bracelet;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Posted on {@code NeoForge.EVENT_BUS} after a keyed (bracelet) channel or charge is released. */
public class BraceletChannelEndedEvent extends Event {
    private final ServerPlayer player;
    private final Spell spell;
    private final int ticksUsed;

    public BraceletChannelEndedEvent(ServerPlayer player, Spell spell, int ticksUsed) {
        this.player = player;
        this.spell = spell;
        this.ticksUsed = ticksUsed;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public Spell spell() {
        return this.spell;
    }

    public int ticksUsed() {
        return this.ticksUsed;
    }
}
