<h1 align="center">Create: Fluid Filter</h1>

<p align="center"><em>Let your Smart Fluid Pipes filter by fluid — without a bucket.</em></p>

An addon for [Create](https://github.com/Creators-of-Create/Create) that makes choosing a fluid filter
as easy as looking at it.

Normally, to tell a **Smart Fluid Pipe** which fluid to let through, you have to hold that fluid in a
container first — fill a bucket from the tank, carry it over, and hope you didn't spill anything.
The **Fluid Filter** is a fluid filter you can point at a fluid, or pick from a searchable list.
No buckets needed.

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.x |
| Requires | [Create](https://modrinth.com/mod/create) 6.0.x (developed against 6.0.10) |

## Features

- **Copy from the world.** Right-click a tank, any block that holds fluid, or a Create pipe to copy its fluid.
- **Copy from a source block.** Right-click a fluid source (water, lava, ...) in the world.
- **Pick from a list.** Right-click in the air (or at a block without fluid) to open a searchable
  list of every fluid in the game, including fluids from other mods. Click one, or press <kbd>Enter</kbd> to take the first match.
- **Clear.** <kbd>Shift</kbd> + right-click clears the selection.
- **Works like Create's own filters.** In survival the filter is consumed when placed in a filter slot,
  the old filter is handed back when you replace it, and it drops when the pipe is broken.
  In creative it is not consumed.
- **Readable at a glance.** The drop on the item icon is tinted with the selected fluid's colour, and the
  item name and tooltip show the fluid.
- **Creative tab.** Appears in Create's main creative tab, right next to the other filters.
- **Translations:** English, Russian, Ukrainian.

## Usage

| Action | Result |
|---|---|
| Right-click a tank / fluid container / Create pipe | Copies its fluid into the filter |
| Right-click a fluid source block | Copies that fluid |
| Right-click in the air (or a block with no fluid) | Opens the fluid list with search |
| <kbd>Shift</kbd> + right-click | Clears the filter |
| Right-click the filter slot of a Smart Fluid Pipe | Installs the filter into the pipe |

An **empty filter** in a filter slot lets nothing through (the same as an empty bucket would).

## Crafting

Shaped, in one row, the same pattern as Create's other filters:

```
[Copper Nugget] [Wool (any colour)] [Copper Nugget]
```

(Create's filter, attribute filter and package filter use iron, brass and zinc nuggets respectively.)
To change the recipe, edit `src/main/resources/data/fluidfilter/recipe/fluid_filter.json`.

## Building from source

Requirements: **Java 21**.

1. Copy the Create jar you want to build against into the `libs/` folder, for example
   `create-1_21_1-6_0_10.jar`. It is used for compilation only (`compileOnly`) and is **not** bundled into the mod.
2. Run:
   ```
   ./gradlew build        # Windows: gradlew.bat build
   ```
3. The mod jar is written to `build/libs/fluidfilter-1.0.0.jar`. Drop it into your `mods/` folder together with Create.

The first build downloads and prepares Minecraft and NeoForge, so it takes a few minutes.

### Troubleshooting

- **`Invalid Timestamp ... for 'file ...'` during the build.** Some files or folders have a broken
  modification date (this can happen after extracting an archive). Fix it with:
  ```
  find . -exec touch {} +
  ```
- **`package com.simibubi.create... does not exist`.** The Create jar is missing from `libs/`.
- **Deprecation warnings about `EventBusSubscriber.bus()`.** Harmless; they do not affect the mod.

## How it works

Create decides which fluid a fluid filter means by asking the filter item for its
`Capabilities.FluidHandler.ITEM` capability (the same way it reads a bucket). The Fluid Filter exposes
a read-only fluid handler with a single 1000 mB tank that contains the selected fluid. Nothing can be filled
into it or drained out of it, so the selection is never consumed by pumps, spouts, or item drains.

- The selected fluid is stored in the item's data component `fluidfilter:fluid` (the fluid's registry id).
- The item extends Create's `FilterItem`, so filter slots handle it as a real filter
  (consumption in survival, refund on replacement, drop on break).
- A `RightClickBlock` listener (low priority) handles clicks on fluid containers *before* the block itself.
  Without it, a Create tank would treat the filter as a bucket and pour it in endlessly.
  Create's own filter-slot handling runs first and cancels the event, so installing the filter into a pipe is unaffected.
- The fluid list screen sends a small payload to the server; the server re-validates the fluid id against the registry.
- Fluid colour for the icon: fluids with a real tint use it (water is tinted per biome in vanilla, so a default blue is used).
  Fluids whose colour is baked into the texture (lava, honey, most modded fluids) use the average colour of their still texture.
- Fluid contents of Create pipes are read through reflection, so pipe picking degrades gracefully
  (it is simply disabled, with a log warning) if Create changes its internals.

## Known limitations

- Only the fluid type is stored. Fluids that differ only by data components (for example Create's potion
  fluids) are not distinguished.
- An empty filter blocks all fluid in a filter slot.
- The icon's drop colour for modded fluids is an average of the texture and may not match perfectly.

## Project layout

```
libs/                                   put the Create jar here (compile only)
src/main/java/com/fluidfilter/
  FluidFilterMod.java                   entry point, capability + network + event registration
  ModRegistry.java                      item and data component registration
  FluidFilterItem.java                  the item (extends Create's FilterItem), click handling
  FluidFilterHandler.java               read-only fluid handler capability seen by Create
  FluidFilterStack.java                 how Create evaluates the filter
  SelectFluidPayload.java               client -> server "select this fluid" packet
  CreatePipeCompat.java                 reads fluid from Create pipes via reflection
  client/                               fluid list screen, item colour handler, rendering helpers
src/main/resources/                     textures, model, language files, recipe
src/main/templates/META-INF/            neoforge.mods.toml (filled in by Gradle)
```

## License

MIT, see [LICENSE](LICENSE). Create is a separate project with its own license; this mod does not include any of its code or assets.
