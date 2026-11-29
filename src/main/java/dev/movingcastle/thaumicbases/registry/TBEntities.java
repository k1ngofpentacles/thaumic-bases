package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.entity.RevolverBullet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types (B9: the revolver's bullet). */
public final class TBEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicBases.MODID);

    /** Small and fast: tracked every tick so the client can follow it at 4.5 blocks a tick. */
    public static final DeferredHolder<EntityType<?>, EntityType<RevolverBullet>> REVOLVER_BULLET = TYPES.register("revolver_bullet",
            () -> EntityType.Builder.<RevolverBullet>of(RevolverBullet::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSummon().build("revolver_bullet"));

    private TBEntities() {
    }
}
