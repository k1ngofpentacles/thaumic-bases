package dev.movingcastle.thaumicbases.compat.witchery;

import dev.movingcastle.thaumicbases.ThaumicBases;
import java.lang.reflect.Method;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * Whether a player is a Witchery werewolf, as the original counted it (any player with {@code WerewolfLevel > 0}, afflicted or transformed). Witchery's jar
 * is all rights reserved, so there is no compile dependency: {@code WerewolfPlayerAttachment.getData(Player).getLevel()} is resolved once by reflection and cached.
 * Without Witchery, or when the lookup fails (one warning), the answer is false.
 */
public final class WitcheryWerewolves {
    private static final String ATTACHMENT = "dev.sterner.witchery.feature.affliction.werewolf.WerewolfPlayerAttachment";
    private static boolean resolved;
    private static Method getData;
    private static Method getLevel;

    private WitcheryWerewolves() {
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!ModList.get().isLoaded("witchery")) {
            return;
        }
        try {
            getData = Class.forName(ATTACHMENT).getMethod("getData", Player.class);
            getLevel = getData.getReturnType().getMethod("getLevel");
        } catch (ReflectiveOperationException | LinkageError e) {
            getData = null;
            getLevel = null;
            ThaumicBases.LOG.warn("Witchery is loaded but its werewolf attachment was not found; Silver will not count werewolf players", e);
        }
    }

    public static boolean isWerewolf(Player player) {
        if (!resolved) {
            resolve();
        }
        if (getData == null) {
            return false;
        }
        try {
            Object data = getData.invoke(null, player);
            return data != null && ((Number) getLevel.invoke(data)).intValue() > 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            getData = null;
            ThaumicBases.LOG.warn("Witchery werewolf lookup failed; Silver will not count werewolf players", e);
            return false;
        }
    }
}
