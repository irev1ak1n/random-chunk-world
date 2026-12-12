# Testing

Everything below was run by scripts against the production jars on dedicated offline servers (localhost) and with scripted clients. No human play session has been done yet; see `PLAY_TEST.md` for that checklist.

## Unit tests

`:core:test` covers determinism (shuffled order, negative coordinates), category frequencies, forced and safe chunks, empty pools, one material per chunk, void and bedrock rules, fluid tick budgets, protected zones, End tower cores and config validation. All pass.

## Dedicated server checks (`tools/verify.py`)

| Check | 1.21.11 | 26.3 |
|---|---|---|
| One material per chunk, contained mode, 144 chunks | pass | pass |
| Forced water, lava, void, TNT, sand, diamond chunks (Overworld and Nether) | pass | pass |
| Nether water survives a restart | pass | pass |
| End towers: obsidian cores, crystal bedrock, cages | pass | pass |
| Spawn safety, three seeds on the extreme preset | pass | pass |
| Commands: help, status, locate, inspect, stats, preset, reload, enable, disable | pass | pass |
| Stronghold frames and blaze spawner: as assigned, forced void, forced water | pass | pass |
| Ender dragon fight with a connected player | pass | pass |

## Connected clients (`tools/play.py`)

Mineflayer on 1.21.11 and MCProtocolLib on 26.3: client view matches the saved chunk, a second player sees breaking and placing, Nether water is seen by the client, a TNT chunk ignites with flint and steel, sand falls, and a reconnect after restart works. No server errors.

## Performance (`tools/perf.py`)

Wall-clock time to generate chunks with `forceload`, one run each, on one developer machine. Overworld 20x20 chunks, Nether 14x14. Numbers are noisy; use them for ratios.

| ms per chunk (wall) | 1.21.11 Overworld | 1.21.11 Nether | 26.3 Overworld | 26.3 Nether |
|---|---|---|---|---|
| Mod disabled | 119 | 117 | 94 | 84 |
| Classic | 217 | 245 | 195 | 190 |
| Extreme | 2924 | 1512 | 2846 | 1502 |
| Extreme, contained fluids | 446 | 93 | 438 | 69 |

The mod's own pass takes 2 to 10 ms per chunk. The large Extreme cost comes from vanilla simulating the water and lava that so many chunks produce. If generation is slow, use `fluids.mode` `controlled` or `contained`.

## Open observations

- After a restart, some previously generated chunks next to water or lava changed block counts (powder to concrete, nylium to netherrack). This looks like vanilla fluid reactions, but it has not been proven.
- Contained mode still leaks fluid at chunk borders through vanilla neighbour updates.
- Entity chunks are not implemented.
- The test harness writes `eula=true` for its throwaway servers.
