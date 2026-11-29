# r/feedthebeast

**Title:** [1.21.1] Headpats: pet your Pokémon (server-side, Pixelmon or Cobblemon, NeoForge + Fabric in one jar)

**Body:**

A small, server-side-only addon for Pokémon modpacks. Right-click your own sent-out Pokémon with an empty hand to pet it. You get heart particles, a hop, a look, and a nature-flavoured line in the action bar. It also gives a little friendship, with a cooldown and a daily cap, or none in cosmetic-only mode. There's a per-Pokémon pat counter with milestones and a `/headpats top` leaderboard, and opt-in petting of other players' Pokémon.

Some technical details for pack makers:

- One merged jar: NeoForge 21.1 (Pixelmon 9.4.2+ or Cobblemon 1.8+) and Fabric (Cobblemon 1.8+). The backend is picked at start-up.
- Everything is vanilla packets (particles, sounds, translatable text with English fallbacks), so clients need nothing.
- It never claims a click the Pokémon mod uses. By default it takes whichever empty-hand right-click is free for that Pokémon, and that's configurable.
- NeoForge config spec on both loaders (Forge Config API Port bundled on Fabric), with live reload.
- Permission nodes via NeoForge's PermissionAPI, or the Fabric Permissions API (bundled).
- Every message can be overridden from `config/headpats/messages.json`, and you can add more nature lines.

Source and jar (MPL-2.0): https://github.com/WhosThatDeveloper/Headpats

Modrinth: https://modrinth.com/mod/headpats-mod

Unofficial fan-made addon, not affiliated with Pixelmon, Cobblemon, Nintendo, Game Freak or The Pokémon Company.
