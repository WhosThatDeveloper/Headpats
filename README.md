# Headpats

[![Modrinth](https://img.shields.io/modrinth/dt/headpats-mod?logo=modrinth&label=Modrinth&color=00AF5C)](https://modrinth.com/mod/headpats-mod) [![GitHub release](https://img.shields.io/github/v/release/WhosThatDeveloper/Headpats?logo=github)](https://github.com/WhosThatDeveloper/Headpats/releases/latest)

**Download:** [Modrinth](https://modrinth.com/mod/headpats-mod) · [GitHub releases](https://github.com/WhosThatDeveloper/Headpats/releases/latest)

Pet your Pokémon. Right-click your own sent-out Pokémon with an empty hand. Hearts pop out, it hops and looks at you, it says something that fits its nature, and it gains a little friendship.

![Petting a Pikachu in Pixelmon and in Cobblemon: hearts pop out on every pat](docs/hero.gif)

**Works with: Pixelmon · Cobblemon · NeoForge · Fabric**

Headpats is a mod for **Minecraft 1.21.1**. It runs **only on the server**, so players don't need to install anything. One jar works everywhere:

| Loader | Works with | Also needs |
|---|---|---|
| **NeoForge** 21.1 | **Pixelmon 9.4.2** or later, or **Cobblemon 1.8** or later | Kotlin for Forge, if you use Cobblemon |
| **Fabric** (loader 0.16 or later) | **Cobblemon 1.8** or later | Fabric API |

At start-up it detects which Pokémon mod is installed. On NeoForge with both installed, it uses Pixelmon. The Fabric jar bundles Forge Config API Port and the Fabric Permissions API, so there is nothing else to install.

> **Unofficial addon.** Headpats is a fan-made addon. It is not made by, affiliated with, or endorsed by the Pixelmon team, the Cobblemon team, Nintendo, Game Freak or The Pokémon Company.

## Petting

Right-click one of **your own** sent-out Pokémon with an **empty hand**. Each pat:

- pops a few **heart particles** above it, and plays a soft chime and the Pokémon's own cry;
- makes it **hop** and **turn to look at you**;
- shows a **line that fits its nature**, in the action bar. There are 3 or 4 lines for each of the 25 natures. A Hardy Pokémon "leans into your hand like a little tank"; a Timid one "jumps, then shyly leans in";
- gives it **friendship**: +1 by default, at most once every 30 seconds per Pokémon, and at most 10 a day. The line ends with `+1 ❤`, or says when today's pats are used up;
- adds 1 to its **pat counter**. At 10, 100, 500, 1,000, 5,000 and 10,000 pats there is a burst of hearts and a message, and from 1,000 the whole server hears about it.

### Not clashing with the Pokémon mod

The Pokémon mods already use right-clicks on your Pokémon, so by default Headpats takes only the click that the mod leaves free:

| | Plain right-click | Sneak + right-click |
|---|---|---|
| **Cobblemon** | **Pets** (Cobblemon does nothing here) | Opens Cobblemon's interaction wheel, as before |
| **Pixelmon** | **Pets** most Pokémon; still **rides** Pokémon you can ride | Still puts the Pokémon on your shoulder; **pets** Pokémon you can ride |

Servers can choose a fixed gesture instead (see `gesture` below).

![Sneak + right-click on Cobblemon still opens its interaction wheel; /headpats stats in chat](docs/cobblemon-fabric.png)

### What can't be petted

- Wild Pokémon, and Pokémon that belong to NPCs or trainers.
- Other players' Pokémon, unless their owner has used `/headpats allow`.
- Pokémon in a battle, and any Pokémon while its owner is in a battle.
- Eggs, fainted Pokémon, and Pokémon that are evolving or being sent out or recalled.
- Anything on the server's blacklist.

When a pat is refused, the player gets a short reason in the action bar.

### Letting friends pet your Pokémon

Nobody else can pet your Pokémon until you say so. `/headpats allow` lets other players pet them, and `/headpats deny` stops it again. When someone else pets one of your Pokémon, you get a message: *❤ Friend petted your Eevee!*

## Commands

| Command | What it does | Permission | Default |
|---|---|---|---|
| `/headpats` | Shows how to pet, and the commands. | — | everyone |
| `/headpats allow` / `deny` | Lets other players pet your Pokémon, or stops them. | `headpats.command.allow` | everyone |
| `/headpats stats` | Your party's pat counts and friendship, how many pats you have given, and a clickable allow/deny toggle. | `headpats.command.stats` | everyone |
| `/headpats stats <player>` | The same for another player. | `headpats.command.stats.others` | operators |
| `/headpats top` | The ten most-petted Pokémon on the server, and the five most generous petters. | `headpats.command.top` | everyone |
| `/headpats reload` | Reloads the custom messages (`messages.json`). The config reloads by itself. | `headpats.command.admin` | operators |
| `/headpats admin setpats <player> <slot> <pats>` | Sets the pat count of party slot 1–6. | `headpats.command.admin` | operators |
| `/headpats admin reset <player>` | Clears a player's Headpats data. | `headpats.command.admin` | operators |

Petting itself checks `headpats.pet`, which everyone has by default. Remove it to stop a group from petting.

The nodes work with LuckPerms and other permission mods: through NeoForge's permission API on NeoForge, and the Fabric Permissions API on Fabric. Without a permission mod, the "operators" entries need permission level 2.

## Config

The server config is `config/headpats-server.toml`. The server creates it on first start, and edits to it take effect while the server is running.

**`[gesture]`**

| Option | Default | What it does |
|---|---|---|
| `gesture` | `AUTO` | `AUTO`: the click the Pokémon mod leaves free, as in the table above. `SNEAK_EMPTY_HAND`: always sneak + right-click (empty hands no longer open Cobblemon's wheel or Pixelmon's shoulder mount). `EMPTY_HAND`: any right-click. `STAND_EMPTY_HAND`: always a plain right-click (empty hands no longer ride on Pixelmon). |
| `require_empty_offhand` | `false` | Whether the off hand must be empty too. |
| `pat_cooldown_ticks` | `15` | Ticks between two pats of the same Pokémon by the same player. Clicks in between do nothing, so the hearts aren't spammed. |

**`[reaction]`**

| Option | Default | What it does |
|---|---|---|
| `message_style` | `ACTION_BAR` | Where the nature line goes: `ACTION_BAR`, `CHAT` or `NONE`. |
| `hearts` | `7` | Heart particles per pat; 0 for none. |
| `hop` | `true` | The happy hop. It only happens on the ground, never while the Pokémon is ridden. |
| `look_at_player` | `true` | Whether the Pokémon turns to look at the player who petted it. |
| `cry` | `true` | Whether it plays its own cry (at most once every 3 seconds). |
| `sound` | `minecraft:block.amethyst_block.chime` | An extra sound on every pat, by id; empty for none. |
| `sound_volume` | `0.7` | Its volume. |

**`[friendship]`**

| Option | Default | What it does |
|---|---|---|
| `cosmetic_only` | `false` | If true, pats never change friendship: hearts, lines and counters only. |
| `friendship_per_pat` | `1` | Friendship per pat. |
| `friendship_cooldown_seconds` | `30` | How long before the same Pokémon can gain friendship from a pat again. |
| `daily_friendship_cap` | `10` | The most friendship one Pokémon can gain from pats per day (server's local date); 0 for no cap. |
| `friendship_from_others` | `true` | Whether pats from other players (when allowed) give friendship too. |
| `show_friendship_gain` | `true` | Whether the line ends with `+1 ❤`. |

**`[social]`**

| Option | Default | What it does |
|---|---|---|
| `allow_others_default` | `false` | Whether other players may pet a player's Pokémon before that player has used `allow` or `deny`. |
| `notify_owner` | `true` | Whether the owner is told when someone else pets their Pokémon. |
| `notify_owner_cooldown_seconds` | `10` | The shortest gap between two such messages about the same petter. |

**`[extras]`**

| Option | Default | What it does |
|---|---|---|
| `milestones` | `[10, 100, 500, 1000, 5000, 10000]` | Pat counts that get a celebration. |
| `broadcast_milestones_from` | `1000` | Milestones at or above this are announced to everyone; 0 for never. |
| `leaderboard` | `true` | Whether `/headpats top` is available. |

**`[limits]`**

| Option | Default | What it does |
|---|---|---|
| `blacklist` | `[]` | Pokémon that can't be petted. Each entry is a species (`"mewtwo"`), a label after `#` (`"#legendary"`, `"#mythical"`, `"#ultra_beast"`, or any Pixelmon tag or Cobblemon label), or `spec:` and a Pixelmon spec or Cobblemon properties string (`"spec:shiny"`). |

### Changing the messages

Every message is sent as a translatable text with the English fallback, so players never need a resource pack. To change any of them, edit `config/headpats/messages.json`: it maps a message key to new text, and `config/headpats/messages-default.json` lists every key with its English text. Run `/headpats reload` after editing.

The nature lines are `headpats.react.<nature>.1`, `.2`, and so on. To add lines, continue the numbering (`.5`, `.6`, …) with no gaps. A nature with no lines of its own uses `headpats.react.default.*`.

## For server owners

- **Server-side only.** Nothing to install on players' computers. Hearts, sounds and messages are all vanilla packets.
- **Everything is checked on the server.** Ownership, battles, the blacklist, permissions and cooldowns are checked on every click. Headpats takes over a click only when it pets, or when the same player has just petted that Pokémon; every other click goes to the Pokémon mod as usual.
- **Data** is kept in the world's `data/headpats.dat`: pat counts per Pokémon (by its UUID), pats given per player, and each player's allow/deny choice. Nothing is written to the Pokémon itself apart from friendship.
- **Friendship-free servers.** Set `cosmetic_only = true` and pats become pure fluff, which suits servers where friendship gates evolutions or battle power.
- **A quiet server.** Set `message_style = "NONE"`, `broadcast_milestones_from = 0` and `notify_owner = false`, and only the hearts are left.

## Building

You need JDK 21.

```sh
./gradlew build
```

The jar for both loaders is written to `build/libs/headpats-<version>.jar`.

Pixelmon and Cobblemon are compile-only dependencies, downloaded from the Modrinth Maven. Neither is included in this repository or in the jar.

To try it in a dev client:

```sh
./gradlew :neoforge:runClientPixelmon      # NeoForge with Pixelmon, game folder run/pixelmon
./gradlew :neoforge:runClientCobblemon     # NeoForge with Cobblemon and Kotlin for Forge, game folder run/cobblemon
./gradlew :neoforge:runServerPixelmon      # a NeoForge server with Pixelmon, folder run/pixelmon-server
./gradlew :fabric:runProductionClient      # Fabric with Fabric API and Cobblemon, game folder run/fabric
```

Start the game with `-Dheadpats.debug=true` to log why each right-click did or didn't pet, and to get `/headpats debug pet_as <name>`, which has a fake player of that name pet the nearest Pokémon (handy for testing `allow` and `deny` alone).

### How it fits together

- `common/`: everything that doesn't depend on the loader.
  - `platform/`: `PetMon` and `Platform` are the small interfaces the rest is written against, and `Perms` holds the permission nodes.
  - `cobblemon/`: the Cobblemon backend, shared by both loaders.
  - `core/PetHandler`: the gesture, the checks and the reaction. `PatData` is the saved data, and `Lang` holds the server-side messages.
  - `config/` and `command/`: the server config and `/headpats`.
- `neoforge/`: the NeoForge entry point, and the Pixelmon backend (Pixelmon is NeoForge-only).
- `fabric/`: the Fabric entry point. The config uses NeoForge's config classes, which Forge Config API Port provides on Fabric.

`./gradlew build` merges the two loaders' jars into one. The Fabric half's classes move to the package `io.github.whosthatdeveloper.headpatsfabric`, so the two halves never clash.

## More from WhosThatDeveloper

- [**TinkerTokens**](https://github.com/WhosThatDeveloper/TinkerTokens): single-use tokens that change one thing about a Pokémon, such as shiny, nature, IVs, ball or form. Pixelmon or Cobblemon, NeoForge or Fabric.
- [**PixelPebbles**](https://github.com/WhosThatDeveloper/PixelPebbles): converts Cobblemon's Bedrock-format models and animations into models that Pixelmon can load, as a resource pack and a datapack.

## Licence

[Mozilla Public License 2.0](LICENSE).
