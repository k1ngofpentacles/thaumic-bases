package dev.movingcastle.thaumicbases.ukulele;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Where the graft cast starts and which way it heads (design ukulele-bracelet-design P9, L2). Common, pure reads of the player. The bodies are
 * the bare default (eye position, look vector); the look work replaces them with the headstock tip. Signatures are fixed.
 */
public final class UkuleleHeadstock {
    private UkuleleHeadstock() {
    }

    public static Vec3 origin(Player player, float partialTick) {
        return player.getEyePosition(partialTick);
    }

    public static Vec3 direction(Player player, float partialTick) {
        return player.getViewVector(partialTick);
    }
}
