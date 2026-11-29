# Modrinth / CurseForge listing

**Name:** Headpats

**Summary (short description):** Pet your Pokémon! Hearts, a happy hop, a line for its nature and a little friendship. Server-side, Pixelmon or Cobblemon.

**Tags:**
- Categories: Social, Utility, Game Mechanics.
- Environment: server-side only (client: unsupported, server: required).
- Loaders: NeoForge, Fabric.
- Game version: 1.21.1.

**Dependencies:**
- NeoForge: Pixelmon 9.4.2+ *or* Cobblemon 1.8+ (both optional, one is needed), plus Kotlin for Forge with Cobblemon.
- Fabric: Fabric API and Cobblemon 1.8+ (required).

**Licence:** MPL-2.0. **Source:** https://github.com/WhosThatDeveloper/Headpats. **Modrinth:** https://modrinth.com/mod/headpats-mod (slug `headpats-mod`, because `headpats` is taken by an unrelated mod).

---

## Description

Right-click your own sent-out Pokémon with an empty hand to give it a headpat.

![Petting a Pikachu in Pixelmon and Cobblemon](https://raw.githubusercontent.com/WhosThatDeveloper/Headpats/main/docs/hero.gif)

**Every pat:**
- pops heart particles, and plays a chime and the Pokémon's cry;
- makes it hop and turn to look at you;
- shows a line that fits its nature, 3–4 per nature;
- gives a little friendship (configurable cooldown and daily cap, or cosmetic only);
- adds to its pat counter, with celebrations at milestones such as 100 and 1,000.

**Social:** `/headpats allow` lets other players pet your Pokémon (off by default), and you're told when they do. `/headpats top` shows the most-petted Pokémon and the most generous petters. `/headpats stats` shows your team's counts.

**Plays nicely with the Pokémon mods.** By default it only uses the empty-hand click the mod leaves free. On Cobblemon, sneak + right-click still opens the interaction wheel. On Pixelmon, shoulder mounting and riding still work.

**Never pettable:** wild Pokémon, Pokémon in battle, eggs, other players' Pokémon (unless allowed), and anything on the blacklist.

**For server owners:** server-side only; players install nothing. A live-reloading config covers the gesture, reactions, friendship, social, milestones and the blacklist. Permission nodes work with LuckPerms. Every message can be overridden in `config/headpats/messages.json`.

One jar works on NeoForge (Pixelmon or Cobblemon) and Fabric (Cobblemon), Minecraft 1.21.1.

*Headpats is an unofficial fan-made addon. It is not made by, affiliated with, or endorsed by the Pixelmon team, the Cobblemon team, Nintendo, Game Freak or The Pokémon Company.*
