# ALEXA NAVALNIY CLIENT

A client-side Minecraft utility client for **Minecraft Java 1.21.11**, **Fabric**, and **Java 21**. Visual identity: crimson red and near-black.

## Current implementation

This repository currently contains **48 implemented modules** in nine categories. Features are written for this project and are inspired by common client/add-on workflows; this is not a binary or source-level port of every third-party addon.

### ClickGUI and controls
- Open with **Right Shift**.
- Nine categories: Combat, Movement, Render, Player, World, HUD, Performance, Automation, Misc.
- Left-click a module card to toggle it.
- Right-click a module card, then press a key to assign a keybind.
- Press Escape while binding to clear the keybind.
- Right-click a module card to select its settings; use the **SET KEYBIND** control to assign a key.
- Every module has configurable update interval, active-list visibility and optional toggle notifications; supported modules also expose module-specific controls such as Zoom FOV, FullBright brightness, AutoEat hunger threshold, AutoTotem health threshold, scan radius and entity range.
- Settings, enabled states and keybinds save to `config/alexanavalniyclient.properties`.

### Combat
- **Target Info** — name and distance of the entity under the crosshair.
- **Attack Cooldown** — vanilla attack recharge percentage.
- **Target Vitals** — health, absorption, armor and distance for the targeted living entity.
- **Crystal PvP Helper** — counts crystals, obsidian, anchors, glowstone and totems in inventory.
- **AutoTotem** — equips a totem from the normal inventory into the offhand when the offhand is empty or health is low.
- **AutoWeapon** — selects the highest-damage hotbar weapon while attacking a living target; restores the previous slot afterwards.

### Movement
- **Sprint Assist** — uses vanilla sprinting while moving forward.
- **AutoWalk** — holds the normal forward input while enabled.
- **SafeWalk** — uses vanilla sneak input near a predicted ledge.
- **Movement Telemetry** — horizontal/vertical speed, movement state, fall distance and sprint state.
- **Elytra Assistant** — equipped elytra durability, firework count and gliding state.

### Player and inventory
- **AutoTool** — selects a suitable hotbar tool when mining and restores the previous slot.
- **AutoEat** — eats from the offhand or hotbar when hunger is 16 or lower.
- **AutoArmor** — equips better armor using normal player-inventory interactions.
- **AutoReplenish** — refills a low selected hotbar stack from the main inventory.
- **Armor Status** — durability percentages for equipped armor.
- **Armor Warning** — warns when equipped armor durability reaches 35% or less.
- **Item Durability** — remaining durability for held and offhand items.
- **Food Status** — hunger and saturation.
- **Potion Effects** — active effects, levels and remaining durations.
- **Low Health Alert** — HUD warning at six hearts or less.
- **Totem Counter** — counts totems in inventory and offhand.

### Render and entity information
- **FullBright** — temporarily raises local gamma and restores it when disabled.
- **Zoom** — temporarily changes FOV and restores the previous value.
- **Player Radar** — top-down local radar plus a list of nearby loaded players.
- **Entity Finder** — lists nearby loaded living entities with distance and coordinates.
- **Block Inspector** — name, coordinates and face of the targeted block.
- **Keystrokes** — live movement/jump/sneak key states.

### World and discovery tools
- **Coordinates** — XYZ and block coordinates.
- **Direction** — cardinal facing direction.
- **Chunk Coordinates** — chunk, region and in-chunk coordinates.
- **World Info** — dimension, biome, world time and weather.
- **Waypoint** — remembers your position when enabled and shows distance in the same dimension.
- **Storage Finder** — finds nearby storage blocks and spawners in client-known world data.
- **Storage Cluster Finder** — detects local groups of storage and workstation blocks.
- **Ore Surveyor** — finds ore blocks already present in the client world.
- **Safe Hole Finder** — finds nearby 1x1 holes with resistant floors and walls.
- **Tunnel Finder** — identifies tunnel-like passages in nearby loaded blocks.
- **Crop Surveyor** — counts mature crops and lists nearby harvest positions.
- **Placement Assistant** — shows the adjacent position and face for manual block placement.
- **Light Level** — block and sky light at the player's position.

### HUD, misc and performance
- **Watermark** — ALEXA NAVALNIY CLIENT branding.
- **FPS Counter** — current frame rate.
- **Active Modules** — enabled module list.
- **Clock** — local system time.
- **Performance Monitor** — FPS, estimated frame time, Java memory use and module count.

## Module settings

The ClickGUI includes a dedicated settings inspector for the selected module. Boolean and mode settings are clickable; numeric settings have decrement/increment controls and bounded values. Values are validated, retain defaults if a config value is invalid, and are persisted per module and setting ID. The settings model is typed and can be extended with additional module-specific controls without changing the GUI renderer.

## Performance design
- Active module and HUD-module lists are cached and refreshed on module-state changes.
- HUD rendering iterates the cached enabled HUD list.
- World scans are bounded to a local radius and run periodically rather than every frame.
- Search tools use block/entity data already available to the client and do not request hidden chunk data.

## Build

Requirements:
- JDK 21
- Gradle 9.2.1 or compatible Gradle 9.2+
- Internet access for Gradle, Minecraft and Fabric dependencies

Run:

```bash
gradle clean build
```

The remapped JAR is created in `build/libs/`.

GitHub Actions runs the build on pushes and pull requests. The JAR upload depends on the repository's Actions artifact-storage quota.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install Fabric API for Minecraft 1.21.11.
3. Put `alexa-navalniy-client-*.jar` from `build/libs/` into the `.minecraft/mods` folder.
4. Launch the Fabric 1.21.11 profile.
5. Press **Right Shift** in-game to open ClickGUI.

## Compatibility and scope

This is a client-side mod. It does not include hidden anti-cheat bypasses, anti-ESP bypass, stealth, packet spoofing, server-crash/dupe exploits, or automated attacks against other players. World discovery features only inspect block and entity data the client already has.

The project is being expanded in stages. The modules above are implemented in this repository; this does not claim feature parity with every module from Meteor Client or all community addons. Third-party source is not copied into this MIT-licensed project without license compatibility review.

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
  modules/GameplayModules.java
  modules/ExtendedModules.java
  modules/InventoryModules.java
  modules/MovementModules.java
  modules/PerformanceModules.java
  modules/WorldUtilityModules.java
```
