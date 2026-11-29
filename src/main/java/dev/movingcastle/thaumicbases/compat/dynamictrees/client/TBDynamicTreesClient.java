package dev.movingcastle.thaumicbases.compat.dynamictrees.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Registers the {@code thaumicbases:heart_branch} model loader, only when Dynamic Trees is loaded (the loader class names Dynamic Trees types). */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = {Dist.CLIENT})
public final class TBDynamicTreesClient {
    private TBDynamicTreesClient() {
    }

    @SubscribeEvent
    public static void onLoaders(ModelEvent.RegisterGeometryLoaders event) {
        if (ModList.get().isLoaded("dynamictrees")) {
            register(event);
        }
    }

    private static void register(ModelEvent.RegisterGeometryLoaders event) {
        event.register(ThaumicBases.id("heart_branch"), new HeartBranch.Loader());
    }
}
