package dev.movingcastle.thaumicbases.tree;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * The four trees of B6 (Thaumic Bases 1.3's {@code BlockTBLeaves} metas 0-3, wood from the 1.8.9 version) and what sets each apart.
 * The numbers are the original's: {@code TBBlocks.java:286-288} (logs 5/5, leaves 30/60, 1.8.9 planks 5/20) and the sapling drop base
 * ({@code BlockTBLeaves.func_150123_b}: 50 for the golden oak, 30 for the rest; vanilla 20).
 */
public enum TBTree implements StringRepresentable {
    GOLDEN_OAK("golden_oak", null, false, false, 50),
    PEACEFUL("peaceful", TreeAura.Kind.PEACEFUL, false, false, 30),
    NETHER("nether", TreeAura.Kind.NETHER, true, false, 30),
    ENDER("ender", TreeAura.Kind.ENDER, false, true, 30);

    public static final Codec<TBTree> CODEC = StringRepresentable.fromEnum(TBTree::values);

    /** The registry path stem: {@code <id>_log}, {@code _leaves}, {@code _sapling}, {@code _planks}, {@code _slab}. */
    public final String id;
    /** What the tree does to the ground and the mobs beneath it; null for the golden oak. */
    public final TreeAura.Kind aura;
    /** Fire source that never burns (the original's nether wood: {@code isFlammable} true, flammability 0, spread 0, fire source). */
    public final boolean fireSource;
    /** Dragon-immune (the original's ender wood and leaves) and, for the leaves, light 11. */
    public final boolean dragonImmune;
    /** The leaves' sapling drop base (1 in this many without fortune). */
    public final int saplingBase;

    TBTree(String id, TreeAura.Kind aura, boolean fireSource, boolean dragonImmune, int saplingBase) {
        this.id = id;
        this.aura = aura;
        this.fireSource = fireSource;
        this.dragonImmune = dragonImmune;
        this.saplingBase = saplingBase;
    }

    /** Fire ignite odds ({@code getFireSpreadSpeed}) and burn odds ({@code getFlammability}) of the log: vanilla's 5 and 5, 0 and 0 for the nether wood. */
    public int logIgnite() {
        return fireSource ? 0 : 5;
    }

    public int logBurn() {
        return fireSource ? 0 : 5;
    }

    public int leavesIgnite() {
        return fireSource ? 0 : 30;
    }

    public int leavesBurn() {
        return fireSource ? 0 : 60;
    }

    /** Planks: 5 and 20 (1.8.9 {@code TBBlocks.java:268}); with E4 the nether planks never burn and are a fire source. */
    public int planksIgnite() {
        return fireSource ? 0 : 5;
    }

    public int planksBurn() {
        return fireSource ? 0 : 20;
    }

    public String log() {
        return id + "_log";
    }

    public String leaves() {
        return id + "_leaves";
    }

    public String sapling() {
        return id + "_sapling";
    }

    public String planks() {
        return id + "_planks";
    }

    public String slab() {
        return id + "_slab";
    }

    /** The Dynamic Trees family, species and leaves-properties name: {@code tb_<id>} (DT names its blocks after the path alone, so the prefix keeps other add-ons from clashing). */
    public String dtName() {
        return "tb_" + id;
    }

    /** Sapling drop chances for fortune 0..3 as 1.7.10 computed them: base {@code b}, minus {@code 2 << fortune}, never below 10. */
    public float[] saplingChances() {
        float[] chances = new float[4];
        for (int f = 0; f < 4; f++) {
            int b = f == 0 ? saplingBase : Math.max(10, saplingBase - (2 << f));
            chances[f] = 1.0F / b;
        }
        return chances;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
