# ALEXA NAVALNIY CLIENT

A client-side Minecraft utility mod for **Minecraft Java 1.21.11**, **Fabric**, and **Java 21**. The visual identity is crimson red and near-black.

## Implemented in this build

### ClickGUI
- Open with **Right Shift**.
- Seven categories with clickable module cards.
- Enabled/disabled state is visible directly on each card.
- Module state is saved automatically to `config/alexanavalniyclient.properties`.

### Combat information
- **Target Info** — name and distance of the entity currently under the crosshair.
- **Attack Cooldown** — vanilla attack recharge percentage.

### Movement
- **Sprint Assist** — uses normal vanilla sprinting while forward is held and basic movement conditions allow it.

### Render
- **FullBright** — temporarily raises the local gamma option and restores its previous value when disabled.
- **Zoom** — temporarily sets the FOV to 30 and restores the previous FOV when disabled.

### Player information
- **Armor Status** — durability percentage for equipped armor.
- **Potion Effects** — active effect names, levels, and remaining durations.
- **Item Durability** — remaining durability for the held and offhand items.
- **Food Status** — hunger and saturation.

### World and HUD
- **Coordinates** — precise XYZ and block coordinates.
- **Direction** — cardinal facing direction.
- **Watermark** — ALEXA NAVALNIY CLIENT branding.
- **FPS Counter** — live frame rate.
- **Keystrokes** — live WASD, jump, and sneak key states.
- **Active Modules** — enabled module list.
- **Clock** — local system time.

All modules above have implemented behavior; there are no placeholder module entries in this release.

## Build

Requirements:
- JDK 21
- Gradle 9.2.1 or a compatible Gradle 9.2+ installation
- Internet connection for Gradle/Minecraft/Fabric dependency downloads

Run:

```bash
gradle clean build
```

The remapped JAR is created in `build/libs/`.

A GitHub Actions workflow runs the same build on pushes and pull requests. It attempts to upload the JAR as an artifact when the repository's Actions storage quota allows it.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install Fabric API for Minecraft 1.21.11.
3. Put the built `alexa-navalniy-client-*.jar` into the `.minecraft/mods` folder.
4. Launch the Fabric 1.21.11 profile.
5. Press **Right Shift** in-game to open the client menu.

## Scope and compatibility

This is a client-side mod. It does not include anti-cheat bypass, stealth, packet spoofing, or automated attacks against other players. FullBright, Zoom, HUD overlays, and information panels only change the local client experience; Sprint Assist invokes vanilla sprint behavior.

## Project layout

```text
src/main/java/dev/alexanavalniy/client/
  AlexaNavalniyClient.java
  config/ConfigManager.java
  gui/ClickGuiScreen.java
  hud/HudRenderer.java
  hud/HudRenderUtil.java
  module/Category.java
  module/Module.java
  module/HudModule.java
  module/ModuleManager.java
  modules/DefaultModules.java
```
