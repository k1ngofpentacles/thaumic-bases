package dev.movingcastle.thaumicbases.api.bracelet;

import com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.Nullable;

/**
 * One kind of casting bracelet, made with {@link #builder(ResourceLocation)} and registered with
 * {@link BraceletApi#register}. The id's namespace is the owning mod and its path the kind ({@code iron}); the item is then
 * {@code <namespace>:<path>_bracelet} and its wand rod {@code <namespace>:bracelet_<path>}.
 * <p>
 * Capacities are in whole vis. The {@code recharge} is the wand rod's own tick, as for any Thaumaturge wand rod (null for none).
 */
public final class BraceletKind {
    private final ResourceLocation id;
    private final int capacity;
    private final ResourceLocation cap;
    private final ResourceLocation band;
    private final ResourceLocation rim;
    private final Rarity rarity;
    @Nullable
    private final IWandRodOnUpdate recharge;
    private final boolean glow;
    private final boolean volley;
    private final int auraDrawInterval;

    private BraceletKind(Builder b) {
        this.auraDrawInterval = b.auraDrawInterval;
        this.id = b.id;
        this.capacity = b.capacity;
        this.cap = b.cap;
        this.band = b.band;
        this.rim = b.rim;
        this.rarity = b.rarity;
        this.recharge = b.recharge;
        this.glow = b.glow;
        this.volley = b.volley;
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public ResourceLocation id() {
        return this.id;
    }

    public int capacity() {
        return this.capacity;
    }

    /** The Thaumaturge wand cap whose cost modifier the bracelet uses. */
    public ResourceLocation cap() {
        return this.cap;
    }

    /** Block-atlas sprite of the band. */
    public ResourceLocation band() {
        return this.band;
    }

    /** Block-atlas sprite of the two rims (the cap metal). */
    public ResourceLocation rim() {
        return this.rim;
    }

    public Rarity rarity() {
        return this.rarity;
    }

    @Nullable
    public IWandRodOnUpdate recharge() {
        return this.recharge;
    }

    public boolean glow() {
        return this.glow;
    }

    /** Casts an instant spell ten times at once, at triple cooldown, each cast at a 3.0 cost modifier. */
    public boolean volley() {
        return this.volley;
    }

    /**
     * B4 (additive): ticks between aura draws while the bracelet is worn (Curios) or in a hand; each draw moves 1 vis from the
     * chunk aura at the player into the bracelet's lowest primal when it has room. 0 (the default) means the kind never draws.
     */
    public int auraDrawInterval() {
        return this.auraDrawInterval;
    }

    /** Item id path: {@code iron_bracelet}. */
    public String itemPath() {
        return this.id.getPath() + "_bracelet";
    }

    public static final class Builder {
        private final ResourceLocation id;
        private int capacity = 10;
        private ResourceLocation cap;
        private ResourceLocation band;
        private ResourceLocation rim;
        private Rarity rarity = Rarity.COMMON;
        @Nullable
        private IWandRodOnUpdate recharge;
        private boolean glow;
        private boolean volley;
        private int auraDrawInterval;

        private Builder(ResourceLocation id) {
            this.id = Objects.requireNonNull(id);
        }

        public Builder capacity(int capacity) {
            this.capacity = capacity;
            return this;
        }

        public Builder cap(String cap) {
            return cap(ResourceLocation.parse(cap));
        }

        public Builder cap(ResourceLocation cap) {
            this.cap = cap;
            return this;
        }

        public Builder band(String band) {
            return band(ResourceLocation.parse(band));
        }

        public Builder band(ResourceLocation band) {
            this.band = band;
            return this;
        }

        public Builder rim(String rim) {
            return rim(ResourceLocation.parse(rim));
        }

        public Builder rim(ResourceLocation rim) {
            this.rim = rim;
            return this;
        }

        public Builder rarity(Rarity rarity) {
            this.rarity = rarity;
            return this;
        }

        public Builder recharge(@Nullable IWandRodOnUpdate recharge) {
            this.recharge = recharge;
            return this;
        }

        public Builder glow() {
            this.glow = true;
            return this;
        }

        public Builder volley() {
            this.volley = true;
            return this;
        }

        /** B4 (additive): see {@link BraceletKind#auraDrawInterval()}. */
        public Builder auraDraw(int intervalTicks) {
            this.auraDrawInterval = intervalTicks;
            return this;
        }

        public BraceletKind build() {
            Objects.requireNonNull(this.cap, "cap");
            Objects.requireNonNull(this.band, "band");
            Objects.requireNonNull(this.rim, "rim");
            return new BraceletKind(this);
        }
    }
}
