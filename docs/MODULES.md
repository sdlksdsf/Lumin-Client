# Module reference

Every module can be toggled from the click GUI, `/lumin toggle <name>` or its keybind.
Defaults shown in **bold**. Settings marked *conditional* only appear when their parent
option is enabled.

---

## ESP

Shared by every ESP module (`EspModule`):

| Setting | Type | Default | Description |
|---|---|---|---|
| Range | 8–256 m | **64 m** | maximum render distance |
| Box | enum | **BOX_3D** | `BOX_2D`, `BOX_3D`, `BOTH`, `OFF` |
| Fill | ARGB | module-specific | box fill colour |
| Outline | ARGB | module-specific | outline + label colour |
| Thickness | 0.5–4 px | **1.5 px** | outline thickness |
| Glow | bool | **off** | soft halo behind the box |
| Glow Spread | 1–8 px | **3 px** | halo radius (conditional) |
| Tracers | bool | **off** | draw a line to the target |
| Tracer Origin | enum | **BOTTOM** | `CROSSHAIR` or `BOTTOM` (conditional) |
| Tracer Colour | ARGB | = outline | (conditional) |

### Player ESP
Adds: **Names** (on), **Health** bar (on), **Equipment** summary (on), **Skeleton** (off),
**Friends** included (on), **Friend Colour** (cyan).
Renders: box (2D/3D/both), left-side gradient health bar, name + distance tags, held-item and
armour summary, optional joint skeleton, colour-coded friends.

### Entity ESP
Fill `0x30FF9F43`, outline `0xFFFF9F43`. Adds **Hostiles** (on), **Passives** (off),
**Names** (on), **Health** (on) and **Filter** — a comma separated name whitelist
(e.g. `zombie, skeleton`, blank = everything). Editable in the GUI: click the row and type;
`Enter` commits, `Esc` cancels, `Backspace` edits.

### Item ESP
Fill `0x30FFD166`, outline `0xFFFFD166`. Adds **Labels** (on), **Valuable Only** (off —
filters for diamond/netherite/emerald/gold/totem/elytra/shulker).

### Storage ESP
Fill `0x30FFC46B`, outline `0xFFFFC46B`. Adds **Labels** (on), **Slots** (off, reserved).
Covers chests, trapped chests, barrels, ender chests, all shulker boxes, hoppers, dispensers,
droppers, furnaces, blast furnaces, smokers and brewing stands, discovered through a
chunk block-entity scan every 500 ms within range. `getInfo()` shows the live count.

### Block ESP
Fill `0x30FF5D7E`, outline `0xFFFF5D7E`. Adds **Ores** (on), **Crystal Bases** (off),
**Labels** (off). Budgeted scan: radius min(range, 24), vertical ±min(10, radius/2),
max 4000 hits, refreshed every 1.2 s.

### Directional Arrows
**Friends** (on), **Range** (**128 m**). Draws an edge-of-screen arrow toward every off-screen
player within range (friends in cyan, others in the danger colour).

---

## Visuals

### Tracers
Range **96 m**, Origin **BOTTOM**, **Players** (on), **Hostiles** (on), **Passives** (off),
**Items** (off), per-type colours, Thickness **1.0 px**.

### Crosshair
Style **CROSS** (`CROSS`, `DOT`, `CIRCLE`, `RING`), Size **6 px**, Gap **2 px**,
Thickness **1 px**, Colour white, **Target Tint** (on → turns red when aiming at an entity).
Hidden while a screen is open; composes with the vanilla crosshair.

### Trajectory
Dots **60**, Power **1.5×**. Simulates 0.99 drag + 0.05 gravity for bows (charge-scaled),
ender pearls, snowballs, eggs, splash/lingering potions, tridents and fishing rods.

### Zoom
Factor **4×** (1.5–12), **Smooth** (on). Hold the module bind to zoom; the original FOV is
restored on disable.

### Fullbright
Brightness **4×** gamma while enabled (1–16), previous value restored on disable.

---

## Combat

### Aim Assist  *(off by default — private / authorised testing only)*
Range **4.5 m**, FOV **60°**, Speed **35 %**, Max Step **18°/tick**, **Vertical** (on),
**Players Only** (on), **Ignore Friends** (on), **On Click** (on — only assists while attacking).
Rotates the camera toward the best target inside the cone with clamped, frame-independent steps.
`getInfo()` shows the target distance.

### Auto Clicker
CPS **8** (1–16), Jitter **1.5**, **Weapon Only** (on), **Target Only** (off).
Clicks are injected through the vanilla attack key mapping (same code path as a real mouse),
released automatically on disable or when a screen opens.

### Crystal Info
Range **12 m**, **Crystals** (on), **Placement Spots** (on), **Danger Rings** (on),
Danger Radius **6 m**. Crystal labels show the distance and `BREAK OK` when the crystal is
inside vanilla survival reach. Highlights end crystals (red when within the danger radius) and every
obsidian/bedrock position where a crystal could be placed. Strictly informational.

### Totem Manager
Warn At **1**, **Offhand Check** (on), **Chat Alerts** (off). Tracks total totems of undying,
announces pops and low stock, reminds you when the offhand is empty. No automated swapping.

### Inventory Manager
Free Slot Warn **3**, **Durability Warn** (on), **Notifications** (on). Warns on low free
slots and nearly broken gear; `/lumin inv` dumps the inventory with durability to chat.

### Target HUD / Reach / Hit Timing / Velocity (HUD widgets in the Combat category)
- **Target HUD** — name, distance, gradient health bar, HP text, armour value for the entity in
  your crosshair (falls back to the last target).
- **Reach** — live distance to the focused entity, coloured green/amber/red.
- **Hit Timing** — cooldown ring around the crosshair plus a `READY` cue at full charge.
- **Velocity** — horizontal speed (blocks/tick), bar and knockback direction arrow.

---

## HUD

| Widget | Description |
|---|---|
| Watermark | LUMIN wordmark + version |
| Module List | enabled modules, animated slide-in, category accents, per-module info |
| Stats | FPS, ping, loaded entity count |
| Coordinates | X/Y/Z, facing, dimension |
| Compass | heading strip with cardinal ticks and yaw |
| Keystrokes | W/A/S/D, LMB/RMB with pressed-state highlighting |
| Armor | four worn pieces with durability % |
| Totems | totem count panel |

All HUD widgets are repositionable in the HUD editor (`Right Alt`), have normalised anchors
that survive resolution changes, and snap to screen edges.

---

## Macros

`Macros` module: enables macro execution (`getInfo()` = loaded macro count).
Macros live in `config/lumin/macros.json`; each has a name, an optional key code and a list of
steps: `wait:<ticks>`, `cmd:<command>`, `chat:<text>`, `toggle:<module>`, `gui`.
Manage them with `/lumin macro list|add|remove|run`.

---

## Using the menu

`Right Shift` opens the click GUI.

- **Rail (left)** - categories, each with a glyph and the number of enabled modules.
- **Module list (middle)** - click a row to select it, click the toggle (or right-click the row)
  to enable/disable, hover for its description.
- **Search (header)** - filters every category at once; clear it or pick a category to go back.
- **Inspector (right)** - enable toggle, keybind capture (`press a key…`, `Esc` unbinds),
  and that module's settings: toggles, sliders, enum chips (right-click cycles backwards),
  colour swatches (click to expand R/G/B/A gradient sliders) and inline text fields.
- **Footer** - cycle profiles, **Panic** (disable everything), HUD editor, **Save**, **Reload**.

`Right Alt` opens the HUD editor: drag widgets, nudge with the arrow keys (Shift = 5 px),
right-click to hide one, `R` to reset the layout, and use the toolbar to Save or finish.

## Performance controls

Every module ships **disabled**, so joining a world renders nothing at all until you enable
something. The single exception is the `Performance` module (Misc), which is on by default but
never draws anything — it only owns the renderer's ceilings.

| Setting | Default | What it does |
|---|---|---|
| Frame Budget | 8 000 | overlay primitives allowed per frame; the rest of the pass is skipped |
| Entity Cap | 128 | entities each ESP module may consider per frame (nearest win) |
| Scan Slice | 1 200 | block lookups per tick while Block ESP walks its grid (~1 ms) |
| Low-End Mode | off | clamps the three values above to 3 000 / 48 / 600 |

Each shape has a fixed draw cost, independent of how big it is on screen: a 3D box is 13 fills,
a 2D box 5, a tracer 1. If a machine still struggles, enable `Performance` and turn on
**Low-End Mode** first, then reduce **Range** on the ESP modules you use.
