package dev.movingcastle.thaumicbases.revolver;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The sixteen upgrades of Thaumaturge's Revolver (Thaumic Bases 1.3.1710.4 {@code RevolverUpgrade}; Poisoned, id 3, is back since B12b: Q6 A). Saved
 * data keys on the string id, never the ordinal.
 * Max level and instability per level are the original's numbers (design section 3). The conflict table is the original's
 * {@code initConflictingMappings}, symmetric.
 */
public enum RevolverUpgrade implements StringRepresentable {
    POWER("power", 5, 2),
    ACCURACY("accuracy", 3, 1),
    SILVER("silver", 5, 3),
    POISONED("poisoned", 3, 1),
    BANE_OF_ARTHROPODS("bane_of_arthropods", 5, 3),
    BANE_OF_ELDRITCH("bane_of_eldritch", 5, 3),
    PIERCING("piercing", 1, 12),
    DUELING("dueling", 5, 3),
    TAINTED("tainted", 3, 5),
    PRIMAL("primal", 1, 12),
    SPEED("speed", 5, 2),
    EFFICIENCY("efficiency", 5, 4),
    ELDRITCH("eldritch", 2, 7),
    VOID("void", 3, 4),
    KNOWLEDGE("knowledge", 5, 1),
    HEAVY("heavy", 5, 1);

    public static final Codec<RevolverUpgrade> CODEC = StringRepresentable.fromEnum(RevolverUpgrade::values);

    /** The damage-type group: power, silver, both banes, dueling and eldritch refuse each other. */
    private static final RevolverUpgrade[] DAMAGE_GROUP = {POWER, SILVER, BANE_OF_ARTHROPODS, BANE_OF_ELDRITCH, DUELING, ELDRITCH};
    /** Accuracy, speed and efficiency refuse each other. */
    private static final RevolverUpgrade[] AIM_GROUP = {ACCURACY, SPEED, EFFICIENCY};
    /** Primal, tainted, knowledge and poisoned refuse each other (the original's {@code poisoned.addConflict(primal, tainted, knowledge)}, symmetric). */
    private static final RevolverUpgrade[] ODD_GROUP = {PRIMAL, TAINTED, KNOWLEDGE, POISONED};
    private static final RevolverUpgrade[][] GROUPS = {DAMAGE_GROUP, AIM_GROUP, ODD_GROUP};

    public final String id;
    public final int maxLevel;
    /** TC4 instability per level (the infusion adds it for the level the revolver already has). */
    public final int instabilityPerLevel;

    RevolverUpgrade(String id, int maxLevel, int instabilityPerLevel) {
        this.id = id;
        this.maxLevel = maxLevel;
        this.instabilityPerLevel = instabilityPerLevel;
    }

    @Override
    public String getSerializedName() {
        return this.id;
    }

    /** The upgrade of this id, or null. */
    public static RevolverUpgrade byId(String id) {
        for (RevolverUpgrade u : values()) {
            if (u.id.equals(id)) {
                return u;
            }
        }
        return null;
    }

    /** Whether the two cannot be on one revolver (an upgrade never conflicts with itself). */
    public boolean conflictsWith(RevolverUpgrade other) {
        if (other == this) {
            return false;
        }
        for (RevolverUpgrade[] group : GROUPS) {
            boolean mine = false;
            boolean theirs = false;
            for (RevolverUpgrade u : group) {
                mine |= u == this;
                theirs |= u == other;
            }
            if (mine && theirs) {
                return true;
            }
        }
        return false;
    }

    /** The lang key of the upgrade's name. */
    public String nameKey() {
        return "item.thaumicbases.revolver.upgrade." + this.id;
    }

    @Override
    public String toString() {
        return this.id.toUpperCase(Locale.ROOT);
    }
}
