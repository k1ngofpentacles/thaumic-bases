package dev.movingcastle.thaumicbases.revolver;

import dev.movingcastle.thaumicbases.registry.TBDataComponents;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/** Reads and writes the revolver's state components (upgrades, shots, jar, barrel). No per-tick work: plain component access. */
public final class Revolvers {
    /** The barrel's target angle wraps here (a multiple of 360, the original's 3,600,000), so the number never grows without bound. */
    public static final int BARREL_WRAP = 3_600_000;
    /** One shot, reload or click turns the barrel this much. */
    public static final int BARREL_STEP = 45;

    private Revolvers() {
    }

    /** The upgrades on the stack, level above zero only. */
    public static Map<RevolverUpgrade, Integer> upgrades(ItemStack stack) {
        Map<RevolverUpgrade, Integer> out = new EnumMap<>(RevolverUpgrade.class);
        Map<String, Integer> raw = stack.get(TBDataComponents.REVOLVER_UPGRADES.get());
        if (raw != null) {
            for (Map.Entry<String, Integer> e : raw.entrySet()) {
                RevolverUpgrade u = RevolverUpgrade.byId(e.getKey());
                if (u != null && e.getValue() > 0) {
                    out.put(u, e.getValue());
                }
            }
        }
        return out;
    }

    public static int level(ItemStack stack, RevolverUpgrade upgrade) {
        Map<String, Integer> raw = stack.get(TBDataComponents.REVOLVER_UPGRADES.get());
        return raw == null ? 0 : raw.getOrDefault(upgrade.id, 0);
    }

    /** Sets the level (clamped to the upgrade's maximum); zero removes it. */
    public static void setLevel(ItemStack stack, RevolverUpgrade upgrade, int level) {
        Map<String, Integer> next = new HashMap<>();
        Map<String, Integer> raw = stack.get(TBDataComponents.REVOLVER_UPGRADES.get());
        if (raw != null) {
            next.putAll(raw);
        }
        int clamped = Math.max(0, Math.min(upgrade.maxLevel, level));
        if (clamped == 0) {
            next.remove(upgrade.id);
        } else {
            next.put(upgrade.id, clamped);
        }
        if (next.isEmpty()) {
            stack.remove(TBDataComponents.REVOLVER_UPGRADES.get());
        } else {
            stack.set(TBDataComponents.REVOLVER_UPGRADES.get(), Map.copyOf(next));
        }
    }

    public static int shots(ItemStack stack) {
        return stack.getOrDefault(TBDataComponents.REVOLVER_SHOTS.get(), 0);
    }

    public static void setShots(ItemStack stack, int shots) {
        if (shots <= 0) {
            stack.remove(TBDataComponents.REVOLVER_SHOTS.get());
        } else {
            stack.set(TBDataComponents.REVOLVER_SHOTS.get(), shots);
        }
    }

    /** The loaded jar, or {@link ItemStack#EMPTY}. */
    public static ItemStack jar(ItemStack stack) {
        ItemStack jar = stack.get(TBDataComponents.REVOLVER_JAR.get());
        return jar == null ? ItemStack.EMPTY : jar;
    }

    public static void setJar(ItemStack stack, ItemStack jar) {
        if (jar.isEmpty()) {
            stack.remove(TBDataComponents.REVOLVER_JAR.get());
        } else {
            stack.set(TBDataComponents.REVOLVER_JAR.get(), jar.copyWithCount(1));
        }
    }

    public static int barrel(ItemStack stack) {
        return stack.getOrDefault(TBDataComponents.REVOLVER_BARREL.get(), 0);
    }

    /** Turns the barrel's target one step (a shot, a reload or a click). */
    public static void turnBarrel(ItemStack stack) {
        stack.set(TBDataComponents.REVOLVER_BARREL.get(), (barrel(stack) + BARREL_STEP) % BARREL_WRAP);
    }

    /** The first upgrade on the stack that refuses {@code upgrade}, or null. */
    public static RevolverUpgrade conflict(ItemStack stack, RevolverUpgrade upgrade) {
        for (RevolverUpgrade owned : upgrades(stack).keySet()) {
            if (owned.conflictsWith(upgrade)) {
                return owned;
            }
        }
        return null;
    }
}
