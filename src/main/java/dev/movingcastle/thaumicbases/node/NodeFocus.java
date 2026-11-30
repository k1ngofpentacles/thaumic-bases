package dev.movingcastle.thaumicbases.node;

import java.util.Locale;

/**
 * The ten Node Manipulator Foci ({@code ItemNodeFoci.names}, Thaumic Bases 1.3.1710.4), in the original's metadata order. {@link #colour} is the beam colour
 * of {@code TileNodeManipulator}'s switch; {@link #warp} the warp the item carries ({@code TBItems.java:1434-1435}: destruction 1, taint 2). The block state
 * {@code focus} is the original's metadata: 0 none, {@code ordinal() + 1} a focus.
 */
public enum NodeFocus {
    BRIGHTNESS(0xFFFFFF, 0),
    DESTRUCTION(5130070, 1),
    EFFICIENCY(13816320, 0),
    HUNGER(11500579, 0),
    INSTABILITY(740674, 0),
    PURITY(13420791, 0),
    SINISTER(6569051, 0),
    SPEED(15395562, 0),
    STABILITY(13689080, 0),
    TAINT(7419030, 2);

    public final int colour;
    public final int warp;

    NodeFocus(int colour, int warp) {
        this.colour = colour;
        this.warp = warp;
    }

    /** The id used in registry names and textures: {@code node_focus_<id>}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The block state value of this focus. */
    public int state() {
        return ordinal() + 1;
    }

    /** The focus of a block state value, or null for 0. */
    public static NodeFocus ofState(int state) {
        return state <= 0 || state > values().length ? null : values()[state - 1];
    }
}
