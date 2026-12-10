# EasyClient

EasyClient is a client-side Minecraft `26.3` utility mod for Fabric and NeoForge. It provides a module system, draggable HUD, profiles, custom capes, an in-game OCS script editor, resource-pack tools, and external addon loading.

## Requirements

- Minecraft `26.3`
- Java `25`
- Fabric Loader `0.20.1+` and Fabric API `0.167.0+26.3`
- NeoForge `26.3.0.118+`
- Architectury API `22.0.6+`

## Build

```bash
./gradlew build --no-daemon
```

Outputs:

- `build/forgix/EasyClient-26.3-universal.jar`
- `fabric/build/libs/easyclient-fabric-26.3.0.jar`
- `neoforge/build/libs/easyclient-neoforge-26.3.0.jar`

Install the universal jar in `mods/`, or the platform-specific jar for your loader.

## Controls

| Action | Default |
| --- | --- |
| Open ClickGUI | Right Shift |
| Freelook | Left Alt |
| Smooth Zoom | C |
| Toggle Sprint | R |
| Server Seed copy | F6 |
| Request `/seed` | F7 |
| Search Nether structure seeds | F8 |

All keybinds are configurable in the ClickGUI.

## Modules

### Non-HUD toolkit

Open the ClickGUI with **Right Shift**. Each of the 40 tools below can be enabled separately. For Travel, Inventory, and Controls, expand the module card and assign **actionKey**. Keys start unbound, fire once per press, and do nothing while a menu or chat is open. Alerts need no key: they check every 10 game ticks and post a local message when a condition starts, not continuously while it holds. Controls change the corresponding vanilla setting and save it; press again to switch it back.

| Travel | Inventory | Alerts | Controls |
| --- | --- | --- | --- |
| Portal Calculator — copy converted Nether/Overworld X/Z | Stack Census — count exact matches for the held stack | Low Health Bell — at or below 3 hearts | Subtitle Switch |
| Build Survey — mark two corners for dimensions and volume | Pack Manifest — copy sorted item totals | Sprint Fuel — at or below 6 food points | Outline Switch |
| Chunk Corners — report chunk bounds | Empty Hand — select an empty hotbar slot | Surface Reminder — below 100 air ticks | View Bob Switch |
| Cardinal Snap — face the nearest cardinal direction | Food Finder — select food without eating it | Full Pack Notice — all 36 slots occupied | Lightning Dimmer |
| Level Camera — reset pitch without changing heading | Torch Finder — select a torch or lantern | Quiver Check — bow without ammo | Crouch Mode |
| Death Coordinates — report the last known death and dimension | Block Palette — cycle hotbar building blocks | Freeze Warning — freezing begins | Auto Step Switch |
| Light Probe — sample block and sky light | Fresh Spare — select the least damaged hotbar copy | Fire Warning — player catches fire | Wheel Steps |
| Block Inspector — copy a targeted block ID | Item Identifier — copy the held item ID | Thunder Watch — thunderstorm active | Minecart Camera |
| Rangefinder — measure eye-to-target distance | Material Budget — total carried building blocks in groups of 64 | Build Ceiling — within 4 blocks of the top | Chat Draft Switch |
| Lap Stopwatch — press to start, press to finish | Projectile Kit — cycle bow, crossbow, and trident | Void Warning — below minimum build height | Shadow Switch |

### HUD

Enable these independently in the HUD tab; drag them in the HUD Editor and set each readout's color in its module settings.

- Breath Monitor: air in seconds, hidden when full.
- Tool Life: remaining and maximum durability of your held tool.
- Pack Space: free hotbar and backpack slots out of 36.
- Chunk Position: chunk X/Z and local block X/Z, including negative world coordinates.
- Next Level: current level and XP still needed.

- FPS
- Coordinates
- Keystrokes with real CPS
- CPS Counter
- Toggle Sprint
- Armor Status
- Potion HUD
- Ping
- Server IP
- Server Seed

### PVP

- Team Guard and Pet Guard: cancel direct melee attacks against allied players or your own tamed animals, respectively.
- Swing Coach: report early attacks locally (default charge threshold 90%, configurable from 10% to 100% in steps of 5%).
- Charge Meter: show a colored recharge bar beneath the crosshair until the next attack is fully charged.
- Hit Color
- AutoGG

### Render

- Cinema Bars: customizable color and letterbox height, 1–25% of the screen per bar (default 8%).
- Composition Grid: rule-of-thirds framing guides with a configurable color.
- Center Dot: colored crosshair point with a radius of 0–4 GUI pixels (default 1).
- Damage Border: colored screen edges that fade as the player's hurt timer expires.
- Smooth Zoom
- Freelook
- Fullbright

### Utility

- Copy Position: press `F9` to copy your block coordinates to the clipboard. Enable **targetBlock** to copy the block under the crosshair instead. The key is configurable; nothing is sent to chat.
- Hotbar Reserve: when your selected stack runs out, switches to a matching stack elsewhere in the hotbar. Matching includes item components. It never moves items between inventory slots.
- Durability Alert: gives a local warning when your held tool reaches **10%** durability or less. Set the threshold from **1% to 50%**.
- Auto Sprint
- Capes
- ClickGUI

### World

- Server Seed

## HUD and profiles

The ClickGUI includes:

- Module search and category tabs
- Expandable module cards with settings
- Draggable HUD editor
- Color pickers, sliders, toggles, mode settings, text settings, and keybind capture
- Profile save/load/switch/import/export
- OCS script editor
- Cape manager
- Resource-pack downloader

Profiles and configuration are stored under the EasyClient game directory.

## Capes

Open `ClickGUI -> Capes`.

- Drag a local PNG from your file manager onto the **Capes** screen, or paste its full path and click **Import**. The client copies the image into its cape library and equips it; duplicate names get a numbered suffix. You can also place PNGs directly in `easyclient/capes/` and click **Refresh**.
- Use a Minecraft cape atlas at `64×32` or an integer multiple, up to `4096×2048` and **16 MiB** per PNG. For example, `512×256` and `1024×512` use the same layout at higher detail. Images stay at their native resolution.
- Select a cape from the list
- Or download a cape from a direct image URL
- The selected cape is applied to your local player model
- Vanilla capes can be hidden with the `Capes` module setting

## Server Seed

`Server Seed` is disabled by default.

- In singleplayer, it reads the integrated server seed directly.
- In multiplayer, it passively samples loaded Nether bedrock and can search a bounded range of 48-bit structure seeds.
- `F8` starts the structure-seed search. The maximum candidate count is configurable in the module settings.
- `F7` requests `/seed` when the server permits it, and the module parses the response.
- `F6` or clicking the HUD copies the current seed.

## OCS scripts

OCS is a small event/condition/action language. Example:

```text
on chat if chat_contains "hello" then message "Hello!"
on key if key_down 72 then display_hud_text "H key pressed"
on tick if health < 10 then display_hud_text "Low health!"
```

Events: `tick`, `hud`, `key`, `chat`, `attack`.

`key_down` fires once on press; `key_up` fires on release. `air` (ticks) and `saturation` accept numeric comparisons; `burning` is true while the player is on fire. The visual editor includes an AirBelow condition. For example:

```text
on tick if air < 100 then display_hud_text "Surface for air"
on key if key_up 72 then message "H released"
```

Conditions include `always`, `health`, `food`, `xp`, `y`, `target_health`, `chat_contains`, `chat_equals`, `key`, `key_down`, `module_enabled`, `module_disabled`, `target_type`, `sneaking`, `sprinting`, `on_ground`, `holding_item`, and `server_ip_matches`.

Actions include `message`, `chat`, `log`, `toggle`, `enable`, `disable`, `set`, `cancel`, `display_hud_text`, `play_sound`, and `switch_profile`.

## External addons

Put addon archives in `.minecraft/easyclient/modules/`. EasyClient scans and hot-reloads them.

An addon archive contains `module.json` at its root and either:

- `main.ocs` for an OCS addon
- `main.jar` for a Java addon

Java addons extend `io.cribest7890.easyclient.api.EasyModule` and must use the public API package. See `example-addon/` for working OCS and Java examples.

## Project layout

```text
common/       Shared client code, API, modules, mixins, UI, OCS
fabric/       Fabric entrypoint and Mod Menu integration
neoforge/     NeoForge entrypoint and config screen
example-addon/ Addon templates
```

## License

LGPL-3.0-or-later.

## 💖 Support the Project

Want to support development? You can donate using a **credit/debit card** (converted automatically to USDC digital dollars) or send crypto directly:

### Option 1: Pay with Card (Visa / Mastercard / Apple Pay)
1. Open **[Mt Pelerin](https://mtpelerin.com)** or **[Ramp Network](https://ramp.network)**
2. Select **USDC** on the **Base** (or **Polygon**) network and enter your donation amount
3. Paste my wallet address when asked where to send it:
```text
0x5d0609d0f3A86f34b2578E6BFa3A078e7c4b2354
```

### Option 2: Direct Crypto Transfer
Send **USDC (Base, Polygon, or Ethereum)** directly to:
```text
0x5d0609d0f3A86f34b2578E6BFa3A078e7c4b2354
```


