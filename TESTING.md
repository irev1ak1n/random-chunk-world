# Testing

Everything below was run by scripts against the packaged jars (`dist/`, the same bytes the tests load) on dedicated offline servers (localhost) and with scripted clients. Bots are not a human player: no human play session has been done yet, see `PLAY_TEST.md`. Raw logs of the liquid and parity runs are in `docs/liquids-*.txt` and `docs/parity-*.txt`.

Test code was wrong in several places during this round, and those results were discarded and rerun: `tick sprint` returns at once, so earlier steps read the world mid-sprint (fixed: `Server.sprint` waits for the end of the sprint); a water-spread check expected water to flow towards a fixed side (vanilla flows towards the nearest drop); the End tower check counted an obsidian-material chunk as extra tower blocks.

## Unit tests

`:core:test`: 36 tests, 0 failures, 0 skipped. They cover determinism in any order and in parallel, negative and large coordinates, uniform selection (chi-square over one million draws), special chunks never more likely than any other block, adjacency never raising the share of a special chunk, configured weights changing only the listed blocks, more than a million adjacency pairs checked in both orders, the chunk pass keeping natural water and lava in void, water and lava chunks, config parsing and removed keys, and the real catalogs.

## Frequencies (`FrequencyReportTest`, no chunks generated)

10 seeds of 400x400 chunk positions (1.6 million selections) per version, over the real block catalogs dumped from running servers (341 eligible blocks on 1.21.11, 357 on 26.3). The test asks the same `ChunkPlan` production compiles.

| | 1.21.11 | 26.3 |
|---|---|---|
| expected per block | 0.2933% | 0.2801% |
| chi-square (df) / z | 356.5 (340) / 0.63 | 370.5 (356) / 0.54 |
| largest single deviation | 2.95 sigma | 2.76 sigma |
| chunks moved by adjacency | 0.231% | 0.216% |
| TNT / water / lava / void, final | 0.265 / 0.286 / 0.291 / 0.281% | 0.254 / 0.272 / 0.269 / 0.271% |
| diamond block / ancient debris / stone / oak planks | 0.288 / 0.300 / 0.298 / 0.293% | 0.280 / 0.280 / 0.275 / 0.282% |

Zero adjacency violations. The previous implementation gave each of water, lava, void and TNT about 2.0 to 2.3% of all chunks, eight times an ordinary block. Every block and the full before and after comparison are in [docs/FREQUENCIES.md](docs/FREQUENCIES.md); the eligible and excluded lists with reasons are in [docs/MATERIALS.md](docs/MATERIALS.md).

## Production uses the tested selection (`tools/parity.py`)

Default configuration, 48x48 chunks generated, then `/randomchunks plan` asked the running server for its plan of the same area. 1.21.11 and 26.3, seed 8675309: 2,304 chunks each, 2 differ per version, and every difference is a planned TNT chunk that held natural lava and became an ordinary chunk (the lava veto). Nothing is forced in production; forcing exists only behind `debug.forcedChunks`.

## Natural liquids (`tools/liquids.py`, seed 8675309, 16x16 chunks per dimension)

Vanilla and randomized worlds with the same seed. Game ticks are frozen while chunks generate, so both worlds are read before any fluid moved ("algorithm alone"); then ticks run for 1200 and both are read again ("physics"). A vanilla source block still counts as kept if the mod world has any liquid there (flowing or source, seagrass and kelp hold water).

Algorithm alone:

| | 1.21.11 Overworld | 1.21.11 Nether | 26.3 Overworld | 26.3 Nether |
|---|---|---|---|---|
| ordinary chunks: natural water source cells with no liquid left | 13 of 379,415 | n/a | 6 of 386,752 | n/a |
| ordinary chunks: natural lava source cells with no liquid left | 0 of 5,155 | 1 of 426,455 | 0 of 5,228 | 5 of 430,898 |
| floors under water or lava that became the chunk material | 34,746 of 34,746 and 1,399 of 1,399 | 38,731 of 38,731 | 35,352 of 35,352 and 1,429 of 1,429 | 39,035 of 39,035 |
| void, water and lava chunks (forced, spaced two chunks apart): natural liquid erased | 0 | 0 | 0 | 0 |

The special-chunk row covers 11,608 natural water cells inside lava chunks and 3,823 inside void chunks (1.21.11 Overworld), 9,763 natural lava cells inside void chunks and 3,775 inside water chunks (Nether), and the matching numbers on 26.3. The remaining few ordinary-chunk cells (13, 6, 1, 5) are not explained; they are 0.003% or less of the liquid cells, and I did not trace them.

After 1200 ticks, with default fluids, liquid is lost where vanilla physics would also destroy it: lava chunks next to natural water (844 of 11,608 water cells on 1.21.11, 885 of 11,672 on 26.3, the water cells turn lava into obsidian or become stone), water chunks next to Nether lava (751 of 3,775 on 1.21.11, 842 of 3,866 on 26.3), and ordinary chunks (86 lava cells lost on the 1.21.11 Overworld, 343 on the 1.21.11 Nether; I did not trace these, but they are absent before the ticks run). On 26.3 void chunks lost 12 of 15 (Overworld) and 29 of 9,795 (Nether) natural lava cells after the ticks, and water chunks 8 of 8; I did not trace those, so I cannot say whether they are fluid reactions. The water-spreads and lava-meets-water-makes-obsidian checks passed on both versions.

The overall script verdict printed "False" on both versions because it requires exactly zero liquid cells lost in ordinary chunks; the 13, 6, 1 and 5 above fail that strict rule.

A control with the mod switched off against vanilla differed by 0 to 4 source cells (26.3, 398,776 water cells), so the comparison itself is sound. Before the ticks were frozen, the comparison reported hundreds to thousands of lost cells because vanilla's own queued fluid ticks (water turning into new source blocks, mostly) fire in vanilla and not in a world whose ticks the mod's `contained` mode discards; those numbers measured vanilla's ticks, not the algorithm, and are not used.

## Terrain (`tools/terrain.py`)

Seeds 8675309 and 11, both versions: the surface is identical to vanilla in all 196 chunks per run, and no column height changes (50,176 of 50,176 columns in `replace` mode). Details: [docs/TERRAIN.md](docs/TERRAIN.md).

## Dedicated server checks (`tools/verify.py overworld forced end spawn progression dragon leak restart`)

| Check | 1.21.11 | 26.3 |
|---|---|---|
| One material per chunk, forced water, lava, void, TNT, sand, diamond block; Overworld and Nether | pass | pass |
| End towers: whole obsidian cylinders, crystal bedrock, cages (10 of 10) | pass | pass |
| Spawn safety, three seeds | pass | pass |
| Commands run (help, status, locate, inspect, stats, catalog, reload, enable, disable; `plan` is exercised by the parity test) | pass | pass |
| Stronghold portal frames with floors (12 of 12), fortress spawners, as assigned, forced void, forced water | pass | pass |
| Ender dragon fight with a connected player | pass | pass |
| Restart: 0 chunks reprocessed | pass | pass |
| Chunks that differ after a restart (vanilla fluid physics, not regenerated) | 0 of 144 | 6 of 144 |
| Nether water blocks before and after a restart | 31,238 / 31,238 | 31,161 / 31,238 |
| Server log errors | 0 | 2 Windows Perflib messages from Minecraft's own system information, not from the mod |

Fluid leak (water chunk ringed by stone, a stone-centre control; beyond-the-control water blocks after 6,000 ticks): contained 1 (1.21.11) and 0 (26.3), controlled 167 and 50, natural 965 and 835.

## Structures, villages, locate, TNT

- **Structures** (`tools/structures.py`, seed 8675309, functional mode, both versions, the nearest village, stronghold, ancient city, trial chambers, mineshaft, fortress, bastion and End city, 5x5 chunks each, vanilla against the mod): beds, bells, workstations, farmland, crops, stairs, slabs, spawners, portal frames, chests and light blocks have identical counts, with these exceptions: stronghold doors 84 against 82 and ladders 17 against 10 (1.21.11 only), ancient city sculk 120 against 116 (1.21.11) and 125 against 114 (26.3), Nether fortress fences 401 against 398 (both). I did not trace the stronghold differences; a void or water chunk in a stronghold would remove a door or ladder that has lost its support, which is the rule for those chunk kinds, but I have not confirmed that this is the cause. Only ordinary full blocks are meant to change.
- **Villages** (`tools/village.py`, 6 villagers summoned, bread, one night): 26.3 matches vanilla (12 villagers, 5 with beds, 6 with workstations, 5 slept, 2 farmers in both). 1.21.11 does not: vanilla 12 villagers and 5 job sites claimed, with the mod 6 villagers and 1 job site (the composters and cauldrons are present in both worlds; the cauldrons stand in a powder-snow chunk, which I think blocks the path, but I have not verified that). Village behaviour depends on the layout of the chunks around it.
- **Locate** (`tools/locate.py`): 32 queries per run, both versions, 0 named the wrong material (4 confirmed against generated chunks, 28 predicted).
- **TNT chains** (`tools/tnt.py`): a chunk of about 30,000 TNT blocks lit on dry ground; primed TNT stays capped at 2,000; quiet after about 140 seconds, 1 to 2 overload warnings, the server stays up (both versions).
- **Generation-induced explosions** (`tools/hazards.py`, 3,000 ticks after generating 400 chunks, with a TNT chunk forced every fourth chunk): TNT counts unchanged in every run (1.21.11 Overworld 431,489 and 554,653; 26.3 Overworld 405,227 and 594,098; Nether 318,410 and 318,278), no fire. TNT chunks with TNT touching natural lava: 6 to 8 per run in the Overworld, all 16 in the Nether. Lava does not ignite TNT by touching.
- **End towers** (`tools/towers.py`, seeds 4242 and 777, both versions): 40,655 tower blocks, 0 differ from vanilla, 0 extra. The check skips chunks whose own material is obsidian (it found 0 to 2 per run).

## Connected clients (`tools/play.py`)

Mineflayer on 1.21.11 and MCProtocolLib on 26.3. Both versions: the client view matches the saved chunk, a second player sees breaking and placing, Nether water is seen by the client, a TNT chunk ignites, sand falls when support is removed, a client reconnects after a restart, no server errors.

## Performance

One run each on one developer machine that also runs other servers; the numbers move by 2 to 4 times between identical runs, so read them as orders of magnitude only. Previous implementation = the jars from commit `b641a91`, built in a worktree.

Wall-clock chunk generation with `forceload` (`tools/perf.py`, Overworld 20x20 chunks, Nether 14x14), ms per chunk, and the mod's own pass per chunk:

| | 1.21.11 Overworld | 1.21.11 Nether | 26.3 Overworld | 26.3 Nether |
|---|---|---|---|---|
| Mod disabled | 145 | 153 | 85 | 81 |
| Current | 165 (pass 7.7 ms) | 151 (3.6 ms) | 93 (4.8 ms) | 90 (4.4 ms) |
| Previous | 153 (7.6 ms) | 166 (4.0 ms) | 148 (11.8 ms) | 114 (8.7 ms) |

Live server load (`tools/live.py`), mean ms per tick sampled once per stop (lower is better):

| | vanilla | previous | current |
|---|---|---|---|
| 1.21.11, one player, 40 stops | 341 | 429 | 505 |
| 1.21.11, three players, 30 stops each | 687 | 545 | 785 |
| 26.3, one player, three runs | 37, 28, 53 | 110, 55, 59 | 112, 66, 47 |
| 26.3, three players, 30 stops each | 35 | 54 | 27 |

On 26.3 the current and previous jars are within the run-to-run spread of each other and sit above vanilla; on 1.21.11 the three differ by less than the spread between repeated 26.3 runs, but 1.21.11 was run once and the machine was busy. I cannot claim the mod costs more or less than the previous version in live play; generation is about 10% slower than vanilla in the runs above, and the mod's own pass is well under 10 ms per chunk.

## Open observations

- Contained mode keeps generated fluids still, but a player breaking a block next to one starts a normal vanilla flow. Contained mode also discards the fluid ticks vanilla queued at generation, so a few water cells that vanilla would have turned into source blocks stay flowing.
- Entity chunks are not implemented.
- The test harness writes `eula=true` for its throwaway servers.
- Covered grass and mycelium chunks turn partly to dirt over time (vanilla random ticks).
