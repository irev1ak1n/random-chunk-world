# Configuration

The file is `config/randomchunkworld.json`, created on first start. Every key is optional;
a missing key uses the default shown here. The file is never overwritten while you edit it.
If it contains an error, the mod keeps the last valid copy (`randomchunkworld.last-good.json`)
and says so in the log; `/randomchunks reload` reports every problem at once.

Changes only affect chunks that are generated afterwards. Existing chunks are never
re-processed, and a chunk generated before the change keeps the material it was given.
Changing the weights, the pool, the adjacency rules or the seed changes the layout of every
chunk that has not been generated yet, so use a new world when you want a consistent result.

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Global switch. |
| `seed` | `""` | Extra text mixed into the world seed. Change it to get a different chunk layout in the same world. |
| `dimensions` | the three vanilla ones | Per dimension: `enabled`. |
| `otherDimensions` | `false` | Randomize dimensions that are not listed (modded ones). |
| `materialWeights` | `{}` | Weight of one block. Every block has weight 1 unless listed here; `0` removes it. Nothing is listed by default, so every block is exactly as likely as every other. |
| `categoryOverrides` | `{}` | Moves a block to another category: `{ "minecraft:stone": "valuable" }`. |
| `whitelist`, `blacklist` | `[]` | Block ids (`minecraft:stone`), `#tags` (`#minecraft:logs`) categories (`category:valuable`) or groups (`group:performance`; `ores`, `stone`, `wood`, `leaves`, `glass`, `wool_concrete`, `animated`, `performance`). The whitelist limits ordinary materials; water, lava, void and TNT stay in the pool unless the blacklist names them, so `"blacklist": ["category:tnt"]` turns TNT chunks off. Categories are `common`, `building`, `decorative`, `valuable`, `functional`, `hazardous`, `infested`, `water`, `lava`, `void`, `tnt`. A moved block (`categoryOverrides`) counts in its new category. |
| `whitelistEnabled` | `true` | Whether a non-empty whitelist restricts the pool; `false` keeps the list but ignores it (`/randomchunks whitelist disable`). |
| `moddedBlocks` | `false` | Let solid blocks from other mods fill chunks, judged by the same rules as vanilla blocks (full solid cube, no block entity, breakable) and filed as `decorative` unless `categoryOverrides` says otherwise. Off, the pool is the vanilla blocks only, whatever mods are installed. Blocks that tick randomly are left out. **Experimental:** tested with one small test block mod only (see KNOWN_LIMITATIONS.md). |
| `adjacency.enabled` | `true` | Keep incompatible hazardous chunks apart. |
| `adjacency.diagonal` | `true` | Count diagonal neighbours. When `false`, distance is measured along the axes only. |
| `adjacency.rules` | `{}` | Overrides of the default separation rules, see below. |
| `adjacency.rerollNaturalHazards` | `true` | A TNT chunk that contains natural lava becomes an ordinary solid chunk instead, because lava ignites TNT and natural lava stays where it is. Set `false` to keep the TNT; the lava can then set it on fire. The same switch also keeps villagers alive: a chunk that belongs to a village's area and drew powder snow, lava or void becomes an ordinary solid chunk, because villagers freeze, burn or fall there. Set `false` to let those chunks stay as drawn. |
| `naturalFluids.preserveWater` | `true` | Oceans, rivers, lakes and aquifers stay water in every chunk, void, water and lava chunks included. |
| `naturalFluids.preserveLava` | `true` | Lava pools and the Nether lava ocean stay lava in every chunk, void, water and lava chunks included. |
| `terrain.vegetation` | `"replace"` | `replace`: plants and leaves become chunk blocks. `keep`: they stay as vanilla generated them. `remove`: they are removed. |
| `structures.mode` | `"functional"` | `functional`, `vanilla` or `full`, see below. |
| `structures.keepFunctionalBlocks` | `true` | `false` turns `functional` into `full`. |
| `structures.overrides` | `{}` | Mode per structure: `{ "village_plains": "vanilla" }`. |
| `voidChunks.removeBedrock` | `true` | Void chunks also remove bedrock, so they open into the void. |
| `fluids.mode` | `"auto"` | `auto` is `natural`. `natural`: every exposed generated fluid block may start flowing. `controlled`: at most `updateBudgetPerChunk` fluid blocks per chunk start flowing. `contained`: generated fluids stay still until something disturbs them. |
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

## Which blocks, and how likely

Every block in the pool has the same weight, 1, so each one is chosen for a chunk with the same probability:
with 341 blocks in the pool each has 1/341 (0.29%). That holds per block, not per category: diamond blocks,
stone, TNT, water, lava and void are all one block each and equally likely. Nothing is reserved for special
chunks, and there are no presets or regional weights. The adjacency rules and the lava check below can only
make a dangerous chunk rarer, never more common. The pool is drawn from the world seed, so the layout is
deterministic. Measured frequencies are in [docs/FREQUENCIES.md](docs/FREQUENCIES.md), and the full list of
blocks in and out of the pool, with a reason for each exclusion, is in [docs/MATERIALS.md](docs/MATERIALS.md).

The pool: full-cube, breakable blocks without a block entity that keep their shape on their own, plus the four
special chunks (`water`, `lava`, `void` = air, `tnt`). Not in the pool:

- falling blocks: sand, red sand, gravel, all concrete powder, suspicious sand and gravel, anvils, dragon egg
  (they can still be forced into a chunk with `debug.forcedChunks` for tests);
- blocks that melt, decay or change by themselves: ice and frosted ice (packed ice and blue ice are in),
  unwaxed copper that has not fully oxidised, live coral blocks, chorus, sponge (it would soak up natural water),
  grass block, mycelium and the nylium blocks (they turn to dirt or netherrack when covered);
- anything with a block entity (chests, furnaces, shulker boxes, spawners, beacons...), anything that is not a
  full cube, pistons and redstone components, plants, workstations that villagers claim, beds, doors, and
  unbreakable blocks.

`categoryOverrides` still moves a block to another category. Categories now only decide how a chunk behaves
(plain solid, fluid, void, TNT, infested, hazardous); they carry no weight. Gravity blocks are never drawn.

## Adjacency rules

A rule is `a-b` and a distance: two chunks of those categories must be at least that many chunks apart
(measured as the larger of the two coordinate differences, or the sum when `diagonal` is off). `2` leaves
one chunk between them; `0` or `1` switches a rule off. These are the defaults:

`tnt-tnt: 2`, `tnt-lava: 2`, `tnt-infested: 2`, `water-lava: 2`, `infested-infested: 2`, `water-void: 2`, `lava-void: 2`.

When a hazardous candidate breaks a rule, one of the two chunks is decided by a hash of the seed and the
coordinates, and the loser gets a plain solid material instead (drawn uniformly from the plain solid blocks, so the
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
