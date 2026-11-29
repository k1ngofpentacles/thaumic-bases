package dev.movingcastle.thaumicbases.ukulele;

/**
 * The nine ukuleles (1.8.9 {@code ItemUkulele}: {@code types}, {@code costs}, {@code isCostPerTick}). Each
 * variant's interval and cost live here and nowhere else. The original's {@code soundDelays} are not used: the tracks loop
 * (user, 2026-11-28).
 * <p>
 * Cost (decision D4 A): the original paid per primal in centivis with a 0.75 discount; our ukulele holds one pool, so a payment is
 * the original's largest single-primal cost times 0.75 times the original's multiplier (resistance, growth and love paid nine more
 * times the cost: x10), in whole vis, rounded, at least 1. That is the same number of plays per full charge as the original.
 */
public enum UkuleleVariant {
    //          id             effect interval (ticks; 1 = every tick; 0 = none), max primal centivis, multiplier, per tick
    SIMPLE("simple", 0, 0, 1, false),
    KNOWLEDGE("knowledge", 80, 200, 1, false),
    CALMING("calming", 20, 200, 1, false),
    ELECTRIC("electric", 1, 50, 1, false),
    RESISTANCE("resistance", 10, 10, 10, true),
    BUFFING("buffing", 100, 2000, 1, false),
    CONFUSION("confusion", 20, 200, 1, false),
    GROWTH("growth", 10, 10, 10, true),
    LOVE("love", 10, 10, 10, true);

    /** The original's discount on every cost ({@code getCostWithDiscount(..., 0.75F, ...)}). */
    public static final float DISCOUNT = 0.75F;
    /** The pool's capacity in whole vis (the original's 30000 centivis per primal is 300). */
    public static final int CAPACITY = 300;

    public final String id;
    public final int interval;
    public final int cost;
    public final boolean costPerTick;

    UkuleleVariant(String id, int interval, int maxCentivis, int multiplier, boolean costPerTick) {
        this.id = id;
        this.interval = interval;
        this.cost = maxCentivis == 0 ? 0 : Math.max(1, Math.round(maxCentivis * DISCOUNT * multiplier / 100.0F));
        this.costPerTick = costPerTick;
    }

    public String itemPath() {
        return this.id + "_ukulele";
    }

    public String soundPath() {
        return "guitar." + this.id;
    }
}
