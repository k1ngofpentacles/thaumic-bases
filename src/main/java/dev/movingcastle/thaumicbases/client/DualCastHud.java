package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Dual casting (U-3), the second cooldown: while a caster is held (the host's HUD then shows that caster, and {@link BraceletHud}
 * stands down), the worn bracelet's focus is still shown, small, at {@link BraceletHud}'s place right of the hotbar, darkening
 * from the top with the cast key's own cooldown, exactly as {@link BraceletHud} darkens it. So each hand's cooldown is read where
 * that hand's focus is shown. While the bracelet is joined to the caster's spell the chip carries a line in the bracelet's colour.
 * <p>
 * Draws nothing unless a caster is held and a bracelet is worn.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DualCastHud implements LayeredDraw.Layer {
    /** Development: "off" hides the chip; a number 0 to 1 shows that much cooldown. */
    public static final String HUD_PROPERTY = "thaumicbases.dual.hud";
    /** The longest cooldown seen since the cast key was last ready: the darkening's full height. */
    private static int span;

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ThaumicBases.id("dual_cast_hud"), new DualCastHud());
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator() || BraceletInput.braceletOwnsFocusKey(player)) {
            return;
        }
        ItemStack bracelet = BraceletApi.worn(player); // slot-walk: memo
        if (!(bracelet.getItem() instanceof CastingBracelet item) || BraceletApi.inStance(player)) {
            return;
        }
        String dev = System.getProperty(HUD_PROPERTY);
        if ("off".equals(dev)) {
            return;
        }
        int x = graphics.guiWidth() / 2 + 91 + 8;
        int y = graphics.guiHeight() - 20;
        ItemStack focus = item.socketedFocus(bracelet);
        graphics.renderItem(focus.isEmpty() ? bracelet : focus, x, y);
        int left = BraceletApi.cooldown(player);
        span = left <= 0 ? 0 : Math.max(span, left);
        float cooldown = span > 0 ? Math.min(1.0F, left / (float) span) : 0.0F;
        if (dev != null && !dev.isEmpty()) {
            try {
                cooldown = Float.parseFloat(dev);
            } catch (NumberFormatException ignored) {
                // the real cooldown
            }
        }
        if (cooldown > 0.0F) {
            int h = Math.round(16 * cooldown);
            graphics.fill(x, y + 16 - h, x + 16, y + 16, 0x80000000);
        }
        if (DualCast.join(player, delta.getGameTimeDeltaPartialTick(false)) > 0.0F) {
            graphics.fill(x, y + 17, x + 16, y + 18, 0xFF000000 | DualCast.color(player));
        }
    }
}
