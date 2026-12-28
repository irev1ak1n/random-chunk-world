# Changelog

## Compatibility round (not published)

- Seven new jars cover 1.20, 1.20.2 to 1.20.4, 1.21, 1.21.2 to 1.21.4, 1.20.5 to 1.20.6, 1.21.5 to 1.21.8 and 1.21.9 to 1.21.10 (version ranges in `fabric.mod.json`). The four jars
  of the first release are unchanged byte for byte.
- A jar for 1.20.5 and 1.20.6, with a new chunk-pipeline layer (`compat/pipeline-status`, adapted from Random Block World's).
- `tools/compat_smoke.py`, a shared lock and progress markers for sharing the machine with another project.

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
- New: `setblock [block] [chunkX chunkZ]` (the block in your hand when none is named), `reroll`, `reset` and `undo` work on
  chunks that are already generated: the change is computed in memory and written in bounded batches, with a warning and
  `confirm`, a journal that rolls an interrupted edit back, and no block entity ever touched. `assign`/`unassign` choose
  chunks that are not generated yet. Choices are saved in the world folder.
- New: `blacklist`, `whitelist`, `weight` and `moddedblocks` commands with chat menus (search, pages, category and group
  presets, pool size and chances), plus `confirm` and `cancel`.
- New: `group:` presets (`ores`, `stone`, `wood`, `leaves`, `glass`, `wool_concrete`, `animated`, `performance`), and
  `whitelistEnabled` to switch whitelist-only generation without losing the list.
- Modded blocks: blocks that tick randomly are left out of the pool.

### Configuration
- New: `whitelist` and `blacklist` accept `category:<name>` next to block ids and `#tags`.
- New: `moddedBlocks` (default `false`) lets solid blocks from other mods into the pool.
- Every option is listed in [CONFIGURATION.md](CONFIGURATION.md).

### Known gaps
See [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md). No human has played it yet; [PLAY_TEST.md](PLAY_TEST.md) is the checklist.
