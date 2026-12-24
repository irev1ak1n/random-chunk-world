# Terrain: does the mod keep vanilla's shape?

Measured with `tools/terrain.py` on Minecraft 1.21.11: the same seed generated twice, once without the mod and
once with it (structures fully randomized, so only the terrain pass is involved), 10 by 10 chunks around the
origin, void chunks left out. The surface of a column is its highest non-air block; a chunk counts as flat when
the highest and lowest columns differ by at most the shown number of blocks.

| Seed | Flat when range is | vanilla | replace (default) | keep | remove |
|---|---|---|---|---|---|
| 8675309 | <= 1 | 13% | 13% | 13% | 17% |
| 8675309 | <= 4 | 16% | 15% | 15% | 19% |
| 8675309 | <= 8 | 33% | 35% | 35% | 54% |
| 424242 | <= 1 | 0% | 0% | 0% | 0% |
| 424242 | <= 8 | 1% | 2% | 2% | 2% |

Findings:

- The pass never moves terrain: it replaces blocks one for one and air stays air. The flat share with the
  mod on equals vanilla's within a point or two. The exact column heights differ a little between two
  generations of the same seed because vanilla's tree placement depends on the order chunks are generated.
- Flat chunks are rare in vanilla itself: even on the flatter of two seeds only 13% of chunks span one block
  or less, and on a hilly seed none do. A world seen through this mod looks as flat or as hilly as its seed.
  The tested seed 424242 is mountainous, which matches the few flat chunks seen in play.
- Plants and leaves are what roughen a flat chunk. With the default `terrain.vegetation: "replace"` every
  grass tuft and leaf becomes a full block of the chunk material. `"remove"` drops them and leaves the bare
  ground (flat share by range 8 goes from 33% to 54% on the first seed); `"keep"` leaves them as vanilla
  generated them on top of the new ground, and plants without a valid soil pop off when a neighbouring block changes.
- Nothing was flattened, and the default keeps vanilla's shape. Use the option if you want smoother surfaces.

## 1.21.1 and 1.20.1

The same tool on 1.21.1 and 1.20.1 (seeds 8675309 and 11, `replace` mode) gives the same picture: where the surface has
no trees the terrain is identical to vanilla (1.21.1 seed 11: 202 of 203 chunks, one column changed by one block;
1.20.1 seed 11: 518 of 527 chunks), and where trees are common the surface tops differ because tree growth depends on
the order chunks are generated (1.21.1: 135 of 210 chunks identical, 5.3% of columns changed; 1.20.1: 415 of 541, 3.6%).
A control that generates vanilla twice in a different order, with no mod, differs the same way (identical in 182 of 210
chunks on 1.21.1 and 410 of 543 on 1.20.1). Numbers and the comparison are in [TESTING.md](../TESTING.md).
