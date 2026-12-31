# Digital HUD Clock (`hudclock`)

A lightweight client-side Fabric mod for **Minecraft 26.3** that displays the in-game overworld time as a crisp 12-hour digital clock on the HUD, with free drag-and-drop positioning, customizable scale, and automatic night/sleep highlight.

---

## Features

- **12-Hour Digital Time Display**: Formats the overworld clock time (e.g., `6:00 AM`, `8:45 PM`) using Minecraft's native font.
- **Day & Night/Sleep Visual State**:
  - **Daytime**: Crisp white text (`0xFFFFFFFF`) with drop shadow.
  - **Sleepable / Night**: Switches to a configurable night-blue fill surrounded by an 8-way 1px white outline for readability against dark backgrounds, using Minecraft 26.3's `EnvironmentAttributes.BED_RULE`.
- **Interactive Drag-and-Drop Positioning**:
  - Open the settings screen anytime in-game with **`O`** (rebindable) or **`/hudclock`**.
  - Drag the clock preview anywhere on screen with the mouse—complete with center alignment guides and live pixel coordinates while dragging.
  - Fine-tune position with the **Arrow keys** (`2px` per step).
- **Resolution-Independent Placement**: Stores normalized `xRatio` and `yRatio` (`0.0`–`1.0`) so the clock stays properly positioned and padded across window resizes and GUI scales.
- **Customization & Persistence**: Toggle visibility, preview day/night styles, cycle scale presets (`0.75x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`), cycle night-blue shades (`Classic`, `Midnight`, `Bright`), or reset to defaults. Saved automatically to `config/hudclock.json`.
- **Localization**: Includes English (`en_us`) and Arabic (`ar_sa`) translations.

---

## Requirements

- **Minecraft**: `26.3`
- **Java**: `25+`
- **Fabric Loader**: `>=0.20.1`
- **Fabric API**: `0.170.0+26.3` (or compatible `*`)

---

## Usage

1. Press **`O`** (configurable under *Controls -> Key Binds -> Digital HUD Clock*) or run **`/hudclock`** in chat.
2. Drag the clock preview box anywhere on the screen to place it.
   - Green guide lines appear when aligned near the horizontal or vertical screen center.
   - Use **Arrow keys** for `2px` fine adjustments.
3. Adjust options using the center controls:
   - **Clock: ON / OFF** — Show or hide the HUD clock.
   - **Preview: Day / Night (Sleep)** — Preview daytime vs. sleepable night styling in the editor.
   - **Size** — Cycle scale (`0.75x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`).
   - **Night Blue** — Cycle night text color (`Classic`, `Midnight`, `Bright`).
   - **Reset** — Restore default position, scale, visibility, and color.
   - **Done** (or `Esc`) — Close and save changes.

---

## Project Structure

```text
src/
├── client/java/com/hudclock/client/
│   ├── HudClockClient.java     # Client entrypoint, keybind, /hudclock command, HUD registration
│   ├── ClockRenderer.java      # Time formatting, sleep detection, ratio/pixel math, rendering
│   ├── ClockConfigScreen.java  # Interactive drag-and-drop config GUI
│   └── ClockConfig.java        # JSON config model, presets, clamping, load/save
└── main/resources/
    ├── fabric.mod.json         # Mod metadata & client entrypoint declaration
    └── assets/hudclock/
        ├── icon.png
        └── lang/
            ├── en_us.json      # English localization
            └── ar_sa.json      # Arabic localization
```

---

## Code Architecture Walkthrough

### 1. Client Initialization & HUD Hook — [`HudClockClient.java`](src/client/java/com/hudclock/client/HudClockClient.java)
- Implements `ClientModInitializer` (`onInitializeClient()`).
- Loads persisted settings via `ClockConfig.load()`.
- Registers the `key.hudclock.open_config` keybinding (default `GLFW/InputConstants.KEY_O`) under category `hudclock:category`.
- Registers the client-side `/hudclock` command via `ClientCommandRegistrationCallback` (`ClientCommands.literal("hudclock")`).
- Hooks HUD rendering before the vanilla chat layer via `HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("hudclock", "digital_clock"), HudClockClient::renderHudClock)`.
- On `ClientTickEvents.END_CLIENT_TICK`, consumes key/command requests and opens `ClockConfigScreen` (only when `client.player != null` and the screen is not already open).
- `renderHudClock(...)` skips drawing when the clock is disabled, the player/world is null, or `ClockConfigScreen` is currently open (to avoid drawing twice over the draggable preview).

### 2. Time, Layout & Rendering — [`ClockRenderer.java`](src/client/java/com/hudclock/client/ClockRenderer.java)
- **`format12HourTime(long overworldTicks)`**:
  - Normalizes ticks with `TICKS_PER_DAY = 24000L` and applies `DAWN_OFFSET_TICKS = 6000L` (since Minecraft tick `0` is `6:00 AM`).
  - Converts shifted ticks to `1440` minutes/day and formats `h:mm AM/PM`.
- **`canSleepNow(ClientLevel level, LocalPlayer player)`**:
  - Queries `level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, player.position())` and returns `bedRule != null && bedRule.canSleep(level)`.
- **Resolution-Independent Layout**:
  - `getPadding(scale)` ensures at least `2px` margin (or `ceil(scale)`).
  - `computeX(...)` / `computeY(...)` map `xRatio` / `yRatio` (`0.0`–`1.0`) into `[pad, screenDim - scaledSize - pad]`.
  - `updateRatiosFromPixels(...)` converts dragged pixel coordinates back into clamped `[0.0, 1.0]` ratios.
- **`renderClock(...)`**:
  - Pushes the pose matrix (`graphics.pose().pushMatrix()`), translates to `(x, y)`, and scales by `(scale, scale)`.
  - If `canSleep` is true, draws the text 8 times at offsets `dx, dy ∈ {-1, 0, 1}` (excluding `(0, 0)`) in white (`NIGHT_OUTLINE_COLOR`), then draws the foreground in `nightBlueColor | 0xFF000000` without drop shadow.
  - Otherwise, draws crisp white text (`DAY_TEXT_COLOR`) with drop shadow.

### 3. Drag-and-Drop Configuration UI — [`ClockConfigScreen.java`](src/client/java/com/hudclock/client/ClockConfigScreen.java)
- Extends Minecraft's `Screen` with `isPauseScreen()` returning `false` so world time continues running live behind the menu.
- **Widgets (`init()`)**: Renders a compact 3×2 button grid in the center (`Clock: ON/OFF`, `Preview: Day/Night`, `Size`, `Night Blue`, `Reset`, `Done`).
- **Rendering (`extractRenderState(...)`)**:
  - Draws a dimmed backdrop (`0x66000000`), title, hint text, and widgets, then renders the clock preview box on top.
  - While `draggingClock` is active, draws center guide lines when within `CENTER_GUIDE_THRESHOLD_PX` (`3px`) of screen center and displays live `(clockX, clockY)` coordinates next to the box.
- **Input Handling**:
  - `mouseClicked(...)`: Checks `isInsidePreview(...)` (with `PREVIEW_HIT_PADDING = 8`) **before** `super.mouseClicked(...)` so the clock can always be grabbed even if it overlaps a button. Records `dragOffsetX` / `dragOffsetY` for smooth cursor-anchored dragging.
  - `mouseDragged(...)`: Converts `(mouseX - dragOffsetX, mouseY - dragOffsetY)` into updated `xRatio` / `yRatio` via `ClockRenderer.updateRatiosFromPixels(...)`.
  - `mouseReleased(...)`: Ends dragging and immediately persists via `config.save()`.
  - `keyPressed(...)`: Nudges position by `2px` using the arrow keys.
  - `removed()` / `onClose()`: Guarantees `config.save()` runs when exiting the screen.

### 4. Persistent Configuration — [`ClockConfig.java`](src/client/java/com/hudclock/client/ClockConfig.java)
- Serialized with Gson (`setPrettyPrinting()`) to `<configDir>/hudclock.json`.
- Default values: `enabled = true`, `xRatio = 0.015`, `yRatio = 0.02`, `scale = 1.0f`, `nightColorIndex = 0`.
- `clamp()` constrains `xRatio`/`yRatio` to `[0.0, 1.0]`, `scale` to `[0.5f, 3.0f]`, and wraps `nightColorIndex` safely with `Math.floorMod`.

---

## Building from Source

Requires **JDK 25**.

```bash
./gradlew build
```

On Windows PowerShell (if your default `JAVA_HOME` is an older JDK):

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-25"
.\gradlew.bat build
```

Compiled JARs are output to `build/libs/` (`hudclock-<version>.jar` and `hudclock-<version>-sources.jar`).

---

## Credits

- **Author**: Ibrahim
- **Logo / Icon Art**: [protonius2](https://www.pixilart.com/protonius2)

---

## License

Available under the [MIT](LICENSE) license.
