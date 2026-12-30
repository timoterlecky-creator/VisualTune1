package ru.visualtune.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class VisualTuneClient implements ClientModInitializer {
    public static KeyBinding OPEN_MENU;
    public static KeyBinding ZOOM;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        OPEN_MENU = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.visualtune.open_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_TAB,
            KeyBinding.Category.MISC
        ));

        ZOOM = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.visualtune.zoom",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            KeyBinding.Category.GAMEPLAY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(MinecraftClient client) {
        while (OPEN_MENU.wasPressed()) {
            if (client.currentScreen == null && Screen.hasShiftDown()) {
                client.setScreen(new VisualTuneScreen());
            }
        }

    }

    public static boolean isZoomHeld() {
        return ZOOM != null && ZOOM.isPressed() && ModConfig.get().enabled("zoom_enabled");
    }
}
