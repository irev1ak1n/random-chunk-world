# Manual gameplay checklist

Nothing here has been done by a human yet; tick it off while playing.

Setup: install the jar for your version with Fabric API, create a **new** world (creative is fine for the
first lap), leave the default configuration.

- [ ] The world loads; chunk borders show sharp changes of material.
- [ ] You spawn on solid ground, not on void, lava or water.
- [ ] `/randomchunks inspect` names the material of the chunk you stand in and it matches what you see.
- [ ] `/randomchunks locate water`, `lava`, `void`, `tnt` find chunks; walk there and confirm.
- [ ] Caves, hills and trees keep their shape in a single material.
- [ ] A water chunk: you can swim, it flows over its edge; a lava chunk burns you and flows.
- [ ] A void chunk: you can fall through it all the way (bedrock gone).
- [ ] A TNT chunk: flint and steel ignites it and the chain reaction runs; the server survives.
- [ ] A sand/gravel chunk: nothing falls until you dig into it, then it falls normally.
- [ ] Break and place blocks inside a randomized chunk; a second player sees the same.
- [ ] Quit and rejoin; the world is unchanged and new chunks still follow the same layout.
- [ ] Nether: find a water chunk (`/randomchunks locate water`); it stays water, you can swim, next to lava it forms obsidian/cobblestone.
- [ ] Find a stronghold (`/locate structure minecraft:stronghold`); frames and the portal room are intact and you can enter the End.
- [ ] End: the central island is solid; towers have an obsidian core under a randomized shell; crystals sit on bedrock; you can fight the dragon, destroy crystals, and use the exit portal.
- [ ] Nether fortress: the blaze spawner is there.
- [ ] Try `preset extreme` on a new world and check it feels chaotic but playable.
- [ ] Single player: repeat the first items in a normal single-player world.
