package ru.visualtune.client.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import ru.visualtune.client.ModConfig;
import ru.visualtune.client.VisualTuneClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.util.math.MatrixStack;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void visualtune$zoom(Camera camera, float tickProgress, boolean changingFov,
                                 CallbackInfoReturnable<Float> cir) {
        if (VisualTuneClient.isZoomHeld()) {
            float requestedFov = (float) Math.max(10.0, Math.min(90.0, ModConfig.get().number("zoom_fov")));
            cir.setReturnValue(Math.min(cir.getReturnValue(), requestedFov));
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void visualtune$removeDamageTilt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (ModConfig.get().enabled("no_damage_tilt")) ci.cancel();
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void visualtune$removeViewBobbing(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (ModConfig.get().enabled("no_view_bobbing")) ci.cancel();
    }
}
