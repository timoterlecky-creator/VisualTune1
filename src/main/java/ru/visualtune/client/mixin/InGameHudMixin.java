package ru.visualtune.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import ru.visualtune.client.ModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void visualtune$renderCustomCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        ModConfig config = ModConfig.get();
        if (!config.enabled("custom_crosshair")) return;

        ci.cancel();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;
        int size = (int) Math.round(Math.max(3.0, Math.min(20.0, config.number("crosshair_size"))));
        int thickness = 2;
        int gap = Math.max(2, size / 3);
        int color = config.color("crosshair_color");

        // Four independent bars leave a small center gap, making the reticle easy to see.
        context.fill(centerX - gap - size, centerY - thickness / 2,
            centerX - gap, centerY - thickness / 2 + thickness, color);
        context.fill(centerX + gap, centerY - thickness / 2,
            centerX + gap + size, centerY - thickness / 2 + thickness, color);
        context.fill(centerX - thickness / 2, centerY - gap - size,
            centerX - thickness / 2 + thickness, centerY - gap, color);
        context.fill(centerX - thickness / 2, centerY + gap,
            centerX - thickness / 2 + thickness, centerY + gap + size, color);
    }
}
