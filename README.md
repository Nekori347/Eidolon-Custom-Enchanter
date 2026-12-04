# Eidolon: Custom Soul Enchanter

**English** | [简体中文](README_zh_CN.md)

<img src="docs/images/icon.png" alt="Eidolon: Custom Soul Enchanter" width="128" align="right">

This mod is an add-on for [Eidolon: Repraised](https://www.mcmod.cn/class/15864.html), built for Minecraft 1.21.1 NeoForge. It does **not** target the original Eidolon mod.

## Introduction

The Soul Enchanter is very powerful for its price, so players reach end-game gear carrying a large number of enchantments very easily. Eidolon: Repraised on its own exposes only two related settings: a per-item limit on how many times the Soul Enchanter may be used, and a limit on how many enchantments an item may already carry.

This add-on was made to take over the Soul Enchanter configuration completely, so that the experience cost, the item that is consumed and how much of it, the enchantment limits and the crafting recipe can all be tuned from the config file.

## Default changes

### Enchanting cost

By default the consumed item changes from a soul shard to a lesser soul gem, and the fee now scales with the vanilla anvil cost of the enchantment, the target enchantment level, and how many enchantments the item already carries.

The anvil cost is the value Minecraft defines per enchantment: Sharpness costs 1, Unbreaking costs 2, Fortune and Looting cost 4. Enchantments added by other mods are priced by their own anvil cost as well.

**Material cost**

- Original: one soul shard per enchantment, flat.
- New: the tier base is chosen from the enchantment's vanilla anvil cost, then grows with the target level.

```
material cost = tier base + (target level - 1) * cost per level
```

For example, under the default config, Sharpness I, III and V cost 2, 4 and 6 lesser soul gems, while the more expensive Fortune I, II and III cost 6, 7 and 8 lesser soul gems.

**Experience cost**

- Original: decided by the target enchantment level, capped at 5 levels.
- New: the base is computed from the vanilla anvil cost and the target level, and an extra charge is added for every enchantment the item already carries.

```
experience cost = ceil(anvil cost * target level * experience multiplier)
                + existing enchantment count * extra charge
```

For example, under the default config, raising Looting to level II on an item that already has two enchantments:

```
anvil cost        : 4
target level      : 2
existing enchants : 2

material cost = 6 + (2 - 1) * 1 = 7 gems
experience cost = 4 * 2 * 2.0 + 2 * 2 = 20 levels
```

The existing enchantment count is taken from the item's state **before** the enchantment is applied, so upgrading an existing enchantment counts it too.

Both costs are capped by the configured limits.

By default a single enchantment consumes at most 10 lesser soul gems and 30 experience levels.

The experience cost is the number of levels that is actually taken. A player with 40 levels who performs a 30 level enchantment is left with 10.

![The Soul Enchanter enchanting screen](docs/images/enchanting.png)

The material hint, the experience icons and the cost description on the enchanting screen all follow the configuration automatically.

### Crafting recipe

The default recipe makes the Soul Enchanter noticeably harder to build, requiring more magic materials and high-end resources.

![Default Soul Enchanter recipe](docs/images/recipe.png)

The central 3x3 and the four outer slots of the arcane worktable can all be changed in the config file, and the recipe shown in the Codex and in JEI updates with them.

## Configuration file

All settings live in a single TOML file named `eidolon_custom_enchanter-server.toml`, inside the `config/` folder of the instance or server root.

- Single player: `.minecraft/config/eidolon_custom_enchanter-server.toml`
- Dedicated server: `<server directory>/config/eidolon_custom_enchanter-server.toml`

The file is server-authoritative; clients receive the same values through NeoForge config synchronisation. Changes take effect after re-entering the world or restarting the server. When edited through the in-game config screen, NeoForge shows its own restart prompt for the options that need one.

The file carries bilingual (Chinese and English) comments, and an in-game config screen is available (see [Requirements](#requirements)).

Below are the defaults and what each option does.

### Material cost

```toml
[material]

# Consumed item id
item = "eidolon_repraised:lesser_soul_gem"

# Base material cost, chosen by the enchantment's vanilla anvil cost
tier1Cost = 2    # cost <= 1
tier2Cost = 4    # cost == 2
tier3Cost = 6    # cost 3 to 4
tier4Cost = 10   # cost >= 5

# Extra material for each target level above the first
costPerLevel = 1

# Upper bound of the material cost of a single enchantment
maxCost = 10
```

### Experience cost

```toml
[experience]

# Base experience multiplier
costMultiplier = 2.0

# Extra experience levels for each enchantment the item already has
costPerExistingEnchantment = 2

# Upper bound of the experience levels actually removed
maxCost = 30
```

### Enchantment limits

```toml
[limits]

# How many times a single item may be enchanted at the Soul Enchanter
soulEnchanterMaximumUses = -1

# How many enchantments an item may already carry to be accepted
soulEnchanterMaximumEnchantments = -1
```

These two come from Eidolon: Repraised itself; with this add-on installed they are configured here. A negative value means unlimited.

### Crafting recipe

```toml
[recipe]

# Central crafting area
topLeft      = "eidolon_repraised:magic_ink"
topCenter    = "eidolon_repraised:codex"
topRight     = "eidolon_repraised:magic_ink"

middleLeft   = "eidolon_repraised:gold_inlay"
middleCenter = "minecraft:enchanting_table"
middleRight  = "eidolon_repraised:gold_inlay"

bottomLeft   = "minecraft:obsidian"
bottomCenter = "minecraft:crying_obsidian"
bottomRight  = "minecraft:obsidian"

# Outer auxiliary materials
outerTop     = "eidolon_repraised:prestigious_palm"
outerRight   = "eidolon_repraised:resolute_belt"
outerBottom  = "minecraft:netherite_ingot"
outerLeft    = "eidolon_repraised:resolute_belt"
```

Each slot takes an item id; an empty string `""` leaves the slot empty. At least one outer slot must stay filled.

## Requirements

- Minecraft 1.21.1
- NeoForge
- Required dependency: [Eidolon: Repraised](https://github.com/Alexthw46/Eidolon-Repraised) 1.21.1-0.5.0.9 or newer
- Simplified Chinese and English
- In-game config screen
- Single player and multiplayer servers

On a server the add-on has to be installed on both the client and the server; the balance settings are managed by the server.

### In-game configuration

The mod registers NeoForge's native config screen extension point, reachable from:

- NeoForge's Mods list -> select this mod -> Config
- [Configured](https://www.curseforge.com/minecraft/mc-mods/configured) (if installed)
- [Catalogue](https://www.curseforge.com/minecraft/mc-mods/catalogue) (if installed)

Those config managers are optional and are not dependencies of this mod.

## Credits

- Elucent — Eidolon
- Alexthw — Eidolon: Repraised

## License

This project is released under [GPL-3.0-only](LICENSE), copyright Nekori. The full text is in [LICENSE](LICENSE) and also travels inside every jar at `META-INF/LICENSE`.

### Asset provenance and licence chain

The Soul Enchanter GUI texture used by this add-on traces back to the original Eidolon by Elucent (BSD 3-Clause), was inherited and extended by Alexthw's Eidolon: Repraised, and was then modified by this add-on:

| Step | Author | Licence | Source |
| --- | --- | --- | --- |
| Eidolon (original) | Elucent | BSD 3-Clause | [Team-Eidolon/eidolon](https://github.com/Team-Eidolon/eidolon/blob/1.19.x/LICENSE.md), [CurseForge licence page](https://www.curseforge.com/minecraft/mc-mods/eidolon/license) |
| Eidolon: Repraised (1.21.1 port) | Alexthw | GPL-3.0-only | [Modrinth](https://modrinth.com/mod/eidolonrepraised), [GitHub](https://github.com/Alexthw46/Eidolon-Repraised) |
| This add-on (modified) | Nekori | GPL-3.0-only | this repository |

The full BSD 3-Clause text, including its copyright notice, the three conditions and the disclaimer, is in [LICENSES/BSD-3-Clause-eidolon.txt](LICENSES/BSD-3-Clause-eidolon.txt), and is also packed into every jar at `META-INF/LICENSES/`.

### Upstream asset actually used, and what this add-on changed

`src/main/resources/assets/eidolon_custom_enchanter/textures/gui/soul_enchanter.png`

**Taken from upstream**: `assets/eidolon_repraised/textures/gui/soul_enchanter.png` inside `eidolon_repraised-1.21.1-0.5.0.9.jar`. The 176x166 container background is reproduced as-is: 29,008 of its 29,216 pixels are byte identical to the upstream file (99.29%). That background originates with Elucent and was carried over by Alexthw. Alexthw's ten experience tier icons are reused as well.

**Changed by this add-on**:

1. The 24x24 material slot region at x 31..54, y 43..66 (208 pixels) was repainted: the soul shard slot art is replaced by a blank slot so the configured material can be drawn in it at runtime.
2. The copper frame around the material slot was cut out of the background and moved to its own region at (176, 43) on the 256x256 sheet, so it can be drawn separately over the slot.
3. The tier icons were split out of the button strip into their own region and duplicated into ten separate digitless icons, with bright and dark variants.

`src/main/resources/icon.png` is the project icon, drawn for this add-on. It is not derived from upstream art.

No upstream source code, class files or jar archives are redistributed in this repository. Eidolon: Repraised is resolved from a public Maven feed at build time and must be installed by the player at runtime.

**Noted once**: the license field inside the released Eidolon: Repraised jar still reads "All rights reserved", and its repository carries no LICENSE file, which does not match the GPL-3.0-only declared on its distribution page. It is recorded here for completeness only and is not treated as a blocker; the attribution chain above is what this project relies on.

Credits: Elucent — Eidolon; Alexthw — Eidolon: Repraised; Nekori — Eidolon: Custom Soul Enchanter.

If a rights holder considers this attribution or these licence terms incorrect, please open an issue on this repository and the relevant assets will be adjusted or removed.
