package com.robloxanimation.client;

import com.robloxanimation.render.CinematicRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint: registers the keybind and hooks the cinematic into ticking and world rendering. */
public class RobloxAnimationClient implements ClientModInitializer {
    public static final String MOD_ID = "robloxanimation";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static KeyBinding playKey;

    @Override
    public void onInitializeClient() {
        playKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.robloxanimation.play",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.robloxanimation"
        ));

        ClientTickEvents.START_CLIENT_TICK.register(CinematicController::lockInput);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (playKey.wasPressed()) {
                CinematicController.tryStart(client);
            }
            CinematicController.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CinematicController.stop("disconnected"));

        // The private cinematic scene is drawn at the end of world rendering, replacing the real world view.
        WorldRenderEvents.END.register(CinematicRenderer::render);

        LOGGER.info("Roblox Animation client initialised");
    }
}
