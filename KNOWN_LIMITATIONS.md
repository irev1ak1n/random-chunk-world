# Known limitations

- Only 1.21.11 and 26.3 are supported, and neither has been played by a human yet.
- The category weights in the presets are first guesses, not tuned by play testing.
- `fluids.mode: contained` only stops the mod from scheduling flow. Vanilla updates at chunk borders can
  still start a flow, so fluids leak a little across edges. No barriers are built.
- Natural fluid flow, concrete powder meeting water and water meeting lava all change blocks after
  generation. This is vanilla physics, but it means a chunk's saved contents drift from what was generated.
- Existing chunks are never changed, and changing the configuration or seed gives a new layout only for
  chunks generated afterwards, so old and new areas can disagree.
- Entity chunks (shulker, slime, creeper, zombie chunks) are not implemented.
- Orientation of blocks is not randomized (logs always stand upright).
- Loot containers keep their blocks by default; other block entities (furnaces, beds, banners) are replaced and lose their contents.
- Progression protection covers portal frames, portals, spawners, vaults, gateways, the stronghold portal
  room and the blaze spawner room. It does not guarantee a seed can be completed.
- Spawn safety only runs for brand new worlds and only moves the overworld spawn.
- Hundreds of thousands of lit TNT blocks are capped (default 2000 per dimension); the extra charges fizzle.
