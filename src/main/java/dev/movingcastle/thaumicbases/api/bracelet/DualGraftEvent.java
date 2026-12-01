package dev.movingcastle.thaumicbases.api.bracelet;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server) at each phase of a dual graft (U-3 B2): the cast key pressed while the main-hand caster
 * channels or charges lends the worn bracelet's effects to that spell. For Concilium and later sounds; the look reads the same phases from
 * {@code DualGraftPayload}.
 */
public class DualGraftEvent extends Event {
    /** The ids are the payload's {@code phase} byte (the look's numbering). CHARGE_CANCEL: the mark ended without firing. */
    public enum Phase {
        CHANNEL_START(1), CHANNEL_END(2), CHARGE_MARK(3), CHARGE_RELEASE(4), CHARGE_CANCEL(5), REFUSED(6);

        private final byte id;

        Phase(int id) {
            this.id = (byte) id;
        }

        public byte id() {
            return this.id;
        }
    }

    private final ServerPlayer player;
    private final Phase phase;
    private final Spell spell;
    private final Component refusal;

    public DualGraftEvent(ServerPlayer player, Phase phase, @Nullable Spell spell, @Nullable Component refusal) {
        this.player = player;
        this.phase = phase;
        this.spell = spell;
        this.refusal = refusal;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public Phase phase() {
        return this.phase;
    }

    /** The grafted spell; null on a refusal or when a mark ended without firing. */
    @Nullable
    public Spell spell() {
        return this.spell;
    }

    /** The action-bar text of a refusal (phase REFUSED), else null. */
    @Nullable
    public Component refusal() {
        return this.refusal;
    }
}
