# Lumin Client — Architecture

This document explains how the client is put together, why the rendering layer looks the way
it does, and what to touch when Minecraft moves again.

---

## 1. Bootstrap and lifecycle

`com.lumin.LuminClient` (a Fabric `ClientModInitializer`) performs a fixed, ordered startup so
that every subsystem finds what it needs:

1. **`ModuleManager.bootstrap()`** → `ModuleRegistry.registerAll()` constructs every module,
   registers it, and hands HUD widgets to `HudManager` and world overlays to the overlay list.
   Registration order is normalised (category, then name) so the module list is deterministic.
2. **`ConfigManager.load()`** → reads `active_profile.txt`, then applies the profile. Settings
   are applied *before* any tick, so a module can never tick with a half-loaded configuration.
3. **`HudManager.register()`** → registers the two Fabric HUD elements (`lumin:world`,
   `lumin:hud`) via `HudElementRegistry.addLast`.
4. **`CommandManager.register()`**, **`ClickGuiManager.register()`**, **`MacroManager.load()`**.
5. **Fabric tick hook** → `ModuleManager.tick()`, `ClickGuiManager.tick()`, plus a 60-second
   autosave counter. **Client shutdown hook** → final `ConfigManager.save()`.

Failure policy: every lifecycle callback and every tick is executed through a guard that logs
and disables the offending module. There is no path where a module exception escapes into
Minecraft's tick loop.

---

## 2. Module model

```java
public abstract class Module {
    protected final Minecraft mc = Minecraft.getInstance();
    private final String name, description;
    private final Category category;
    private final List<Setting<?>> settings;
    private boolean enabled;
    private int keyCode = UNBOUND;

    protected void onEnable()  {}
    protected void onDisable() {}
    public    void onTick()    {}
    public    String getInfo() { return ""; }
}
```

Key properties:

- **Self-contained**: a module owns its settings, bind, persistence and behaviour.
- **Composable**: HUD modules extend `HudModule` (adds normalised anchor + `render`),
  ESP modules extend `EspModule` (adds range/box/colour/tracer settings and draw helpers),
  overlay-only modules implement `WorldOverlay`.
- **Persistable**: `toJson`/`fromJson` serialise `enabled`, `key`, every setting by *name*,
  and (for HUD modules) the anchor position. Unknown keys are ignored, missing keys fall back
  to defaults.

`ModuleManager` owns the single list of modules and is responsible for:

- duplicate-name rejection,
- bind polling (`InputConstants.isKeyDown`, suppressed while a screen is open, edge-triggered
  through a `heldKeys` identity set),
- guarded ticking,
- lookups (`byName`, `byCategory`), used by commands and the GUI.

---

## 3. Settings and configuration

`Setting<T>` is framework-agnostic: it knows its name, description, default, current value, a
`visibleWhen` predicate for the GUI, and how to (de)serialise itself. Concrete types:

| Type | JSON form | Notes |
|---|---|---|
| `BooleanSetting` | `true` | |
| `DoubleSetting` | `64.0` | min/max/step/suffix, fraction helpers for sliders |
| `IntSetting` | `12` | min/max/suffix |
| `EnumSetting<E>` | `"BOX_3D"` | tolerant of case, cycles in the GUI |
| `ColorSetting` | `"409B7BFF"` | ARGB hex, optional alpha, `withOpacity()` helper |
| `StringSetting` | `"text"` | length-capped |

`ConfigManager` writes profiles atomically and quarantines unreadable files. It also stores the
friend list. Friends are matched by UUID *and* by lower-cased name, so an ESP can exclude a
player before their UUID is known.

---

## 4. Rendering

### 4.1 Why screen-space projection

Minecraft 26.x routes world rendering through a submit/pipeline architecture
(`SubmitNodeCollector`, render passes, `LevelRenderEvents`). That surface is powerful but
volatile between snapshots. Lumin instead:

1. snapshots the camera once per frame (`render/Camera`): eye position, view basis vectors
   (yaw/pitch → forward/right/up), vertical FOV and GUI dimensions;
2. projects any world point with a plain perspective divide
   (`focal = 1/tan(fov/2)`, `screenX = w/2 + (camX/camZ)·h/2·focal`);
3. rasterises with `GuiGraphicsExtractor#fill` through `render/Render2D`.

Because the overlays are registered as vanilla HUD elements, they automatically respect F1,
the debug screen, spectator mode, the pause menu (ESC) and every other visibility rule — opening
ESC or any client screen stops all overlay drawing, and `/lumin panic` disables every module so
the screen is blank again.

### 4.2 Depth and geometry

Draw calls are the scarce resource: every primitive costs a GUI fill, so the rasteriser is built
around a fixed cost per shape rather than per pixel.

- 3D boxes: 8 projected corners → 1 translucent silhouette fill + 12 edge quads (**13
  primitives**, independent of on-screen size). Edges are drawn only when both endpoints are in
  front of the camera; a box half behind the near plane degrades instead of producing garbage.
- 2D boxes: axis-aligned silhouette of the projected AABB (5 primitives).
- Glow: 3 fading rings (≤ 14 primitives) instead of a per-pixel blur.
- Tracers/lines: one rotated quad per line (1 primitive), with one-ended-behind-camera segments
  clipped at the near plane.
- Skeleton: 8 lines + 1 dot per player, built from primitives (no `Vec3` allocation).
- Off-screen arrows: direction clamped to a radius around the screen centre.
- Skeletons: joint chain derived from the entity's bounding box, yaw and height
  (head → neck → hips, shoulders → hands, hips → knees → feet).
- Off-screen arrows: direction clamped to a radius around the screen centre.

### 4.3 Performance

Four independent brakes, so no single feature can stall a frame:

1. **Enabled gate.** `HudManager` iterates world overlays but skips any whose `Module` is not
   enabled, and returns before even snapshotting the camera when nothing is on. A disabled
   feature costs one boolean test per frame, so a fresh world join renders nothing.
2. **Per-frame budget.** `render/RenderBudget` is reset at the start of every overlay pass and
   charges each primitive. When the budget (default 8 000, tunable down to 1 000) is spent, the
   remaining overlays are skipped for that frame instead of dropping frames.
3. **Entity cap.** Each ESP module considers at most `RenderBudget.getEntityCap()` (default 128)
   entities per frame, and lists are distance-sorted so the nearest things are what survive.
4. **Incremental scans.** Block ESP walks a precomputed grid cursor, performing at most
   `RenderBudget.getScanSlice()` block lookups (~1 ms) per tick, publishing a distance-sorted
   capped list only when a slice completes. Storage ESP reads loaded **chunk block entities** on
   a 1.5 s timer.

Banding replaces per-pixel work everywhere in `Render2D`: gradients use ≤ 16 bands, rounded
corners ≤ 12 rows, circles ≤ 24 bands, lines are a single rotated quad.

Projection buffers (`EspRenderer.POINTS`, `CORNERS`, `SCREEN`) are reused; nothing is allocated
per entity or per frame. `TargetUtil` caches its scan for the current client tick and walks
entities without allocating, and the Module List / Coordinates widgets rebuild their strings and
sorting on tick rather than per frame.

### 4.4 GUI layer

The interface is a small design system rather than a set of ad-hoc screens.

**Tokens.** `core/Theme` groups colours by role — brand (`ACCENT`, `CYAN`), state
(`SUCCESS`/`WARNING`/`DANGER`), surfaces (`PANEL_GLASS`, `PANEL_DEEP`, `ROW`, `ROW_HOVER`,
`ROW_ACTIVE`), strokes (`OUTLINE`, `DIVIDER`), shadows and a three-step text hierarchy. Every
screen and HUD widget reads from it, so a palette change restyles the whole client.

**Primitives.** `render/Render2D` adds `shadow` (stacked soft layers), `glass` (gradient body +
hairline + outline), `hairline`, `glowBar`, `fadeV` and banded gradients/corners/circles.

**Components.** `gui/UiKit` composes those primitives into window, card, toggle, slider, button,
chip, search field, wrapped tooltip and HUD-panel helpers, plus text metrics (`ellipsize`,
`wrap`) and `inside`. `gui/Glyphs` draws the six category icons procedurally from fills, so there
is no texture atlas to ship or bind.

**Click GUI (`ClickGuiScreen`).**

```
+-----------------------------------------------------------------+
|  ◆ LUMIN            [ ⌕ Search modules ]              v1.0.2 x  |
+---------+-----------------------+-------------------------------+
|  Combat |  COMBAT        4      |  Player ESP          [ o  ]   |
|  Visual |  Auto Clicker         |  Boxes, health, gear…         |
|  ESP    |  Player ESP     [ o ] |  --------------------------   |
|  HUD    |  Totem Manager        |  Keybind            [ B ]     |
|  Macros |                       |  Mode               [ 3D ]    |
|  Misc   |                       |  Range      -------o------ 64 |
+---------+-----------------------+-------------------------------+
| profile: default      Panic  HUD  Save  Reload      3 enabled  |
+-----------------------------------------------------------------+
```

- brand header with gradient wordmark, live version, global search and a close button;
- category rail with glyphs, per-category enabled counts and an active glow bar;
- module rows with state dot, inline toggle, info chip and keybind; hovering shows the module
  description as a tooltip;
- inspector with a large toggle, wrapped description, keybind capture row and typed setting rows
  (toggle, slider, enum chip, colour swatch with four gradient RGBA channels, inline string
  editor with caret);
- footer with profile cycling, Panic (disable everything), HUD editor, Save and Reload;
- opening animation (eased scale + fade), ambient accent/cyan backdrop wash, shadows and
  hover states; search and tooltip text are re-wrapped only while the screen is open.

**HUD editor (`HudEditorScreen`).** 24 px guide grid with heavier 120 px lines, safe-margin
guides, glass chips with corner ticks around every widget, centre snap guides while dragging,
live pixel/anchor readout, arrow-key nudging (Shift = 5 px), right-click hide, `R` reset and a
toolbar with Save / Reset / Done.

---

## 5. Events

`events/EventBus` is a tiny typed bus: `register(Object)` scans declared methods annotated with
`@EventHandler` that take exactly one parameter, and `post(event)` dispatches by exact event
class with per-handler try/catch. It is used today for `ModuleToggleEvent` (toast
notifications) and `TickEvent`. It exists so cross-cutting features (notifications, future
analytics/HUD caches) never need hard references into modules.

---

## 6. Commands and macros

`CommandManager` registers a Brigadier tree under `/lumin` (alias `/l`) through
`ClientCommandRegistrationCallback`, using `FabricClientCommandSource` feedback for output.

`MacroManager` stores named step lists in `macros.json` and executes one step per tick (with
`wait:<ticks>` support). Steps can send chat, run a command, toggle a module or open the GUI.
Macros only fire while the `Macros` module is enabled — an explicit, user-visible kill switch.

---

## 7. Verification

The repository builds with `./gradlew build` (JDK 25, Loom 1.20, Gradle 9.9.4). A GitHub
Actions workflow runs on every push:

1. validates the Gradle wrapper,
2. compiles against Minecraft 26.3 + Fabric API 0.170.0+26.3,
3. uploads `build/libs/`,
4. on failure, posts the javac diagnostics as a comment on the automation issue so build
   breakage is observable without full log access.

The API surface used by Lumin is intentionally narrow — `GuiGraphicsExtractor`, HUD registry,
`Identifier`, `Minecraft.gui.(screen|setScreen|hud)`, `Camera`-free projection, `KeyEvent`/
`MouseButtonEvent`, `InputConstants`, `BuiltInRegistries`, chunk block entities. Each of those
appears in only one or two places, which is what makes the porting checklist below short.

---

## 8. Porting checklist (next Minecraft version)

1. `gradle.properties`: bump `minecraft_version`, `loader_version`, `loom_version`,
   `fabric_api_version` (verify each against the Fabric meta site / GitHub tags first).
2. `src/main/resources/fabric.mod.json`: the `depends` block is templated from those
   properties — no manual edit needed.
3. Rebuild. Compile errors, if any, will cluster in:
   - `core/Input.java` (key polling + key names),
   - `render/Camera.java` (`options.fov()`, `getEyePosition`, `getViewYRot/XRot`),
   - `hud/HudManager.java` (`DeltaTracker` partial tick),
   - `gui/GuiInput.java` (input event accessors),
   - `gui/ClickGuiScreen.java` / `HudEditorScreen.java` (screen overrides),
   - `utils/ChatUtil.java` (chat sink).
4. Runtime smoke test: HUD layers, click GUI, ESP boxes, storage scan, commands.

Because every one of those points is a single file with a single call, a major version bump is
a contained patch rather than a rewrite.

---

## 9. Known limitations

- **No occlusion**: ESP draws over terrain (screen-space overlays have no depth buffer access).
- **First-person camera only**: the projection uses the player's eye and view rotation; third
  person offsets are ignored.
- **Module binds are client-owned**: they are polled directly, so they do not appear in the
  vanilla Controls screen (the two GUI hotkeys are registered as vanilla key mappings).
- **No text input in the GUI yet** (`StringSetting` values are displayed but not editable);
  presets are edited in JSON.
- **Auto Clicker is tick-bound**: clicks are injected through the attack key mapping, so the
  practical ceiling is ~16 CPS.
- **No mixins in 1.0**: anything that requires hooking vanilla internals (no-hurt-cam, block
  outline colour, chat tweaks) is deferred to a future, feature-flagged mixin layer.
