# Redstone Control 2 Legacy (Unofficial 1.12.2 port) — PREVIEW

**Redstone Control 2** by CD4017BE on **Minecraft 1.12.2** (Forge or Cleanroom). Build compact, modular automation
out of **microblock circuit parts** on a 4×4×4 grid inside a single block: logic gates, arithmetic, memory, displays,
switches, item / fluid / energy logistics and machines — all with **zero idle cost** (gates only update when their
inputs change).

> **PREVIEW / beta.** Please **[report bugs here](../../issues/new?template=bug_report.md)** — not to CD4017BE.

![An 8-bit CPU built from Redstone Control 2 parts](docs/images/00_cpu_overview.png)

## Features
- **Microblock system:** cut any full block into bits in the **Microblock Workbench**, place parts on a 4×4×4 grid,
  copy / rotate / merge whole structures as items. Mining a structure in survival drops it as one item.
- **Logic:** NOT, AND, OR, NAND, NOR, XOR, OR-buffer, Schmitt trigger, SR latch, delay line, clock, constant,
  bit shuffle / filter.
- **Arithmetic:** add / subtract, multiply, divide, negate, compare, clamp, multiplexer, bit shift, increment,
  counter, BCD converter.
- **Memory:** memory cells, reader / writer, RAM GUI with file import / export (BMP / PNG / Intel HEX / raw).
- **Control panel parts:** switches, buttons, LEDs, binary switch / lamp arrays, 7-segment displays, dyeable labels.
- **Cables & splitters** for data, power, items, fluids and block interaction; **wireless** transmitter / receiver pairs.
- **Energy** (Forge Energy): power port, battery cell, solar cell, transformer, energy counter.
- **Items & fluids:** ports, movers, filters, counters, buffers, dropper / collector, pump.
- **Machines:** Automatic Crafter, controlled Block Breaker, Item User (fake player), Interaction Pipe Driver,
  Interaction Frames + Random Block Access Controller (work on blocks far away).
- **Gate Probe** (shows ports + live values), **Redstone Research Lab** with 29 circuit tests that unlock recipes,
  advancements, and the **RS Control Manual** (Patchouli).
- Mod id `rs_ctr2`: installs **next to** the original Redstone Control (1.12.2, `rs_ctr`) and its CD4017BE_lib.

## Screenshots
| | |
|---|---|
| ![Clock, counter and 7-segment display](docs/images/close_counter_7seg.png) | ![Adder: 3 + 4](docs/images/close_adder.png) |
| ![Research Lab circuit test passed](docs/images/04_research_lab_constant_passed.png) | ![Remote block breaker with interaction frames](docs/images/05_block_breaker_frame_region.png) |
| ![Calculator: 25 x 25 = 625](docs/images/02_calculator_25x25_625.png) | ![Real-time digital clock](docs/images/03_digital_clock_17_32_33.png) |
| ![RS Control Manual](docs/images/09_manual.png) | |

## Requirements
- Minecraft **1.12.2** with **Forge 14.23.5.2860+** or **[Cleanroom](https://github.com/CleanroomMC/Cleanroom)**
- Recommended: [Patchouli](https://www.curseforge.com/minecraft/mc-mods/patchouli) (1.0-23+) for the in-game manual
- Optional: [JEI](https://www.curseforge.com/minecraft/mc-mods/jei)
- **Not** needed: CD4017BE_lib (the parts of it RC2 uses are built in, relocated so they can't clash)

## Known issues
- Not tested in game yet: fluid parts, item translocator / port pipes beyond cables, Automatic Crafter, Item User,
  Pipe Driver, Printer, 27 of the 29 circuit tests, JEI recipe pages, solar charging and power cables.
- Survival crafting of every recipe was not walked through. Recipe substitutions for 1.12: stonecutter → shears,
  netherite → diamond, smooth stone slab → stone slab. Data-pack recipe overrides → use CraftTweaker.
- The library's creative "Lab Supply" blocks and dev tools are not ported.

## Please report bugs!
Found something broken? **[Open an issue](../../issues/new?template=bug_report.md)** with your log
(`logs/latest.log`) and mod list. Every report helps.

## Credits & license
- **[Redstone Control 2](https://github.com/CD4017BE/RedstoneControl2)** by **CD4017BE** (Gerrit Freytag) — MIT
  (code, textures, models, sounds, lang, manual). See `LICENSE-MIT`.
- Parts of **[CD4017BE_lib](https://github.com/CD4017BE/CD4017BE_lib)** by CD4017BE — LGPL-3.0, relocated into
  `cd4017be/rs_ctr2/lib` etc. See `LICENSE-LGPL-3.0` + `LICENSE-GPL-3.0`; the full modified source is this repo.
- Which file is under which license: `NOTICE.md`. Not affiliated with or endorsed by CD4017BE.
- Made with AI (Claude Opus 5.5), directed by Josie. Built with Claude Code and Blockbench.
