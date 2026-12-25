<div align="center">

# LUMIN CLIENT

**A modular, client-side utility and visual suite for Minecraft Java Edition 26.3**

Built on Fabric · targets `minecraft 26.3` · Java 25 · verified by CI on every push

</div>

---

## What this is

Lumin is a **client-side Fabric mod** with its own module framework, ESP suite, HUD system,
click GUI, config profiles, keybinds, chat commands and macro engine. It never touches the
server, never sends crafted packets, and contains **no anti-cheat bypasses, no stealth
injection and no security evasion** of any kind.

It is intended for **private worlds, single-player testing, trainer maps and servers where
you have explicit permission**. Combat assistance modules (`Aim Assist`, `Auto Clicker`)
ship **disabled by default** and are documented as private/authorised-testing tools.

---

## Verified toolchain

Every version below was checked against the live Fabric/Mojang ecosystem before the build
files were written, and the project is compiled on every push by GitHub Actions.

| Component | Version | Notes |
|---|---|---|
| Minecraft | **26.3** | target of `gradle.properties` → `minecraft_version` |
| Fabric Loader | 0.20.1 | current stable release |
| Fabric API | 0.170.0+26.3 | the Fabric API build published for 26.3 |
| Fabric Loom | 1.20 | current release |
| Gradle | 9.9.4 | wrapper included |
| Java | 25 | required by Minecraft 26.x |
| Mappings | official (Mojang) | since 26.x Loom defaults to official mappings — no `yarn_mappings` needed |

> **Compatibility note.** Since Minecraft 26.x, `InputConstants.isKeyDown(int)`, the HUD
> registration API (`HudElementRegistry`), `GuiGraphicsExtractor`, `Identifier` (formerly
> `ResourceLocation`) and the event-object input model (`KeyEvent`, `MouseButtonEvent`) are
> all in use here — this client was written against those APIs, not against 1.21-era ones.

---

## Build

```bash
./gradlew build          # jar in build/libs/
./gradlew runClient      # launch a dev client (requires a JDK 25 toolchain)
```

Installing: drop the produced `lumin-client-1.0.2.jar` into `.minecraft/mods` next to
Fabric Loader 0.20.1+ and Fabric API 0.170.0+26.3.

CI (`.github/workflows/build.yml`) builds on JDK 25, validates the Gradle wrapper, runs the
unit test suite (15 tests over settings, serialisation, colour maths and angle helpers) with a
gate that fails the build if the suite stops executing, uploads `build/libs/` as an artifact,
and — when a build fails — posts the javac diagnostics as a comment on the automation issue so
failures are auditable from outside CI.

---

## Nothing renders until you ask

Every module — ESP, HUD widget, crosshair — starts **disabled**. Joining a world draws nothing
until you enable a feature, and the world-overlay pass exits before touching the camera when
nothing is enabled. The only default-on module is `Performance` (Misc), which draws nothing and
merely owns the draw budget described below.

## Performance model

The renderer is cost-based rather than size-based, so a box that fills the screen costs the same
as a small one:

- a 3D box is **13** GUI fills (1 silhouette + 12 edges), a 2D box **5**, a tracer **1**;
- gradients use ≤ 16 bands, rounded corners ≤ 12 rows, circles ≤ 24 bands — never per pixel;
- `RenderBudget` caps the whole overlay pass (default **8 000** primitives/frame) and each
  module is skipped once the budget is spent, so frame time cannot run away;
- entity loops stop at **128** entities (distance-sorted), block scans run incrementally
  (~1 200 lookups ≈ 1 ms per tick) instead of in one hitch;
- projections, strings and sorting are cached per tick; nothing allocates per entity.

`Performance` (Misc) exposes those three ceilings plus a **Low-End Mode** for very weak PCs.

## Interface

The client ships one design system used by every surface (GUI, HUD widgets, editor, toasts):

- **Click GUI** (`Right Shift`): gradient brand header with global module search, category rail
  with glyphs and enabled counts, module list with inline toggles / info chips / keybinds,
  inspector with tooltips and typed controls (toggles, sliders, enum chips, RGBA gradient colour
  channels, inline text editing), and a footer with profile switching, **Panic**, HUD editor,
  Save and Reload.
- **HUD editor** (`Right Alt`): guide grid with safe margins, glass chips and corner ticks around
  every widget, centre snap guides, live position readout, arrow nudging (Shift = 5 px),
  right-click hide, `R` to reset.
- **Widgets**: glass panels with a glowing accent edge, category-tinted array list rows that
  slide in, gradient wordmark, animated health/durability bars.
- **Toasts**: shadowed glass cards with a state dot, subtitle and a lifetime bar.

Everything is drawn from cheap primitives (rounded rects, banded gradients, single-quad lines)
and respects the same draw budget as ESP.

## Feature checklist

| Area | Included |
|---|---|
| ESP | 2D/3D boxes, fill, glow, names, distance, health bars, gear, skeletons, storage / entity / item / block ESP, tracers, off-screen arrows, per-type filters, render distance |
| Combat | Aim assist (private/authorised use, off by default), crystal PvP info + break preview, totem tracking, auto clicker with CPS, hit timing, velocity, reach HUD, target HUD, armour durability, inventory management |
| Visuals | Fullbright, zoom, custom crosshair, trajectory prediction |
| HUD | Watermark, module list, stats, coordinates, compass, keystrokes, armour, totems, target, reach, velocity, hit timing |
| System | Independent module manager, keybinds, `/lumin` commands, JSON config + profiles, macros, event bus, per-frame render budget, notifications, error isolation |

## Feature overview

### Core framework
- Independent **module system** with registration, lifecycle (`onEnable`/`onDisable`/`onTick`),
  per-module keybinds, enable counters and **failure isolation** (a throwing module is
  logged and disabled instead of crashing the client).
- 7 categories: `Combat`, `Visuals`, `ESP`, `HUD`, `Macros`, `Misc`.
- Typed **settings** engine: booleans, doubles (with min/max/step/suffix), ints, enums,
  ARGB colours (with alpha), strings and visibility rules (`visibleWhen`).
- **JSON config** with named profiles, atomic writes and corrupt-file quarantine.
- Lightweight **event bus** with `@EventHandler` reflection dispatch (used for module
  toggle notifications today, ready for more).
- Chat **commands** via Brigadier (`/lumin`, alias `/l`).
- **Macro engine** with key triggers, waits, commands, chat and module toggles.

### ESP suite (world layer)
| Module | Highlights |
|---|---|
| `Player ESP` | 2D **and** 3D boxes, gradient health bars, names, distance, held-item/armour summary, friend colouring, articulated **skeleton** |
| `Entity ESP` | hostiles/passives, health, names |
| `Item ESP` | dropped items, stack labels, "valuable only" filter |
| `Storage ESP` | chests, trapped chests, barrels, shulkers, ender chests, hoppers, furnaces, brewing stands (chunk block-entity scan, 500 ms cache) |
| `Block ESP` | ore highlighting + crystal bases, budgeted scan |
| `Tracers` | per-type lines from crosshair or hotbar |
| `Directional Arrows` | edge-of-screen arrows for off-screen players |

All ESP modules share range, box style (`2D`, `3D`, `Both`, `Off`), fill/outline colour,
thickness, tracer origin and colour settings.

### Combat utilities
`Aim Assist` (smooth, cone-limited, off by default) · `Auto Clicker` (CPS + jitter, weapon/target
gating) · `Crystal Info` (crystal highlighting, danger rings, placement-spot visualisation) ·
`Totem Manager` (stock tracking, pop warnings — **no** automated offhand swapping) ·
`Inventory Manager` (free-slot and durability warnings, `/lumin inv` dumper) · `Target HUD` ·
`Reach` · `Hit Timing` (cooldown ring + READY cue) · `Velocity` (speed + knockback arrow).

### HUD
Watermark · Module List (animated) · Stats (FPS/ping/entities) · Coordinates · Compass ·
Keystrokes · Armor durability · Totems · toast notifications · drag-and-drop **HUD editor**
with edge snapping and alignment grid.

### Visuals
`Crosshair` (style/size/gap/thickness, tints red on target) · `Trajectory` (bows, pearls,
potions, tridents) · `Zoom` (hold-to-zoom with smoothing) · `Fullbright`.

---

## Keybinds & commands

| Action | Default |
|---|---|
| Open click GUI | `Right Shift` |
| Open HUD editor | `Right Alt` |

Module keybinds are unbound by default and assigned in the GUI (`Bind` row → press a key,
`ESC` clears). Module binds never fire while a screen is open.

```
/lumin                        help
/lumin toggle <module>        toggle a module
/lumin list [category]        module overview
/lumin gui | hud              open the click GUI / HUD editor
/lumin panic                  disable everything
/lumin config save|reload|reset|profiles|load <profile>
/lumin friend add|remove|list <name>
/lumin macro list|add|remove|run <name>
/lumin inv                    dump your inventory to chat
```

---

## Configuration

```
.minecraft/config/lumin/
├── active_profile.txt        last used profile
├── profiles/
│   ├── default.json          modules, settings, keybinds, anchor positions, friends
│   └── <profile>.json
└── macros.json               macro definitions
```

A profile is a flat JSON document:

```json
{
  "schema": 1,
  "meta": { "client": "1.0.2", "minecraft": "26.3" },
  "modules": {
    "Player ESP": {
      "enabled": true,
      "key": -1,
      "anchorX": 0.01, "anchorY": 0.01,
      "settings": { "Range": 64.0, "Box": "BOX_3D", "Fill": "409B7BFF" }
    }
  },
  "friends": { "uuids": [], "names": ["ally"] }
}
```

Saving happens on GUI close, on client shutdown and every 60 s. Writes are atomic
(`.tmp` + move); unreadable profiles are renamed to `*.corrupt-<timestamp>` instead of being
overwritten, and malformed individual settings fall back to their defaults.

---

## Architecture at a glance

```
com.lumin
├── LuminClient            entrypoint: registry → config → HUD layers → commands → tick hooks
├── core/                  Module, ModuleManager, Category, Input, Theme, FriendManager
├── config/                ConfigManager, Setting + typed settings
├── events/                EventBus, @EventHandler, ModuleToggleEvent, TickEvent
├── render/                Camera (view/projection maths), EspRenderer, Render2D
├── hud/                   HudManager (Fabric HUD layers), HudModule, WorldOverlay, widgets
├── modules/               ModuleRegistry + esp/, combat/, visuals/ implementations
├── gui/                   ClickGuiScreen, HudEditorScreen, GuiInput, ClickGuiManager
├── macros/                MacroManager (key-triggered step queues)
├── commands/              Brigadier command tree
└── utils/                 block/entity/target/chat helpers, notifications, timers, maths
```

**Rendering strategy.** ESP is projected to screen space by Lumin's own camera maths
(`render/Camera`) and rasterised through the GUI layer (`Render2D` → `GuiGraphicsExtractor#fill`),
with painter-sorted 3D faces. Two consequences: no dependency on Minecraft's internal
submit/render-pipeline internals (which churn between snapshots), and both HUD and ESP inherit
vanilla visibility rules (F1, debug screen, spectator). Details, trade-offs and the porting
checklist live in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md); the full settings reference is
in [`docs/MODULES.md`](docs/MODULES.md).

---

## Scope & fair play

Lumin deliberately stays inside legitimate client-mod territory:

- **No** anti-cheat bypass, packet manipulation, stealth injection, or security evasion.
- **No** automated inventory/totem moving, no trigger-bot-style packet automation.
- Combat assistance is opt-in, off by default, and documented for private or authorised use.
- The client only reads the game state and renders overlays; it never modifies world data.

---

## Roadmap

- Optional mixin layer (no-hurt-cam, block-outline colour, chat tweaks) with feature flags.
- ESP occlusion testing via a depth-readback pass.
- Text-input fields (module search, string settings) in the click GUI.
- Additional HUD widgets (potion timers, scoreboard, ping graph).
- Config preset sharing (export/import JSON via the clipboard).

## License

MIT — see [`LICENSE`](LICENSE).
