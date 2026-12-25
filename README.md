# Atherium

A magic mod for NeoForge 21.1 / Minecraft 1.21.1.

> Magic is an ecosystem. Take too much and the world changes. Learn too much and you change.

## Features

- **Spells** across nine schools: Arcana, Elementalism, Verdancy, Necromancy, Chronomancy, Astral, Illusion,
  Thaumaturgy and Occult.
- **Mana, Aether and Entropy.** Casting draws on your mana, the land holds its own Aether, and careless magic leaves
  its mark on both you and the world.
- **Rituals** worked with chalk circles, pedestals and pillars, from clearing the weather to raising a floating
  island or calling down a meteor.
- **Great workings** such as the Ninefold Blade, the Twin Realm Astrolabe and the Cataclysm Staff, each with its own
  moves, abilities and cutscenes.
- **Creatures and bosses**, including familiars, field bosses, the Hollow King and his court, the great powers
  woken by grand rites, and the Astral Leviathan.
- **Places to find**: the Hollow Wood, ruined observatories, sunken libraries and other structures.
- **A research journal and compendium** that explain things as you go.

## Getting started

A new player is handed a research journal. Arcane Bolt, Blink and Mana Shield are known from the start: make a wand
from two sticks and an amethyst shard in a diagonal, then right click to cast.

Progress goes through five stages. Each opens once every deed of the one before is done, and the journal lists them.

| Stage      | Opens                                               |
|------------|-----------------------------------------------------|
| Awakening  | Wands and your first three spells                   |
| Study      | The Deciphering Desk and lesser rites               |
| Practice   | Staffs, attunement to schools and greater rites     |
| Mastery    | The first great workings and grand rites            |
| Beyond     | Everything else, including the great powers         |

## Controls

All keys can be changed in the game's controls menu.

| Key           | Action                          |
|---------------|---------------------------------|
| `R` (hold)    | Spell wheel                     |
| `V` (hold)    | Overcast                        |
| `J`           | Research journal                |
| `K`           | Compendium                      |
| `G` `H` `Z` `X` `B` | Abilities of the great working in hand |

## Installing

1. Install [NeoForge](https://neoforged.net/) 21.1.268 or newer for Minecraft 1.21.1.
2. Put the Atherium jar in your `mods` folder. A server and its players all need it.

## Configuration

- `config/atherium-server.toml`: mana, spell costs, damage and cooldowns, stage gating, boss events, rituals, Aether
  and terrain damage.
- `config/atherium-client.toml`: screen effects and cutscenes.

Set `progression.gating = false` to open everything without working through the stages.

## Commands

For operators (permission level 2), under `/atherium`:

| Command                                              | Does                                  |
|------------------------------------------------------|---------------------------------------|
| `progress`                                           | Shows where you stand                 |
| `progress set <stage>` / `complete <deed>` / `reset` | Changes your progress                 |
| `mana <amount>`, `entropy <amount>`                  | Sets your mana, adds Entropy          |
| `learn <spell\|all>`, `attune <school>`              | Teaches spells, toggles a school      |
| `cooldowns`                                          | Clears ability cooldowns              |
| `boss <boss> <stage>`                                | Sets how far a boss inquiry has got   |
| `leviathan [phase]`                                  | Summons the Astral Leviathan          |
| `wastes`                                             | Travels to the Astral Wastes          |
| `matrix <form> <element> <modifier>`                 | Gives a spell scroll                  |
| `structures ...`, `region`                           | Builds structures, inspects a region  |

## Building

You need JDK 21.

```sh
./gradlew build              # the jar lands in build/libs
./gradlew runClient          # play it in a development client
./gradlew runGameTestServer  # run the game tests
```

If your default Java is newer, point `JAVA_HOME` at JDK 21 first.

## Code layout

Sources are under `src/main/java/dev/amberkoukuro/mc/atherium/neo1_21_1`.

| Package | Holds |
|---|---|
| `registry`, `network`, `command`, `mixin` | Wiring into the game |
| `mana`, `magic`, `aether`, `residue` | Mana, player knowledge and the state of the world |
| `spell`, `focus`, `item`, `block` | Ordinary spellcasting and the things used for it |
| `ritual`, `progression` | Rites, stages and boss inquiries |
| `entity`, `world` | Creatures, boss fights and structures |
| `spellkit` | The shared framework for great workings |
| `sword`, `realm`, `cataclysm`, `chronos`, `maw`, `hour`, `glass`, `stars`, `deck`, `overlap` | One great working each |
| `divine` | The god-powers of the great workings |
| `client` | Rendering, screens, HUD and cutscenes |
| `gametest` | Automated tests |

A new great working is a `SpellKit` for its rules and a `ClientKit` for its looks, registered in `Atherium` and
`AtheriumClient`.

## Not done yet

- Speak With Dead, Time Echo, Astral Projection, Animate Tool, Link Chests and Borrowed Form cannot be cast.
- The schools' special mechanics are only partly simulated.
- Temporal Debt is not repaid for spells that borrow time.
- Picking spell upgrades at mastery milestones.
- Moving Aether between regions.
- Rune logic gates, leaks from bad layouts, connection lines and blueprint scrolls.
- Disposing of a full Entropy Sink.
- The decipherment puzzle at the desk, and unfinished entries and diagrams in the journal.
- The Enchanted Satchel has no storage of its own; it opens your ender chest.
- The Light Orb is invisible and never fades.
- Some reactions (Cinder rot among them), boons and flaws (Static pulse, Grave sight) and their marks on the player.

## Licence

Copyright (C) 2026 Esetric Arc (Amber Koukuro)

Atherium is free software: you can redistribute it and/or modify it under the terms of the GNU Lesser General
Public License, version 3 only. It is distributed without any warranty. See `COPYING.LESSER`, which adds to the
GNU General Public License in `COPYING`.

The build files that came from the NeoForge mod template keep their MIT licence: `TEMPLATE_LICENSE.txt`.

---


## AI Usage

This section covers what was generated by AI in this project.
- **README.md / Mod Description:** the README above was written by Claude with a general list of everything in the mod.
- **Concepts / Item Ideas:** AI was used to help design some item concepts & mechanics.
- **Cutscenes / Cinematics, UI:** AI was used to generate some of the code relating to
  Cutscenes (Skills, boss introductions) and UI (Journal & Guide)