package dev.movingcastle.thaumicbases.ukulele;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * Enforces the resistance song's {@link HealthPin}: no tick handler, only the damage and heal events of an entity that carries the attachment. An
 * entity without one returns at once; an expired pin is removed when the next event meets it.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class HealthPinEvents {
    private HealthPinEvents() {
    }

    /** The live pin of {@code entity}, or null (an expired one is cleared). */
    private static HealthPin live(LivingEntity entity) {
        if (entity.level().isClientSide) {
            return null;
        }
        Optional<HealthPin> pin = entity.getExistingData(TBAttachments.HEALTH_PIN.get());
        if (pin.isEmpty()) {
            return null;
        }
        if (entity.level().getGameTime() >= pin.get().expiry()) {
            entity.removeData(TBAttachments.HEALTH_PIN.get());
            return null;
        }
        return pin.get();
    }

    /** A heal never raises the pinned health. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (live(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }

    /** Damage never lowers it: health is put back after the hit (before the death check, which reads health). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        HealthPin pin = live(entity);
        if (pin != null && entity.getHealth() != pin.health()) {
            entity.setHealth(pin.health());
        }
    }
}
