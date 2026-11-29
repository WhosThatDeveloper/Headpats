# r/Pixelmon

**Title:** I made a small server-side mod that lets you pet your Pokémon (Pixelmon 9.4, NeoForge 1.21.1)

**Body:**

Headpats adds one thing: right-click your own sent-out Pokémon with an empty hand to give it a headpat.

- Hearts pop out, it plays its cry, hops and turns to look at you.
- It says a line that fits its nature. There are 3–4 for each nature: a Brave one "accepts the pat like a hero's medal".
- It gains a little friendship (+1, at most every 30 s and 10 a day by default), or none at all if the server prefers cosmetic only.
- Every Pokémon keeps a pat counter, with milestones at 100 and 1,000 pats, and `/headpats top` shows the most-petted Pokémon on the server.
- `/headpats allow` lets friends pet your team, and you get a message when they do.

It doesn't take over Pixelmon's clicks: sneak + right-click still puts your Pokémon on your shoulder, and right-click still rides rideable Pokémon (for those, sneak + right-click pets them instead). Wild Pokémon, Pokémon in battle and other players' Pokémon (unless they allow it) can't be petted.

It's server-side only, so players install nothing. There's a config for everything (gesture, friendship, cooldowns, messages, blacklist) and permission nodes. The same jar also works with Cobblemon.

GitHub (MPL-2.0, jar on the releases page): https://github.com/WhosThatDeveloper/Headpats

Modrinth: https://modrinth.com/mod/headpats-mod

Unofficial fan-made addon, not affiliated with the Pixelmon team, Nintendo, Game Freak or The Pokémon Company.
