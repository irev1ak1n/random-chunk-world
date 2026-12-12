# Configuration

The file is `config/randomchunkworld.json`, created on first start. Every key is optional;
a missing key uses the default shown here. The file is never overwritten while you edit it.
If it contains an error, the mod keeps the last valid copy (`randomchunkworld.last-good.json`)
and says so in the log; `/randomchunks reload` reports every problem at once.

Changes only affect chunks that are generated afterwards. Existing chunks are never
re-processed, and a chunk generated before the change keeps the material it was given.

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Global switch. |
| `preset` | `"classic"` | `classic`, `balanced`, `extreme` or `custom` (custom starts from the classic weights). |
| `seed` | `""` | Extra text mixed into the world seed. Change it to get a different chunk layout in the same world. |
| `dimensions` | the three vanilla ones | Per dimension: `enabled`, optional own `preset`, optional `categoryWeights`. |
| `otherDimensions` | `false` | Randomize dimensions that are not listed (modded ones). |
| `categoryWeights` | `{}` | Overrides the preset's weight for the listed categories. `0` removes a category. |
| `materialWeights` | `{}` | Weight of one block inside its category (default 1). `0` removes it. |
| `whitelist`, `blacklist` | `[]` | Block ids or `#tags`. The whitelist limits ordinary materials; water, lava, void and TNT are controlled by their category weights only. The blacklist can remove any block. |
| `replaceNaturalFluids` | `true` | Vanilla water and lava (oceans, lava lakes) become the chunk material too. |
| `voidChunks.removeBedrock` | `true` | Void chunks also remove bedrock, so they open into the void. |
| `fluids.mode` | `"auto"` | `auto`: `controlled` for the extreme preset, `natural` for the others. `natural`: every exposed generated fluid block may start flowing. `controlled`: at most `updateBudgetPerChunk` of them. `contained`: none, fluids wait until something disturbs them. Set `natural` to keep full flow with the extreme preset (generation is much slower). |
| `fluids.updateBudgetPerChunk` | `1024` | Used by `controlled`. |
| `fluids.waterInNether` | `true` | Allow water chunks in the Nether. |
| `tnt.maxPrimedPerDimension` | `2000` | Lit TNT above this number in one dimension fizzles. `0` turns the limit off. |
| `spawnSafety.enabled` | `true` | Move a new world's spawn to a safe place. |
| `spawnSafety.searchRadiusChunks` | `48` | How far to look. |
| `protection.progression` | `true` | Keep the stronghold portal room and the blaze spawner room intact when their chunk could not hold them up. Portal frames, portals, spawners, vaults and gateways are always kept. |
| `protection.endTowers` | `true` | Obsidian tower cores, crystal bedrock and cages stay. |
| `protection.endCentralChunks` | `true` | The four chunks around the End's centre are never void, fluid or TNT, so the dragon fight has ground. |
| `protection.keepLootContainers` | `true` | Chests, barrels, shulker boxes, suspicious blocks and pots keep their blocks. |
| `commands.locateMaxRadiusChunks` | `128` | Largest radius `/randomchunks locate` accepts. |
| `debug.logging` | `false` | Log every chunk that is processed. |
| `debug.forcedChunks` | `[]` | Test aid: `"minecraft:the_nether 0 0 minecraft:water"` forces a chunk's material. |

## Categories

`common`, `resources`, `decorative`, `valuable`, `gravity`, `hazardous`, `water`, `lava`,
`void`, `tnt`. A chunk first picks a category by weight, then a block inside it.

| Preset | common | resources | decorative | valuable | gravity | hazardous | water | lava | void | tnt |
|---|---|---|---|---|---|---|---|---|---|---|
| classic | 30 | 14 | 28 | 7 | 4 | 3 | 5 | 3 | 4 | 2 |
| balanced | 32 | 28 | 22 | 6 | 3 | 1 | 3 | 1 | 3 | 1 |
| extreme | 12 | 6 | 14 | 4 | 14 | 8 | 12 | 12 | 10 | 8 |

These numbers are starting points chosen by reasoning, not tuned by play testing.
