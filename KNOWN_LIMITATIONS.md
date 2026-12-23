# Known limitations

- Only 1.21.11 and 26.3 are supported, and neither has been played by a human yet.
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
- Natural water and lava stay in ordinary chunks. Natural lava inside a water chunk becomes water, natural water inside
  a lava chunk becomes lava, and void chunks remove both. Structures in a void, water or lava chunk use a safe solid
  material for their full blocks.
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
