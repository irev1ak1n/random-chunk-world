# Changelog

## 0.1.0 (release candidate, not published)

One jar per Minecraft version: 1.20.1, 1.21.1, 1.21.11 and 26.3. Fabric API is required; nothing is needed on the client.

### Chunks
- Every chunk is made of one block, chosen from the version's pool (312, 331, 341 and 357 blocks) with equal weights.
  Water, lava, void and TNT chunks are rare and kept apart from each other by adjacency rules.
- Natural water and lava stay liquid in every kind of chunk; waterlogged plants and slabs keep their water too.
- Vegetation can be replaced, kept or removed (`terrain.vegetation`).
- New worlds get a safe spawn; the End's towers and central chunks stay vanilla.

### Structures and villages
- Functional blocks of structures stay (doors, beds, workstations, rails, ladders, torches, fences, spawners, chests).
  Ladders, torches and doors beside a chunk of leaves keep a solid block to hold them; fences and rails above a box
  stay; soul sand under nether wart stays.
- A village chunk that drew powder snow, lava or void becomes an ordinary solid chunk, because villagers froze or
  burned there (`adjacency.rerollNaturalHazards`).

### Commands (operators)
- `status`, `inspect`, `locate`, `plan`, `stats`, `catalog`, `reload`, `enable`, `disable`.
- New: `assign <material> [chunkX chunkZ]` fixes the material of a chunk that is not generated yet, `reroll [chunkX chunkZ]`
  gives it another ordinary material, `unassign [chunkX chunkZ]` drops the choice. Choices are saved per world seed and
  dimension in `config/randomchunkworld-chunks.json`.

### Configuration
- New: `whitelist` and `blacklist` accept `category:<name>` next to block ids and `#tags`.
- New: `moddedBlocks` (default `false`) lets solid blocks from other mods into the pool.
- Every option is listed in [CONFIGURATION.md](CONFIGURATION.md).

### Known gaps
See [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md). No human has played it yet; [PLAY_TEST.md](PLAY_TEST.md) is the checklist.
