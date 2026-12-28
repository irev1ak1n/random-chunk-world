# Known limitations

- Supported versions are 1.20.1, 1.21.1, 1.21.11 and 26.3. None of them has been played by a human yet; the tests
  use scripted bots and real servers.
- Each jar is pinned to one exact Minecraft version, and a world made on one version should not be moved to another:
  the pool is a little different on each (312, 331, 341 and 357 materials), so the layout would change.
- On 1.20.1 the mod rebuilds the vanilla chunk status table so that the neighbours of a chunk have finished their
  features before it is processed. This adds one ring of generated chunks around loaded areas on that version and is
  the one place where it works differently from the others. Marks are saved as a plain string in the chunk data
  there, since Fabric API 0.92 has no data attachments.
- 1.20.1 has no `/tick` command, so its tests wait in real time and cannot freeze ticks. The "algorithm alone" liquid
  comparison and the per-tick timing are therefore not available for 1.20.1; its liquid numbers include early physics.
- Every block in the pool has the same weight. The frequencies were sampled offline over 1.6 million selections per
  version ([docs/FREQUENCIES.md](docs/FREQUENCIES.md)), not tuned by play testing.
- The layout depends on the pool, adjacency rules, weights and seed. Changing any of them gives a new layout for
  chunks generated afterwards, so old and new areas can disagree and hazardous chunks may touch at the border.
  Use a new world after changing them. Existing chunks are never changed.
- Adding a block to the pool (a Minecraft update, or a mod) or removing one changes the pool size, which changes
  the layout for chunks not yet generated.
- Adjacency protection works on the planned materials. A TNT chunk that contains natural lava becomes an ordinary chunk,
  but natural lava in a neighbouring chunk can still touch the edge of a TNT chunk: a few blocks touching lava across a
  border were seen and none ignited in testing.
- `/randomchunks locate` gives the planned material of chunks that are not generated yet, which is the material they
  will get, and the saved material of chunks that are loaded. Changing the configuration after chunks were generated
  makes the saved material differ from the plan; locate shows the saved one for loaded chunks and says so.
- Natural water and lava stay in every kind of chunk, including void, water and lava chunks. Fluids that meet
  afterwards follow vanilla physics (lava meeting water turns to obsidian or stone). Structures in a void, water or
  lava chunk use a safe solid material for their full blocks.
- `fluids.mode: contained` drops vanilla's queued fluid ticks and post-processing marks for the chunk, so
  generated fluids stay put until a player or a neighbouring block change disturbs them. No barriers are
  built. `controlled` lets up to `updateBudgetPerChunk` blocks per chunk flow, so a little spills over edges.
- Vanilla physics changes blocks after generation: fluids flowing, water meeting lava, covered grass and mycelium
  turning to dirt, copper weathering. A chunk's saved contents therefore drift from what was generated.
  Restarting does not regenerate anything; chunks keep their mark.
- Functional structure protection keeps every block of a structure piece that is not a full cube (doors, beds, stairs,
  slabs, fences, rails, workstations, crops, sculk sensors, torches...), the chest-like blocks, spawners and vaults.
  It does not check that villagers can path through, claim beds or work; the structure counts in
  [TESTING.md](TESTING.md) only show the blocks are present. Full blocks of a structure (floors, walls) take the chunk's
  material, which can block a doorway the original geometry left open only if the original used a full block there.
- Enchanting tables, shulker boxes and other block-entity blocks are not in the pool: the pass writes blocks without
  block entities. Anvils and other non-full blocks are not in the pool either. No mob chunks.
- Entity chunks (shulker, slime, creeper, zombie chunks) are not implemented.
- Structure generation cannot be disabled by the mod.
- Orientation of blocks is not randomized (logs always stand upright).
- Loot containers keep their blocks by default; other block entities (furnaces, banners) are replaced and lose their contents.
- Progression protection covers portal frames, portals, spawners, vaults, gateways, the stronghold portal
  room and the blaze spawner room. It does not guarantee a seed can be completed.
- Spawn safety only runs for brand new worlds and only moves the overworld spawn.
- Hundreds of thousands of lit TNT blocks are capped (default 2000 per dimension); the extra charges fizzle.
- Natural water and lava are kept in every chunk kind, so they react with each other as in vanilla: a lava chunk next to
  natural water makes obsidian and stone, a water chunk over the Nether lava ocean does too, and a void chunk lets liquid
  flow into the gap. Measured on one seed per version, the generation step itself erased none of it in void, water or lava
  chunks, and 0.003% or less of the liquid in ordinary chunks changed for reasons I did not trace
  ([TESTING.md](TESTING.md)).
- Villagers froze to death in powder snow chunks beside villages; village chunks that draw powder snow, lava or void are now
  made ordinary (0 deaths in 24 test runs). The mod world claims job sites and sleeps a little later than vanilla in the
  first minute (26.3: 1 against 4); after six minutes and a night both worlds were identical (12 villagers, 5 beds, 6 job sites, 5 trades).
- Changing a chunk that exists (`setblock`, `reroll`, `reset`) cannot tell player builds from natural blocks, so it asks for
  `confirm` first. Block entities are never replaced; a chunk keeps its chests, spawners and signs but their supporting
  blocks change with the material. History for `undo` is kept in memory only (8 changes) and ends when the server stops.
- `assign` is for chunks that are not generated yet and does not re-check neighbours that already exist; `setblock` does.
- `moddedBlocks` is experimental. It was tried with one small test block mod (a plain block, a light-emitting block, a
  randomly ticking block and a slab) on all four versions; other mods are untested. Only full solid cubes without block
  entities that do not tick randomly are used; custom behaviour of a mod's block can still misbehave, and a world that
  uses modded blocks cannot be opened without that mod.
- Ancient-city sculk blocks and some mineshaft supports differ slightly from vanilla (sculk patches and supports depend on
  neighbouring terrain and generation order; the same difference appears with the structure left vanilla). Stronghold
  ladders, doors and torches and fortress fences match vanilla.
- Performance was measured on a busy machine, one to three runs each. Chunk generation was about 10% slower than vanilla
  and no better or worse than the previous implementation in live play within the noise.
- No human has played this version. Everything above comes from scripted servers and bot clients.

## Compatibility round
- 1.20.5, 1.20.6, 26.1, 26.2 and 26.4 are not supported.
- On the range jars only the versions listed as tested in docs/COMPATIBILITY.md have more than a smoke test; structures, loot, spawners, villages, End and TNT were not rerun on any new version.
- A larger-area reload on 1.21.8 and 1.21.10 showed one differing birch leaf block; not investigated.
- Nobody has played the new jars.
- 1.20.5 only passed the smoke test; 1.20.6 had the deeper tests listed in TESTING.md.
- Natural tree leaves can survive a chunk pass in a leaves chunk (not persistent, they decay later): cause not found, see TESTING.md.
- Not run on the new jars: liquids, End, towers, dragon, loot contents, a village on 1.21.8 and 1.21.10.
