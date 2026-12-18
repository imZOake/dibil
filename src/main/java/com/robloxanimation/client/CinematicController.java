package com.robloxanimation.client;

import com.robloxanimation.anim.Choreography;
import com.robloxanimation.render.CinematicRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.world.ClientWorld;

/**
 * Owns the lifecycle of the cinematic: start, per-tick safety checks, input lock, stop/cleanup.
 */
public final class CinematicController {
    private static final long COOLDOWN_MS = 3000L;

    private static boolean playing = false;
    private static long startNanos = 0L;
    private static long lastEndMillis = 0L;
    private static ClientWorld startWorld = null;
    private static float startHealth = 0f;
    private static boolean savedHud = false;
    private static Perspective savedPerspective = Perspective.FIRST_PERSON;

    private CinematicController() {}

    public static boolean isPlaying() { return playing; }

    /** Real seconds since start (includes the freeze-frame pauses). */
    public static double getRealSeconds() {
        return playing ? (System.nanoTime() - startNanos) / 1_000_000_000.0 : 0.0;
    }

    public static void tryStart(MinecraftClient client) {
        if (playing) return;
        if (client.player == null || client.world == null) return;
        if (client.currentScreen != null) return;
        if (!client.player.isAlive()) return;
        if (System.currentTimeMillis() - lastEndMillis < COOLDOWN_MS) return;

        playing = true;
        startNanos = System.nanoTime();
        startWorld = client.world;
        startHealth = client.player.getHealth();
        savedHud = client.options.hudHidden;
        savedPerspective = client.options.getPerspective();
        client.options.hudHidden = true;                                // hide crosshair, hotbar...
        client.options.setPerspective(Perspective.THIRD_PERSON_BACK);   // hides the first-person hand
        CinematicRenderer.reset();
        RobloxAnimationClient.LOGGER.info("Cinematic started");
    }

    /** Called at the START of every client tick: blocks movement/combat input while playing. */
    public static void lockInput(MinecraftClient client) {
        if (!playing) return;
        GameOptions o = client.options;
        KeyBinding[] keys = {o.forwardKey, o.backKey, o.leftKey, o.rightKey, o.jumpKey, o.sneakKey,
                o.sprintKey, o.attackKey, o.useKey, o.dropKey, o.swapHandsKey};
        for (KeyBinding k : keys) k.setPressed(false);
    }

    public static void tick(MinecraftClient client) {
        if (!playing) return;
        if (client.player == null || client.world == null || client.world != startWorld) { stop("world changed"); return; }
        if (!client.player.isAlive()) { stop("player died"); return; }
        if (client.player.getHealth() < startHealth - 0.01f) { stop("player took damage"); return; }
        if (client.currentScreen != null) { stop("screen opened"); return; }
        if (getRealSeconds() >= Choreography.TOTAL_REAL) stop("finished");
    }

    public static void stop(String reason) {
        if (!playing) return;
        playing = false;
        startWorld = null;
        lastEndMillis = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.options != null) {
            client.options.hudHidden = savedHud;
            client.options.setPerspective(savedPerspective);
        }
        CinematicRenderer.reset();
        RobloxAnimationClient.LOGGER.info("Cinematic stopped: {}", reason);
    }
}
