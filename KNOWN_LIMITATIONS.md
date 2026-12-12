# Known limitations

- Only 1.21.11 and 26.3 are supported, and neither has been played by a human yet.
- The category weights in the presets are first guesses, not tuned by play testing.
- `fluids.mode: contained` drops vanilla's queued fluid ticks and post-processing marks for the chunk, so
  generated fluids stay put until a player or a neighbouring block change disturbs them. No barriers are
  built. `controlled` lets up to `updateBudgetPerChunk` blocks per chunk flow, so a little spills over edges.
- Vanilla physics changes blocks after generation: fluids flowing, concrete powder meeting water, water
  meeting lava, covered grass and mycelium turning to dirt, copper weathering. A chunk's saved contents
  therefore drift from what was generated. Restarting does not regenerate anything; chunks keep their mark.
- Existing chunks are never changed, and changing the configuration or seed gives a new layout only for
  chunks generated afterwards, so old and new areas can disagree.
- Entity chunks (shulker, slime, creeper, zombie chunks) are not implemented.
- Orientation of blocks is not randomized (logs always stand upright).
- Loot containers keep their blocks by default; other block entities (furnaces, beds, banners) are replaced and lose their contents.
- Progression protection covers portal frames, portals, spawners, vaults, gateways, the stronghold portal
  room and the blaze spawner room. It does not guarantee a seed can be completed.
- Spawn safety only runs for brand new worlds and only moves the overworld spawn.
- Hundreds of thousands of lit TNT blocks are capped (default 2000 per dimension); the extra charges fizzle.
