# Configuration

The file is `config/randomchunkworld.json`, created on first start. Every key is optional;
a missing key uses the default shown here. The file is never overwritten while you edit it.
If it contains an error, the mod keeps the last valid copy (`randomchunkworld.last-good.json`)
and says so in the log; `/randomchunks reload` reports every problem at once.

Changes only affect chunks that are generated afterwards. Existing chunks are never
re-processed, and a chunk generated before the change keeps the material it was given.
Changing the weights, the region size, the adjacency rules or the seed changes the layout of every
chunk that has not been generated yet, so use a new world when you want a consistent result.

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Global switch. |
| `preset` | `"classic"` | `classic`, `balanced`, `extreme` or `custom` (custom starts from the classic ranges). |
| `seed` | `""` | Extra text mixed into the world seed. Change it to get a different chunk layout in the same world. |
| `dimensions` | the three vanilla ones | Per dimension: `enabled`, optional own `preset`, optional `categoryWeights`. |
| `otherDimensions` | `false` | Randomize dimensions that are not listed (modded ones). |
| `categoryWeights` | `{}` | Overrides a preset's weight range per category, see below. `0` removes a category. |
| `materialWeights` | `{}` | Weight of one block inside its category (default 1). `0` removes it. |
| `categoryOverrides` | `{}` | Moves a block to another category: `{ "minecraft:stone": "valuable" }`. |
| `whitelist`, `blacklist` | `[]` | Block ids or `#tags`. The whitelist limits ordinary materials; water, lava, void and TNT are controlled by their category weights only. The blacklist can remove any block. |
| `distribution.regionSizeChunks` | `32` | Side of a distribution region, in chunks. Every region draws its own weight for every category. |
| `adjacency.enabled` | `true` | Keep incompatible hazardous chunks apart. |
| `adjacency.diagonal` | `true` | Count diagonal neighbours. When `false`, distance is measured along the axes only. |
| `adjacency.rules` | `{}` | Overrides of the default separation rules, see below. |
| `adjacency.rerollNaturalHazards` | `true` | Natural lava inside a TNT chunk becomes TNT too, so no lava touches the charges (lava ignites TNT). The chunk stays a TNT chunk. Set `false` to keep the lava; it can then set the TNT on fire. |
| `naturalFluids.preserveWater` | `true` | Oceans, rivers, lakes and aquifers stay water in every chunk. |
| `naturalFluids.preserveLava` | `true` | Lava lakes and the Nether lava ocean stay lava in every chunk. |
| `terrain.vegetation` | `"replace"` | `replace`: plants and leaves become chunk blocks. `keep`: they stay as vanilla generated them. `remove`: they are removed. |
| `structures.mode` | `"functional"` | `functional`, `vanilla` or `full`, see below. |
| `structures.keepFunctionalBlocks` | `true` | `false` turns `functional` into `full`. |
| `structures.overrides` | `{}` | Mode per structure: `{ "village_plains": "vanilla" }`. |
| `voidChunks.removeBedrock` | `true` | Void chunks also remove bedrock, so they open into the void. |
| `fluids.mode` | `"auto"` | `auto`: `controlled` for the extreme preset, `natural` for the others. `natural`: every exposed generated fluid block may start flowing. `controlled`: at most `updateBudgetPerChunk` of them. `contained`: none, fluids wait until something disturbs them. |
| `fluids.updateBudgetPerChunk` | `1024` | Used by `controlled`. |
| `fluids.waterInNether` | `true` | Allow water chunks in the Nether. |
| `tnt.maxPrimedPerDimension` | `2000` | Lit TNT above this number in one dimension fizzles. `0` turns the limit off. |
| `spawnSafety.enabled` | `true` | Move a new world's spawn to a safe place. |
| `spawnSafety.searchRadiusChunks` | `48` | How far to look. |
| `protection.progression` | `true` | Keep the stronghold portal room and the blaze spawner room intact when their chunk could not hold them up. Portal frames, portals, spawners, vaults and gateways are always kept. |
| `protection.endTowers` | `true` | The obsidian towers, crystal bedrock and cages stay exactly as vanilla. |
| `protection.endCentralChunks` | `true` | The four chunks around the End's centre are never void, fluid or TNT, so the dragon fight has ground. |
| `protection.keepLootContainers` | `true` | Chests, barrels, shulker boxes, suspicious blocks and pots keep their blocks. |
| `commands.locateMaxRadiusChunks` | `128` | Largest radius `/randomchunks locate` accepts. |
| `debug.logging` | `false` | Log every chunk that is processed. |
| `debug.forcedChunks` | `[]` | Test aid: `"minecraft:the_nether 0 0 minecraft:water"` forces a chunk's material. |

The old `replaceNaturalFluids: true` still works and switches both natural fluid settings off; it is deprecated.

## Categories and weight ranges

A weight is a range. For every region of `regionSizeChunks`² chunks and every category the mod draws one
number from that category's range, deterministically from the seed. A chunk then picks a category with
probability proportional to its region's numbers, and a block inside the category. So one region can be rich
in wood and decoration and the next in plain stone, and the numbers are relative: they are normalized
inside each region. A category with many blocks gets no advantage from that, because the category is chosen first.

In `categoryWeights` a number fixes the weight (`"tnt": 7` is the range 7 to 7), and an object gives a range
(`"water": { "min": 2, "max": 9 }`). `min` must not exceed `max`; both `0` removes the category.

| Category | What is in it |
|---|---|
| `common` | natural solid blocks: stone, dirt, deepslate, netherrack, terracotta, ice |
| `building` | cobblestone, bricks, polished, smooth and chiseled blocks, concrete |
| `decorative` | wood, planks, wool, glass, coral blocks, glazed terracotta and the rest |
| `valuable` | ores and metal blocks |
| `functional` | crafting table, bookshelf, hay, slime, glowstone, pumpkin and similar |
| `gravity` | sand, gravel, concrete powder: **off by default**, switch on with a range |
| `hazardous` | magma block, cobweb, powder snow |
| `infested` | infested stone and its variants |
| `water`, `lava`, `void`, `tnt` | special chunks |

| Preset | common | building | decorative | valuable | functional | gravity | hazardous | infested | water | lava | void | tnt |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| classic | 10-100 | 10-100 | 10-100 | 10-60 | 10-40 | 0 | 2-6 | 5-10 | 5-10 | 5-10 | 5-10 | 5-10 |
| balanced | 10-100 | 10-100 | 10-100 | 10-60 | 10-40 | 0 | 1-3 | 2-5 | 2-5 | 2-5 | 2-5 | 2-5 |
| extreme | 10-60 | 10-60 | 10-60 | 10-40 | 10-30 | 0 | 10-20 | 10-25 | 15-40 | 15-40 | 15-40 | 15-40 |

Measured frequencies for these ranges are in [docs/FREQUENCIES.md](docs/FREQUENCIES.md).

Blocks that are not in the pool at all: anything with a block entity (chests, enchanting tables, shulker
boxes, furnaces, hoppers, beacons, spawners...), anything that is not a full cube except a few listed ones,
pistons, redstone components, plants, workstations that villagers claim, beds, doors, and reinforced deepslate.

## Adjacency rules

A rule is `a-b` and a distance: two chunks of those categories must be at least that many chunks apart
(measured as the larger of the two coordinate differences, or the sum when `diagonal` is off). `2` leaves
one chunk between them; `0` or `1` switches a rule off. These are the defaults:

`tnt-tnt: 2`, `tnt-lava: 2`, `tnt-infested: 2`, `water-lava: 2`, `infested-infested: 2`, `water-void: 2`, `lava-void: 2`.

When a hazardous candidate breaks a rule, one of the two chunks is decided by a hash of the seed and the
coordinates, and the loser gets a plain solid material instead (drawn from the same regional weights, so the
replacements stay varied). The decision looks only at the candidates within the rule's distance, never at
generated chunks, so it does not depend on the order in which chunks are generated.

## Structures

- `functional` (default): inside every structure piece, full blocks such as planks, logs, bricks and cobblestone
  take the chunk's material, while everything that is not a full cube stays: doors, beds, stairs, slabs, fences,
  rails, ladders, torches, workstations, crops, farmland, sculk sensors and shriekers, and the chest-like
  blocks. If the chunk's own material would be hazardous (TNT, water, lava, void...), the structure's full
  blocks use a plain solid material from the same weights instead.
- `vanilla`: structure pieces are left exactly as generated; the terrain around them is randomized.
- `full`: structures are randomized like terrain; only the progression blocks stay.

Disabling a structure type is not supported; use a data pack for that.
