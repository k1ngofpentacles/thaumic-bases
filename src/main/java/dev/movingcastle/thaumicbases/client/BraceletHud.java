package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

/**
 * While a bracelet is worn and no wand is held: its socketed focus beside the hotbar, darkening with the cooldown, and
 * one thin bar per primal showing its stored vis. (Thaumaturge's caster HUD only reads a held caster.)
 */
public final class BraceletHud implements LayeredDraw.Layer {
    private static final int BAR_HEIGHT = 16;
    /** Ticks of the cooldown last received (its full length, for the darkening's proportion). */
    private static long span;

    /** The server set V's cooldown: store it on the local player and note its length. */
    public static void received(long end) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        mc.player.setData(TBAttachments.BRACELET_COOLDOWN, end);
        span = Math.max(0L, end - mc.level.getGameTime());
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator() || !BraceletInput.braceletOwnsFocusKey(player)) {
            return;
        }
        ItemStack bracelet = BraceletCasting.worn(player); // slot-walk: memo
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return;
        }
        // Right of the hotbar, clear of the offhand slot (which sits on the left for right-handed players).
        int x = graphics.guiWidth() / 2 + 91 + 8;
        int y = graphics.guiHeight() - 20;
        ItemStack focus = item.socketedFocus(bracelet);
        graphics.renderItem(focus.isEmpty() ? bracelet : focus, x, y);
        // V's own cooldown (U-3), synced by BraceletCooldownPayload: the darkening shrinks over the span seen when it was set.
        long left = player.getData(TBAttachments.BRACELET_COOLDOWN) - player.level().getGameTime();
        float cooldown = left > 0L && span > 0L ? Math.min(1.0F, left / (float) span) : 0.0F;
        if (cooldown > 0.0F) {
            int h = Math.round(16 * cooldown);
            graphics.fill(x, y + 16 - h, x + 16, y + 16, 0x80000000);
        }

        int max = Math.max(1, WandVisHelper.getMaxVis(bracelet));
        int bx = x + 19;
        int by = y;
        var aspects = player.level().registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY);
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            int fill = Math.round(BAR_HEIGHT * Math.min(1.0F, WandVisHelper.getVis(bracelet, primal) / (float) max));
            int color = aspects.get(primal).map(h -> h.value().color()).orElse(0xFFFFFF);
            graphics.fill(bx, by, bx + 2, by + BAR_HEIGHT, 0x60000000);
            graphics.fill(bx, by + BAR_HEIGHT - fill, bx + 2, by + BAR_HEIGHT, 0xFF000000 | color);
            bx += 3;
        }
    }
}
