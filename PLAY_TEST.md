# Manual gameplay checklist

Nothing here has been done by a human yet; tick it off while playing.

Setup: install the jar for your version (1.20.1, 1.21.1, 1.21.11 or 26.3; each jar works with exactly one Minecraft
version) with the matching Fabric API, create a **new** world (creative is fine for the first lap), leave the
default configuration. Do the lap on each version you intend to play; none of them has been played by a human yet.
Trial chambers do not exist on 1.20.1, so skip that item there.

- [ ] The world loads; chunk borders show sharp changes of material.
- [ ] You spawn on solid ground, not on void, lava or water.
- [ ] `/randomchunks inspect` names the material of the chunk you stand in and it matches what you see.
- [ ] `/randomchunks locate water`, `lava`, `void`, `tnt` find chunks; walk there and confirm.
- [ ] Caves, hills and trees keep their shape in a single material.
- [ ] A water chunk: you can swim, it flows over its edge; a lava chunk burns you and flows.
- [ ] A void chunk: you can fall through it all the way (bedrock gone).
- [ ] A TNT chunk: flint and steel ignites it and the chain reaction runs; the server survives.
- [ ] No sand, gravel or concrete powder chunks appear in a default world.
- [ ] Special chunks (TNT, lava, water, void, infested) are uncommon, and no TNT chunk touches lava, infested or TNT, including diagonally. `/randomchunks inspect` explains a chunk's decision.
- [ ] A river or ocean running through a stone or diamond chunk is still water.
- [ ] Break and place blocks inside a randomized chunk; a second player sees the same.
- [ ] Quit and rejoin; the world is unchanged and new chunks still follow the same layout.
- [ ] Nether: find a water chunk (`/randomchunks locate water`); it stays water, you can swim, next to lava it forms obsidian/cobblestone.
- [ ] Find a stronghold (`/locate structure minecraft:stronghold`); frames and the portal room are intact and you can enter the End.
- [ ] End: the central island is solid; every tower is solid vanilla obsidian, inside and out; crystals sit on bedrock; you can fight the dragon, destroy crystals, and use the exit portal.
- [ ] Nether fortress: the blaze spawner is there.
- [ ] Fly or walk a few hundred chunks and count: void, TNT, water and lava chunks should each be about one in 340, not one in 50.
- [ ] No ice, frosted ice, sand, gravel, concrete powder or anvil chunk appears.
- [ ] An ocean, river or lava pool crossing any chunk stays liquid; its floor and the terrain around it take the chunk's material. Same for the Nether lava ocean.
- [ ] A void chunk over an ocean or lava pool keeps the liquid in place (it may then flow, as in vanilla).
- [ ] Single player: repeat the first items in a normal single-player world.

## End (not tested by a human yet)

- [ ] Enter the End through a stronghold portal; the central island is solid ground.
- [ ] All ten obsidian towers are complete, inside and out, with bedrock, cages and crystals.
- [ ] The dragon spawns; destroy crystals, fight it, and it dies normally.
- [ ] The exit portal appears and takes you back to the Overworld.
- [ ] Respawn the dragon with four crystals on the portal and it comes back.
- [ ] Throw an ender pearl through a gateway and arrive on an outer island.
- [ ] Outer islands are randomized and walkable; an End city has its ship, chests and Elytra item frame.

## Customization (new)

- [ ] `/randomchunks assign diamond_block <chunkX> <chunkZ>` for a far, not yet generated chunk, then fly there: it is diamond. Restart the world: still diamond.
- [ ] Hold a block, stand in an explored chunk, `/randomchunks setblock`: a warning appears, `/randomchunks confirm` changes the chunk within a second or two without lag, and chests, spawners and signs in it keep their contents.
- [ ] `/randomchunks undo` brings the old blocks back; `/randomchunks reset` brings back the originally assigned material; `/randomchunks reroll` picks a different ordinary material.
- [ ] Try `setblock lava` while standing in the chunk: it is refused. Try `setblock tnt` for a chunk next to a TNT chunk: refused.
- [ ] `/randomchunks blacklist`: click blocks, categories (`presets`), `search`, pages, then `[APPLY]`; `list` shows them and new chunks never use them. `[CANCEL]` saves nothing.
- [ ] `/randomchunks blacklist presets`, toggle `performance`, apply: no leaves, glass or animated blocks in new chunks.
- [ ] `/randomchunks whitelist add category:ores` (and `whitelist disable` / `enable`): new chunks follow it.
- [ ] `/randomchunks weight set oak_planks 5`, `weight get oak_planks`, `weight reset all` and `confirm`.
- [ ] `/randomchunks blacklist clear` waits for `confirm`; `cancel` drops it.
- [ ] Light a nether portal inside or beside an obsidian chunk.

## Villages

- [ ] Walk into a village: villagers stay alive for several days, sleep in beds at night, work at their stations, and you can trade.
- [ ] No chunk next to the village is powder snow, lava or void (`/randomchunks inspect` in the chunks around it).

## Structures

- [ ] Village: beds, doors, bell, workstations, farmland and crops are there; villagers sleep and work; walls are one material.
- [ ] Ancient city, trial chamber, mineshaft, fortress (blaze spawner, nether wart), bastion: functional blocks and chests are present.
