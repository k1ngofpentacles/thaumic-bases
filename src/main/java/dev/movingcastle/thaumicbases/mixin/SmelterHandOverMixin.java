package dev.movingcastle.thaumicbases.mixin;

import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntitySmelter;
import dev.movingcastle.thaumicbases.block.entity.AlumentumFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B12b (Q2 A): the Alumentum Alchemical Furnace runs twice as fast as the basic smelter while it burns alumentum. Original: {@code TileAdvAlchemicalFurnace}
 * adds {@code speedMultiplierForFurnace - 1} (default 2, so one extra) to the furnace's counter every tick, only when the fuel is alumentum
 * ({@code makeRequireAlumentium} true): speed 2 and it requires alumentum. The host's {@code handOverInterval()} is private and already gives alumentum
 * x0.8 (15 to 12), so for our block entity only this halves the result (12 to 6); without alumentum it stays the data map's 15.
 * {@code speedBoost} is the host's flag for "the burning fuel is alumentum" (set in {@code igniteFuel}).
 *
 * <p>Re-check on every Thaumaturge update: {@code BlockEntitySmelter.handOverInterval()} (private, int) and the field {@code speedBoost}. Required config,
 * {@code defaultRequire} 1.
 */
@Mixin(value = BlockEntitySmelter.class, remap = false)
public abstract class SmelterHandOverMixin {
    @Shadow
    private boolean speedBoost;

    @Inject(method = "handOverInterval", at = @At("RETURN"), cancellable = true, remap = false)
    private void thaumicbases$alumentumFurnace(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof AlumentumFurnaceBlockEntity && this.speedBoost) {
            cir.setReturnValue(Math.max(1, cir.getReturnValue() / 2));
        }
    }
}
