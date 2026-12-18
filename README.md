# Roblox Animation (Fabric 1.21.1)

Client-side cinematic mod. Press **G**: your own Minecraft skin performs a recreation of the Roblox
reference animation (~16 s) inside a private backyard, with a cinematic camera, anime impact frames and VFX.

**Status: full first version (all phases written). It has NOT been compiled or run by the author yet** - the
first GitHub build may show compile errors; send the red error text and they will be fixed.

## What it does
- Your skin (classic or slim) on a freely posable player model. Nothing replaces your skin.
- Procedural football (pentagon/hexagon panels, cracks apart like glass), gun prop + "LEFT DIRECT" plate.
- Backyard (grass, house, fence, trees, bushes, garden, bench, clouds, sky) drawn in a private render pass:
  **no real block is placed or changed**, and only you see it.
- Camera cuts, tilted (Dutch) shots, slow push-ins; hit-stop freezes; white/black/yellow/invert impact frames
  with speed lines; dust, sparks, shards, shockwave ring, ball trail, flashes, letterbox bars.
- Safe exit: death, damage, opening a menu (Esc), changing world/dimension or disconnecting stops it and restores
  HUD and camera perspective. Movement/combat keys are blocked while it plays. 3 s cooldown.

## Multiplayer
It is purely client-side, so it works on any server, but **other players cannot see your character perform it**
(that would need the mod on the server too; not implemented).

## Tuning the choreography
All timing is plain data in `src/main/java/com/robloxanimation/anim/Choreography.java`: poses (`POSE`),
camera (`CAMERA`), ball (`BALL`), impact frames, freezes and effects. Edit numbers, rebuild, look again.
Arm/leg rotX negative = forward, right arm rotZ positive = outward, root lean positive = forward.

## Install (to play)
1. Install Minecraft Java Edition 1.21.1 (the official launcher includes Java 21).
2. Install Fabric Loader for 1.21.1: https://fabricmc.net/use/installer/ (choose Minecraft 1.21.1).
3. Download Fabric API for 1.21.1 (version 0.116.7+1.21.1 or newer 1.21.1 build) from Modrinth or CurseForge.
4. Put **Fabric API** and **robloxanimation-0.1.0.jar** (not the `-sources` one) into `.minecraft/mods`.
5. Start the Fabric 1.21.1 profile, open a world, press **G** (changeable in Options > Controls > Key Binds > Roblox Animation).

## Build with GitHub (no tools needed on your PC)
1. Create a free account at https://github.com and click **New repository** (name: robloxanimation, Public or Private).
2. On the new repo page click **uploading an existing file**.
3. Unzip the project and drag **everything inside** the `robloxanimation` folder into the page
   (including the `.github`, `src` folders). Click **Commit changes**.
4. Open the **Actions** tab. The "Build mod" workflow starts by itself (about 3-6 minutes).
5. When it shows a green tick, open the run and download **robloxanimation-mod** under *Artifacts*.
   Unzip it and use `robloxanimation-0.1.0.jar`.
6. If it shows a red cross, open the run, copy the red error text and send it to Claude.

If the `.github` folder did not upload (hidden folder), click **Add file > Create new file**, type
`.github/workflows/build.yml` as the name, and paste the contents of that file.

## Build locally (optional)
Install JDK 21 and Gradle 8.12, then run `gradle build`. The jar appears in `build/libs`.
