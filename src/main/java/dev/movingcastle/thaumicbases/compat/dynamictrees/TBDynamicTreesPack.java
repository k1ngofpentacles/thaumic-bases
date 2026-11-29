package dev.movingcastle.thaumicbases.compat.dynamictrees;

import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * The client models of the blocks Dynamic Trees generates for our four species (branches, leaves, saplings, seeds), as a built-in resource pack
 * ({@code resourcepacks/dynamictrees}), added only when Dynamic Trees is loaded. Holds no Dynamic Trees types, so it loads without the mod.
 * The same mechanism as the host's {@code DynamicTreesResourcePack}; the code is ours.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = {Dist.CLIENT})
public final class TBDynamicTreesPack {
    private TBDynamicTreesPack() {
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.CLIENT_RESOURCES && ModList.get().isLoaded("dynamictrees")) {
            event.addPackFinders(ThaumicBases.id("resourcepacks/dynamictrees"), PackType.CLIENT_RESOURCES,
                    Component.literal("Thaumic Bases Dynamic Trees"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }
}
