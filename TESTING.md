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
| Fluid leak and restart checks | pass | pass |

## Connected clients (`tools/play.py`)

Mineflayer on 1.21.11 and MCProtocolLib on 26.3: client view matches the saved chunk, a second player sees breaking and placing, Nether water is seen by the client, a TNT chunk ignites with flint and steel, sand falls, and a reconnect after restart works. No server errors.

## Fluid behaviour (`tools/verify.py leak restart`)

A water chunk ringed by stone chunks, measured in the saved world after generation, 600 and 6000 ticks. "Outside" is water found in the surrounding stone chunks.

| Mode | 1.21.11 outside | 26.3 outside |
|---|---|---|
| contained | 0 | 0 |
| controlled (budget 1024) | 131 | 135 |
| natural | 1511 | 1424 |

Before the fix, contained mode leaked 685 blocks. Cause: vanilla marks about 900 fluid positions per chunk for a flow tick when the chunk goes live, and queues a few fluid ticks of its own. The pass only dropped marks where it changed a block, so water that stayed water kept its mark. Non-natural modes now drop those marks and the queued ticks (a mixin accessor on `ProtoChunkTicks`).

Restart check: reloading the same area after a restart changed 0 of 145 chunks on both versions, no chunk got a new mark, and the mod processed 0 chunks. Loading a larger area afterwards changes old chunks only through vanilla physics: fluids flowing, concrete powder hardening, covered grass and mycelium turning to dirt, nylium turning to netherrack, copper weathering. Nothing is regenerated.

## Performance (`tools/perf.py`)

Wall-clock time to generate chunks with `forceload`, one run each, on one developer machine. Overworld 20x20 chunks, Nether 14x14. Numbers are noisy; use them for ratios. The mod's own pass takes 2 to 10 ms per chunk; the rest is vanilla simulating the fluids.

| ms per chunk (wall), 1.21.11 | Overworld | Nether |
|---|---|---|
| Mod disabled | 119 | 117 |
| Classic (auto = natural) | 217 | 245 |
| Extreme, natural fluids | 2924 | 1512 |
| Extreme, auto (= controlled) | 1124 | 726 |
| Extreme, contained fluids | 667 | 103 |

26.3 numbers measured before the auto mode existed: vanilla 94 / 84, classic 195 / 190, extreme natural 2846 / 1502, contained 438 / 69 (Overworld / Nether). Extreme with the default `auto` is still several times slower than vanilla; lower `fluids.updateBudgetPerChunk` or use `contained` if that matters.

## Open observations

- Contained mode keeps generated fluids still, but a player breaking a block next to one starts a normal vanilla flow.
- Entity chunks are not implemented.
- The test harness writes `eula=true` for its throwaway servers.
- Covered grass and mycelium chunks turn partly to dirt over time (vanilla random ticks).
