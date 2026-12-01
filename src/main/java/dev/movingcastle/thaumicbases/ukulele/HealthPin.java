package dev.movingcastle.thaumicbases.ukulele;

/** The resistance song's pin on one living entity: game time at which it ends, and the health it is held at. */
public record HealthPin(long expiry, float health) {
}
