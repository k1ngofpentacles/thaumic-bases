package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.TBAnvilBlock;
import dev.movingcastle.thaumicbases.menu.TBAnvilMenu;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu types (B7): one anvil menu per anvil kind, so the client opens the screen that knows its kind's cutoff (the vanilla anvil screen has 40 built in). */
public final class TBMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicBases.MODID);

    public static final Map<TBAnvilBlock.Kind, DeferredHolder<MenuType<?>, MenuType<TBAnvilMenu>>> TYPES = new EnumMap<>(TBAnvilBlock.Kind.class);
    static {
        for (TBAnvilBlock.Kind kind : TBAnvilBlock.Kind.values()) {
            TYPES.put(kind, MENUS.register(kind.id + "_anvil",
                    () -> new MenuType<>((id, inv) -> new TBAnvilMenu(id, inv, ContainerLevelAccess.NULL, kind), FeatureFlags.DEFAULT_FLAGS)));
        }
    }

    /** B9: the revolver's jar menu; the extra data is the hotbar slot (0 to 8) the revolver is in. */
    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.thaumicbases.menu.RevolverMenu>> REVOLVER = MENUS.register("revolver",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((id, inv, buf) ->
                    new dev.movingcastle.thaumicbases.menu.RevolverMenu(id, inv, buf.readVarInt())));

    /** B10: the Overchanting Table's menu; the extra data is the block position. */
    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.thaumicbases.menu.OverchanterMenu>> OVERCHANTER = MENUS.register("overchanter",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(dev.movingcastle.thaumicbases.menu.OverchanterMenu::new));

    private TBMenus() {
    }
}
