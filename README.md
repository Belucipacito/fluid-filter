<h1 align="center">Create: Fluid Filter</h1>

<p align="center"><em>Set up your Smart Fluid Pipes in seconds. No buckets, no carrying fluids around.</em></p>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-5b8731">
  <img alt="NeoForge 21.1.x" src="https://img.shields.io/badge/NeoForge-21.1.x-d9822b">
  <img alt="Requires Create 6.0.x" src="https://img.shields.io/badge/Requires-Create%206.0.x-c98a4b">
</p>

---

## What is this?

In [Create](https://github.com/Creators-of-Create/Create), a **Smart Fluid Pipe** only lets through the fluid you
tell it to. To do that, you normally have to get that fluid into a container first: fill a bucket from the tank,
walk it over to the pipe, and only then set the filter.

**Fluid Filter** removes that whole detour. It's a fluid filter you can simply **point at a fluid** or
**pick from a searchable list**, then drop into the pipe's filter slot. It behaves like Create's own filters,
so it should feel familiar right away.

<!-- Tip for the project page: add two screenshots here.
     1) a few Fluid Filters with different fluids (the drop on the icon changes colour)
     2) the searchable fluid list -->

## Quick start

1. **Craft** a Fluid Filter (see [Crafting](#crafting)).
2. **Pick a fluid.** Right-click a tank that holds it, or right-click in the air and choose from the list.
3. **Right-click the filter slot** of a Smart Fluid Pipe. Done: only that fluid gets through.

## How to use it

| You do this | This happens |
|---|---|
| Right-click a **tank**, a block that holds fluid, or a **Create pipe** | Copies the fluid it contains into your filter |
| Right-click a **fluid source** in the world (water, lava, ...) | Copies that fluid |
| Right-click **in the air** (or at a block with no fluid) | Opens a searchable list of every fluid in the game |
| <kbd>Shift</kbd> + right-click | Clears the filter |
| Right-click the **filter slot** of a Smart Fluid Pipe | Puts the filter into the pipe |

**In the fluid list:** type to search, scroll or drag the scrollbar, click a fluid to select it.
Press <kbd>Enter</kbd> to take the first match. The list includes fluids added by other mods.

### Good to know

- The **drop on the item icon** changes colour to match the selected fluid, and the item's name and tooltip
  also show it, so you can tell your filters apart at a glance.
- In **survival**, the filter is used up when you put it in a filter slot. If you replace a filter, the old one
  goes back to your inventory, and it drops if the pipe is broken. In **creative** it is never used up.
- An **empty filter** (no fluid selected) in a pipe lets nothing through, just like an empty bucket would.
- It filters **fluids only**, not items.
- It shows up in **Create's main creative tab**, next to the other filters.

## Crafting

A single row, the same pattern as Create's other filters:

```
[Copper Nugget] [Wool (any colour)] [Copper Nugget]
```

Create's own filter, attribute filter and package filter use iron, brass and zinc nuggets, so the copper nuggets
here are what set this one apart.

## Installation

1. Install **NeoForge 21.1.x** for **Minecraft 1.21.1**.
2. Install **[Create](https://modrinth.com/mod/create) 6.0.x** (developed and tested against 6.0.10).
3. Put the Fluid Filter jar into your `mods/` folder.

> **Servers:** install it on **both the server and the clients**. Everyone needs the item and the network
> packet that the fluid list uses.

## FAQ

**Does it work with fluids from other mods?**
Yes. The list shows every fluid that is registered in the game, and tanks or pipes from other mods work too,
as long as they expose their fluid in the usual way.

**The drop on my icon is the wrong colour for a modded fluid.**
For fluids whose colour is baked into their texture (lava, honey, many modded fluids), the icon uses the average
colour of that texture. It's usually close, but it can't always match perfectly. Water uses a default blue.

**My pipe lets nothing through.**
Check that the filter actually has a fluid selected. An empty filter blocks everything.

**Can I use it to filter items?**
No, it is a fluid filter. For items, use Create's regular filters.

**Why doesn't it tell fluids apart if they only differ by extra data (like potions)?**
The filter remembers the fluid type only. Variants that differ solely by data components are treated as the same fluid.

**Can I change the recipe?**
Yes. Edit `data/fluidfilter/recipe/fluid_filter.json`, or override it with a datapack.

---

<details>
<summary><strong>For developers</strong> (building from source, how it works, project layout)</summary>

### Building from source

Requirements: **Java 21**.

1. Copy the Create jar you want to build against into the `libs/` folder, for example
   `create-1_21_1-6_0_10.jar`. It is used for compilation only (`compileOnly`) and is **not** bundled into the mod.
2. Run:
   ```
   ./gradlew build        # Windows: gradlew.bat build
   ```
3. The mod jar is written to `build/libs/fluidfilter-1.0.0.jar`.

The first build downloads and prepares Minecraft and NeoForge, so it takes a few minutes.

#### Troubleshooting

- **`Invalid Timestamp ... for 'file ...'` during the build.** Some files or folders have a broken
  modification date (this can happen after extracting an archive). Fix it with:
  ```
  find . -exec touch {} +
  ```
- **`package com.simibubi.create... does not exist`.** The Create jar is missing from `libs/`.
- **Deprecation warnings about `EventBusSubscriber.bus()`.** Harmless; they do not affect the mod.

### How it works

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
- Icon colour: fluids with a real tint use it (water is tinted per biome in vanilla, so a default blue is used).
  Fluids whose colour is baked into the texture use the average colour of their still texture.
- Fluid contents of Create pipes are read through reflection, so pipe picking degrades gracefully
  (it is simply disabled, with a log warning) if Create changes its internals.

### Project layout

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

</details>

## Translations

English, Russian (Русский), Ukrainian (Українська).

## License

MIT, see [LICENSE](LICENSE). Create is a separate project with its own license; this mod does not include any of its code or assets.
