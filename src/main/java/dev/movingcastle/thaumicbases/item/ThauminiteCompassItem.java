package dev.movingcastle.thaumicbases.item;

import net.minecraft.world.item.Item;

/**
 * The Thauminite Compass (1.8.9's {@code ItemSpawnerCompass}). All behaviour is client-side while the item is held in the main hand
 * ({@code client/CompassClient}); the nearest-spawner search is {@code compass/SpawnerFinder}.
 */
public final class ThauminiteCompassItem extends Item {
    public ThauminiteCompassItem(Properties properties) {
        super(properties.stacksTo(1));
    }
}
