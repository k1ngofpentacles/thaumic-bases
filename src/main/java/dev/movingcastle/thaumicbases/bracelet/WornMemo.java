package dev.movingcastle.thaumicbases.bracelet;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * One slot-walk per entity per game tick (lq-154): remembers the first worn bracelet stack and its visibility flag so the
 * client tick, the frame renders and the arm layer share one Curios walk. No Curios type in the signature, so it can move to
 * {@code castlelib.shared} unchanged.
 * <ul>
 * <li>an entry is dropped when the level's game time DIFFERS from the stored one;</li>
 * <li>used only when {@code entity.level().isClientSide()} (never a dist test: the integrated server shares the JVM); a server
 * level always does the real lookup;</li>
 * <li>the level is held weakly: another level object empties the memo;</li>
 * <li>results are read only: callers never mutate the returned stack.</li>
 * </ul>
 * Client render thread and client tick only; not thread safe by design.
 */
public final class WornMemo {
    /** The first bracelet stack and whether its slot shows it. */
    public record Entry(ItemStack stack, boolean visible) {
        public static final Entry NONE = new Entry(ItemStack.EMPTY, false);
    }

    /** The memo the client reads use. */
    public static final WornMemo CLIENT = new WornMemo();

    private final Map<Integer, Entry> entries = new HashMap<>();
    private WeakReference<Object> level = new WeakReference<>(null);
    private long time = Long.MIN_VALUE;

    /** The entity's entry: cached for this tick on a client level, else the real lookup. */
    public Entry get(Entity entity, Supplier<Entry> lookup) {
        return get(entity.level(), entity.level().isClientSide(), entity.level().getGameTime(), entity.getId(), lookup);
    }

    /** The testable core: {@code level} is only compared by identity. */
    public Entry get(Object level, boolean clientSide, long gameTime, int entityId, Supplier<Entry> lookup) {
        if (!clientSide) {
            return lookup.get();
        }
        if (this.level.get() != level || this.time != gameTime) {
            this.entries.clear();
            this.level = new WeakReference<>(level);
            this.time = gameTime;
        }
        Entry hit = this.entries.get(entityId);
        if (hit == null) {
            hit = lookup.get();
            this.entries.put(entityId, hit);
        }
        return hit;
    }

    public void clear() {
        this.entries.clear();
        this.level = new WeakReference<>(null);
        this.time = Long.MIN_VALUE;
    }
}
