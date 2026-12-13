# Testing

Everything below was run by scripts against the packaged jars (`dist/`, the same bytes the tests load) on dedicated offline servers (localhost) and with scripted clients. Bots are not a human player: no human play session has been done yet, see `PLAY_TEST.md`.

## Unit tests

`:core:test` (37 tests) covers determinism in any order and in parallel, negative and large coordinates, regional weight draws, zero and fixed ranges, gravity exclusion, more than a million adjacency pairs checked in both orders (no TNT next to lava, infested or TNT, including diagonals; no water next to lava or void), diversity of moved chunks, forced and safe chunks, empty pools, one material per chunk, natural water and lava, vegetation modes, functional and vanilla structure zones, End towers kept whole, void and bedrock rules, fluid tick budgets and config validation. All pass.

## Frequencies (`FrequencyReportTest`, no chunks generated)

131,072 chunk positions (8 seeds, 128x128 chunks each) per preset, over the real material catalogs dumped from running servers (`/randomchunks catalog`, 382 materials on 1.21.11, 398 on 26.3). Results and regional extremes: [docs/FREQUENCIES.md](docs/FREQUENCIES.md). Classic: about 88% ordinary materials, TNT, water, lava, void and infested 2.0 to 2.3% each, gravity 0, no remaining adjacency violation, 3.3% of chunks moved by the adjacency rules.

## Terrain

[docs/TERRAIN.md](docs/TERRAIN.md): same seed with and without the mod; surface heights and the share of flat chunks match vanilla.

## Dedicated server checks (`tools/verify.py`)

| Check | 1.21.11 | 26.3 |
|---|---|---|
| One material per chunk (144 chunks, structures full) | pass | pass |
| Forced water, lava, void, TNT (natural-lava veto skipped when forced), sand, diamond block; Overworld and Nether | pass | pass |
| Nether water survives a restart (31,262 blocks before and after) | pass | pass |
| End towers: whole obsidian cylinders, crystal bedrock, cages (10 of 10) | pass | pass |
| Spawn safety, three seeds, never in water or lava | pass | pass |
| Commands: help, status, locate, inspect, stats, catalog, preset, reload, enable, disable | pass | pass |
| Stronghold: 12 frames with floors, blaze spawner: as assigned, forced void, forced water | pass | pass |
| Ender dragon fight with a connected player | pass | pass |
| Fluid leak with a control world, restart check | pass | pass |

## Structures against vanilla (`tools/structures.py`, functional mode, seed 8675309, 1.21.11)

The nearest village, stronghold, ancient city, trial chambers, mineshaft, fortress, bastion and End city were generated with and without the mod; the saved blocks in a 5x5 chunk area were counted. Beds, doors, bells, workstations, farmland, crops, stairs, slabs, fences, rails, ladders, spawners, portal frames, chests and light sources are the same in both, with these exceptions: ancient city sculk 107 of 116, light sources 29 of 30; fortress fences 398 of 401; the bastion area has about 10,000 more light blocks (glowstone or sea lantern in a chunk that was assigned that material). Ordinary full blocks (planks, logs, bricks, cobblestone) become the chunk's material, as intended. This shows blocks are present; it does not show villagers behave. Only 1.21.11 was compared, 26.3 was not.

## Connected clients (`tools/play.py`)

Mineflayer on 1.21.11 and MCProtocolLib on 26.3: client view matches the saved chunk, a second player sees breaking and placing, Nether water is seen by the client, a TNT chunk ignites with flint and steel (about 30,000 TNT blocks, one primed in the observed window), sand falls when support is removed (the forced sand chunk lies under a natural ocean, which now stays water), reconnect after restart works, no server errors. Both versions pass.

## Fluid behaviour (`tools/verify.py leak`)

A water chunk ringed by stone chunks; the same layout with a stone centre is the control, and only water beyond the control counts as a leak. After 6000 ticks:

| Mode | 1.21.11 | 26.3 |
|---|---|---|
| contained | 2 | 0 |
| controlled (budget 1024) | 56 | 13 |
| natural | 887 | 835 |

Restart check: re-reading the same 144 chunks after a restart, 4 differ, none was re-marked, and the mod processed 0 chunks. The four differ through vanilla physics: water washing cobweb away, mycelium and grass turning to dirt, water spreading, budding amethyst growing buds. Nothing is regenerated.

## Performance (`tools/perf.py`)

Wall-clock time to generate chunks with `forceload`, one run each on one developer machine. Overworld 20x20 chunks, Nether 14x14. Noisy: differences under about 20% are not meaningful. Mod pass is the mod's own time per chunk.

| ms per chunk (wall) | 1.21.11 Overworld | 1.21.11 Nether | 26.3 Overworld | 26.3 Nether |
|---|---|---|---|---|
| Mod disabled | 164 | 146 | 136 | 105 |
| Classic | 157 | 158 | 122 | 105 |
| Extreme (auto = controlled) | 131 | 146 | 134 | 124 |
| Extreme, natural fluids | 145 | 231 | not run | not run |
| Extreme, contained | 169 | 186 | not run | not run |

The mod pass takes 4 to 10 ms per chunk. These numbers are far better than the previous implementation, which measured 217 and 1124 ms (1.21.11 Overworld, Classic and Extreme): special chunks are much rarer now and natural fluids are no longer converted, so far fewer fluid updates are queued. The previous figures were taken with older settings and are not a controlled comparison. Chunk generation was measured, not play-time lag from flowing fluids or lit TNT, and expensive block-entity blocks are not in the pool at all.

## Open observations

- Contained mode keeps generated fluids still, but a player breaking a block next to one starts a normal vanilla flow.
- Entity chunks are not implemented.
- The test harness writes `eula=true` for its throwaway servers.
- Covered grass and mycelium chunks turn partly to dirt over time (vanilla random ticks).
