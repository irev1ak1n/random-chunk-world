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
- Villages can lose job sites or beds when the chunks around them are blocks villagers cannot cross (powder snow, for
  example). One seed on 1.21.11 claimed 1 job site against vanilla's 5; the blocks themselves were intact.
- In structures, a stronghold's doors and ladders and an ancient city's sculk blocks differed slightly from vanilla in the
  sampled seed (see [TESTING.md](TESTING.md)); the cause is not confirmed.
- Performance was measured on a busy machine, one to three runs each. Chunk generation was about 10% slower than vanilla
  and no better or worse than the previous implementation in live play within the noise.
- No human has played this version. Everything above comes from scripted servers and bot clients.
