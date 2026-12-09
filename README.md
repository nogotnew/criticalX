# CriticalX 2.2 — unified source project

Fabric client mod source for Minecraft Java 1.21.11, Java 21.
This ZIP consolidates the current CriticalX code into one project. It is source code, not a prebuilt JAR.

## Included modules

### Implemented in the current source
- ClickGUI with module toggles, per-module settings, and key/mouse binding capture.
- Config persistence (`config/criticalx.json`).
- HUD badge, coordinates, FPS, ArrayList, Armor HUD, Keystrokes, and Potion HUD with effect levels and timers.
- Auto Sprint, basic client-side Speed adjustment, Fly toggle, Spider movement adjustment, NoFall client-side fall-distance reset.
- ChestStealer quick-move logic with configurable delay and close-when-empty option.
- Nearby player information overlay for Player ESP / Nametags, directional text indicators for Tracers, and nearby chest coordinate list for Chest ESP. Player range, line-of-sight, and distance settings are applied to the overlay.

## Important limitations

Some names are broader than their current implementation:
- Player ESP / Nametags / Tracers currently render a 2D information list/direction indicator. They do **not** yet render full 3D boxes, nameplates over entities, or world-space tracer lines.
- Chest ESP currently lists nearby chest coordinates in the HUD; it does **not** draw 3D outlines through walls.
- Player ESP / Nametags / Tracers and Chest ESP are 2D HUD indicators, not world-space 3D boxes or lines.
- Auto Crit and No Interact are registered and configurable in the GUI, but their gameplay behavior is not implemented yet.
- Speed, Fly, Spider, NoFall, and ChestStealer are client-side behaviors and may be limited, corrected, or rejected by a multiplayer server. Use only where permitted.

## Build

Requirements: JDK 21 and Gradle 8.14+ (or a compatible Gradle version for Fabric Loom 1.14.1).

From this directory run `gradle build` with JDK 21 and Gradle 8.14+.

GitHub Actions is configured in `.github/workflows/main.yml`. It installs Java 21 and Gradle 8.14, builds the project, and uploads the resulting JAR as the `CriticalX-2.2-JAR` workflow artifact. The Gradle wrapper is not required.

The remapped mod JAR should be produced under `build/libs/` if the dependency versions resolve and the build succeeds.

## Controls

- Right Shift: open/close ClickGUI.
- H: toggle HUD.
- Left click a module: enable/disable.
- Right click a module: open its settings.
- Middle click a module: begin key/mouse binding capture.

Configuration is stored in the Minecraft config directory as `criticalx.json`.

## Verification status

The ZIP archive integrity has been checked. A Gradle build and in-game test have **not** been run in this environment; compatibility and runtime behavior are therefore not claimed as verified.


## Changes in this unified update
- Added Potion HUD rows with effect level and remaining duration.
- Applied separate player-detection ranges and line-of-sight settings to the player overlay.
- Restored the player's prior flight state when Fly is disabled.
- Adjusted the Speed cap to match its visible setting range more closely.


## CriticalX 2.2 feature implementation

- **Auto Crit:** attacks only the living entity currently under the crosshair, within the configured attack/detection range, when vanilla critical-hit conditions and attack cooldown are satisfied. It does not rotate or snap aim; rotation modes remain UI-only.
- **No Interact:** client mixin blocks entity interactions and block use while enabled. The `Ignore containers` option allows right-clicking blocks with block entities.
- **Player ESP:** renders world-space 3D outline boxes around nearby players.
- **Tracers:** renders world-space lines from the camera to nearby players.
- **Line of sight:** current 3D render pass is depth-tested and draws visible targets; the existing through-walls toggle remains a future rendering enhancement.

### Build / compatibility status
This source update has not been compiled or launched against Minecraft 1.21.11 in this environment. Fabric rendering and Mixin method signatures can vary by mappings/API version; run `gradle build` and resolve any compile or injection errors before using it. Auto Crit and No Interact are client-side automation and may be disallowed by multiplayer server rules.
