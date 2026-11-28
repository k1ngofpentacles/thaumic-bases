package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TBCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ThaumicBases.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + ThaumicBases.MODID))
            .icon(() -> new ItemStack(TBItems.GREATWOOD_PIPE.get()))
            .displayItems((params, out) -> TBItems.inTabOrder().forEach(item -> out.accept(item.get())))
            .build());

    private TBCreativeTabs() {
    }
}
