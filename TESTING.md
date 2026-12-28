# Testing

Everything below was run by scripts against the built jars (`dist/`, the same bytes the tests load) on dedicated offline servers (localhost) and with scripted clients. Versions covered: 1.20.1, 1.21.1, 1.21.11 and 26.3. The 1.21.11 and 26.3 sections are the regression run for the version-support change and use the rebuilt jars. Bots are not a human player: no human play session has been done yet, see `PLAY_TEST.md`. Raw logs of the liquid and parity runs are in `docs/liquids-*.txt` and `docs/parity-*.txt`.

Test code was wrong in several places during this round, and those results were discarded and rerun: `tick sprint` returns at once, so earlier steps read the world mid-sprint (fixed: `Server.sprint` waits for the end of the sprint); a water-spread check expected water to flow towards a fixed side (vanilla flows towards the nearest drop); the End tower check counted an obsidian-material chunk as extra tower blocks.

## Unit tests

`:core:test`: 36 tests, 0 failures, 0 skipped (the frequency test now runs over all four catalogs). They cover determinism in any order and in parallel, negative and large coordinates, uniform selection (chi-square over one million draws), special chunks never more likely than any other block, adjacency never raising the share of a special chunk, configured weights changing only the listed blocks, more than a million adjacency pairs checked in both orders, the chunk pass keeping natural water and lava in void, water and lava chunks, config parsing and removed keys, and the real catalogs.

## Frequencies (`FrequencyReportTest`, no chunks generated)

10 seeds of 400x400 chunk positions (1.6 million selections) per version, over the real block catalogs dumped from running servers (312 eligible blocks on 1.20.1, 331 on 1.21.1, 341 on 1.21.11, 357 on 26.3). The test asks the same `ChunkPlan` production compiles.

| | 1.20.1 | 1.21.1 | 1.21.11 | 26.3 |
|---|---|---|---|---|
| expected per block | 0.3205% | 0.3021% | 0.2933% | 0.2801% |
| chi-square (df) / z | 328.8 (311) / 0.72 | 314.8 (330) / -0.59 | 356.5 (340) / 0.63 | 370.5 (356) / 0.54 |
| largest single deviation | 2.74 sigma | 3.27 sigma | 2.95 sigma | 2.76 sigma |
| chunks moved by adjacency | 0.280% | 0.254% | 0.231% | 0.216% |
| TNT / water / lava / void, final | 0.282 / 0.309 / 0.303 / 0.303% | 0.271 / 0.293 / 0.296 / 0.290% | 0.265 / 0.286 / 0.291 / 0.281% | 0.254 / 0.272 / 0.269 / 0.271% |
| diamond block / ancient debris / stone / oak planks | 0.329 / 0.324 / 0.324 / 0.328% | 0.310 / 0.310 / 0.305 / 0.297% | 0.288 / 0.300 / 0.298 / 0.293% | 0.280 / 0.280 / 0.275 / 0.282% |

The largest deviation on 1.21.1 (3.27 sigma) is the biggest of 331 blocks; with that many blocks one value that far out is expected about once in a few runs, and the chi-square is normal.

Zero adjacency violations. The previous implementation gave each of water, lava, void and TNT about 2.0 to 2.3% of all chunks, eight times an ordinary block. Every block and the full before and after comparison are in [docs/FREQUENCIES.md](docs/FREQUENCIES.md); the eligible and excluded lists with reasons are in [docs/MATERIALS.md](docs/MATERIALS.md).

## Production uses the tested selection (`tools/parity.py`)

Default configuration, 48x48 chunks generated, then `/randomchunks plan` asked the running server for its plan of the same area. Seed 8675309, 2,304 chunks each: 1.21.11 and 26.3 differ in 2 chunks, 1.21.1 in 2 and 1.20.1 in 1, and every difference is a planned TNT chunk that held natural lava and became an ordinary chunk (the lava veto). Logs: `docs/parity-*.txt`. Nothing is forced in production; forcing exists only behind `debug.forcedChunks`.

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

### Liquids on 1.21.1 and 1.20.1, and a larger window on 1.21.11

The table above is the 6-chunk window (256 chunks per world) and reproduces exactly on rerun (1.21.11: 13, 24 and 86 as before). The new versions, same window (`docs/liquids-1.21.1.txt`, `docs/liquids-1.20.1.txt`):

| window 6, Overworld | 1.21.1 | 1.20.1 |
|---|---|---|
| ordinary chunks: natural water source cells with no liquid left (ticks frozen) | 16 | 41 (ticks not frozen, see below) |
| ordinary chunks: natural lava source cells with no liquid left | 0 | 3 (not frozen) |
| void, water and lava chunks: natural liquid erased (frozen) | 3 water cells in lava chunks, 1 water cell in a void chunk, 0 lava | 732 water cells in lava chunks, not frozen |

1.20.1 has no `/tick` command (added in 1.20.3), so its world cannot be frozen while chunks generate; its "algorithm alone" column therefore already includes early fluid physics (lava next to water becoming obsidian or stone), and I did not treat it as a pass or fail check. The after-1,200-ticks numbers are comparable between versions.

A larger window (16, 1,296 chunks per world, `docs/liquids-*-large-window.txt`) shows the same figures on 1.21.1 and 1.21.11, which is the useful comparison:

| window 16, Overworld, ticks frozen | 1.21.1 | 1.21.11 |
|---|---|---|
| ordinary chunks: natural water source cells with no liquid left | 315 of 1,935,001 | 365 of 1,958,923 |
| ordinary chunks: natural lava source cells with no liquid left | 0 of 33,906 | 1 of 34,248 |
| floors under water that became the chunk material | 155,338 of 155,391 | 155,909 of 156,011 |
| floors under lava that became the chunk material | 11,663 of 11,663 | 11,656 of 11,656 |
| natural water erased in lava chunks | 0 of 63,667 | 0 of 63,754 |
| natural lava erased in void chunks | 4 of 1,292 | 4 of 1,292 |
| natural water erased in void chunks | 10 of 60,031 | 5 of 60,135 |
| natural lava erased in water chunks | 136 of 953 | 136 of 953 |

So the 6-chunk window of the earlier round was too small to see two effects, and both are the same on the old and new version: about 0.02% of natural water cells in ordinary chunks end as the chunk material (traced for two cells on 1.21.1: a waterlogged glow lichen and a waterlogged pointed dripstone, which the vegetation rule replaces with a full block, so the water goes with the plant; the other two traced cells could not be reproduced in a second generation of the same seed and I did not explain them), and 136 of 953 natural lava cells inside water chunks become obsidian while the chunk is promoted, before any tick runs, where they touch the chunk's water. Natural lava in water chunks is therefore not always kept as lava, and that is the same on 1.21.11 (this was invisible at window 6, where only one such cell existed). In the Nether, 1.21.1 lost 2 and 1.21.11 lost 2 lava cells in water chunks when frozen.

## Terrain (`tools/terrain.py`)

1.21.11 and 26.3, seeds 8675309 and 11: unchanged from the earlier round (surface identical to vanilla in all 196 chunks of seed 11 and no column height changes, 50,176 of 50,176 columns in `replace` mode; the seed with trees differs in the surface because plants count and tree growth depends on generation order). Details: [docs/TERRAIN.md](docs/TERRAIN.md).

1.21.1 (210 and 203 chunks) and 1.20.1 (541 and 527 chunks, one forced ring larger because of the generation order on that version), `replace` mode:

| | surface identical to vanilla | column heights changed |
|---|---|---|
| 1.21.1 seed 11 | 202 of 203 chunks | 1 of 51,968 columns (+1) |
| 1.21.1 seed 8675309 (many trees) | 135 of 210 | 2,855 of 53,760 (5.3%), up to 5 or 6 blocks |
| 1.20.1 seed 11 | 518 of 527 | 631 of 134,912 (0.5%), mostly +1 |
| 1.20.1 seed 8675309 (many trees) | 415 of 541 | 4,947 of 138,496 (3.6%) |

A control that generates vanilla twice in a different chunk order, with no mod involved, gives surface identical in 182 of 210 chunks (1.21.1) and 410 of 543 (1.20.1), so on 1.20.1 the mod is inside the noise vanilla makes by itself, and on 1.21.1 the seed with trees differs from vanilla somewhat more than reordering does (135 against 182 of 210; on 1.21.11 the same seed was identical in 58 of 196 chunks and 25% of columns changed, so 1.21.1 is closer to vanilla than 1.21.11 is). I did not find the reason, and the seed without trees matches. The heights that changed are tree and leaf tops, as on 1.21.11.

## Dedicated server checks (`tools/verify.py overworld forced end spawn progression dragon leak restart`)

All four versions pass every check. 1.20.1 ran the first part and the leak/restart part as two invocations (the first was cut off by a harness problem, see the end of this section).

| Check | 1.20.1 | 1.21.1 | 1.21.11 | 26.3 |
|---|---|---|---|---|
| One material per chunk (Overworld chunks with a second material) | 0 of 529 | 0 of 165 | 0 of 144 | 0 of 144 |
| Forced water, lava, void, TNT, sand, diamond block; Overworld and Nether | pass | pass | pass | pass |
| End towers: whole obsidian cylinders, crystal bedrock, cages (10 of 10) | pass | pass | pass | pass |
| Spawn safety, three seeds | pass | pass | pass | pass |
| Commands run (help, status, locate, inspect, stats, catalog, reload, enable, disable) | pass | pass | pass | pass |
| Stronghold portal frames with floors (12 of 12), fortress spawners, as assigned, forced void, forced water | pass | pass | pass | pass |
| Ender dragon fight with a connected player (dragon killed, exit portal) | pass | pass | pass | pass |
| Restart: chunks reprocessed | 0 | 0 | 0 | 0 |
| Chunks that differ after a restart (vanilla fluid physics, not regenerated; none re-marked) | 1 of 529 | 3 of 165 | 0 of 144 | 6 of 144 |
| Nether water blocks before and after a restart | 31,238 / 31,238 | 31,238 / 31,238 | 31,238 / 31,238 | 31,238 / 31,238 |
| Server log errors | 0 | 0 | 0 | 2 Windows Perflib messages from Minecraft's own system information, not from the mod |

On 1.20.1 the first run counted 30,564 Nether water blocks before the restart and 31,238 after: the count was taken while natural water was still flowing (generation is faster there), not a change in the saved chunks. The harness now lets the fluids settle for 400 ticks first, and the rerun gave 31,238 and 31,238.

Fluid leak (water chunk ringed by stone, a stone-centre control; beyond-the-control water blocks after 6,000 ticks): contained 0 (1.20.1), 1 (1.21.1), 0 (1.21.11), 13 (26.3); controlled 218, 214, 165, 37; natural 936, 1,025, 927, 835. Contained mode holds on every version; the controlled and natural modes are meant to leak a little or a lot.

## Structures, villages, locate, TNT

All four versions, seed 8675309 unless stated.

- **Structures** (`tools/structures.py`, functional mode, the nearest village, stronghold, ancient city, trial chambers (not in 1.20.1), mineshaft, fortress, bastion and End city, 5x5 chunks each, vanilla against the mod): beds, bells, workstations, farmland, crops, stairs, slabs, spawners, portal frames, chests and light blocks have identical counts, with these exceptions: stronghold ladders 17 against 10 (1.21.1 and 1.21.11, as in the earlier round), stronghold doors 84 against 82 (1.21.11 only) and lights 37 against 33 (1.21.1 only), ancient city sculk 117 against 114 (1.20.1), 126 against 116 (1.21.1), 120 against 116 (1.21.11) and 129 against 110 (26.3), Nether fortress fences 401 against 398 (all four). The regression logs for 1.21.11 and 26.3 equal the logs from before this change apart from the block-count noise of vanilla's tree and ore placement. I did not trace the stronghold or sculk differences; a void or water chunk would remove a ladder or a sculk vein that lost its support, which is the rule for those chunk kinds, but I have not confirmed that this is the cause. Only ordinary full blocks are meant to change.
- **Villages** (`tools/village.py`, 6 villagers summoned, bread, one night; vanilla, then mod): 1.20.1 12 villagers and 5 beds in both worlds, 6 workstations in both, 5 and 4 slept, 2 farmers in both. 1.21.1 12 and 12, 5 and 5 beds, 6 and 5 workstations, 4 and 5 slept, 2 farmers in both. 26.3 12 and 12 villagers, 4 and 5 beds, 6 and 6 workstations, 4 and 5 slept. 54 crops grew and stayed ripe on 1.20.1 and 1.21.1 in both worlds. **1.21.11 still does not match vanilla**, as in the earlier round: vanilla 12 villagers, 5 beds, 6 workstations, 2 farmers; with the mod 2 villagers (6, then 4, then 2 over the run), 1 bed, 1 workstation. This is not caused by the version-support change: the earlier jar gave 6 villagers and 1 job site on the same seed. I have not found the reason (the cauldrons stand in a powder-snow chunk, which I think blocks the path, but I did not verify that). It also means the village check passes on three versions and fails on one.
- **Locate** (`tools/locate.py`): 32 queries per run on every version, 0 named the wrong material (confirmed against generated chunks / predicted: 10/22 on 1.20.1, 4/28 on 1.21.1, 1.21.11 and 26.3).
- **TNT chains** (`tools/tnt.py`): a chunk of about 30,000 TNT blocks lit on dry ground; primed TNT stays capped at 2,000; TNT blocks 30,095 to 3,610 on 1.20.1 (quiet after 161 s), 30,094 to 1,551 on 1.21.1 (151 s), 30,071 to 1,650 on 1.21.11 (139 s), 30,117 to 3,041 on 26.3 (138 s); 1 to 4 overload warnings; the server stays up on every version. The milliseconds-per-tick column is empty on 1.20.1 (no `/tick query`).
- **Generation-induced explosions** (`tools/hazards.py`, 3,000 ticks after generating about 400 chunks, with a TNT chunk forced every fourth chunk): TNT counts unchanged in every run on every version (Overworld seed 11 / seed 22 / Nether: 1.20.1 410,536 / 667,073 / 318,342; 1.21.1 403,785 / 554,663 / 318,324; 1.21.11 431,502 / 554,603 / 318,412; 26.3 405,211 / 594,140 / 318,278), no fire. TNT chunks with TNT touching natural lava: 5 to 8 per Overworld run, all 16 in the Nether. Lava does not ignite TNT by touching.
- **End towers** (`tools/towers.py`, seeds 4242 and 777): 40,655 tower blocks in 434 obsidian columns on all four versions, 0 differ from vanilla, 0 extra. The check skips chunks whose own material is obsidian (it found 0 to 2 per run).

## Connected clients (`tools/play.py`)

Mineflayer on 1.20.1, 1.21.1 and 1.21.11, MCProtocolLib on 26.3. Every version: the client view matches the saved chunk (60 of 60 on 1.21.1 and 1.20.1), a second player sees breaking and placing, Nether water is seen by the client, a TNT chunk (about 30,000 blocks) ignites, sand falls when support is removed, a client reconnects after a restart, no server errors.

## Release validation (final jars, `dist/`)

Seed 8675309 unless stated; every step ran on one machine that was also busy with other projects, one test server at a time.

| | 1.20.1 | 1.21.1 | 1.21.11 | 26.3 |
|---|---|---|---|---|
| Unit tests (shared, 40) | pass | pass | pass | pass |
| `config_test.py`: commands and every option (53 checks) | 53/53 | 53/53 | 53/53 | 53/53 |
| Chunks equal the plan (`parity.py`, 256 chunks) | 0 differ | 0 differ | 0 differ | 1 differ (a planned TNT chunk that held natural lava) |
| Connected bot (`play.py`) | all pass | all pass | all pass | all pass |
| Locate, 32 queries | 0 wrong | 0 wrong | 0 wrong | 0 wrong |
| End towers (40,655 blocks) | 0 differ | 0 differ | 0 differ | 0 differ |
| Villager deaths in 1 minute (3 seeds, mod and vanilla) | 0 | 0 | 0 | 0 |

- **Villagers.** Villagers were freezing to death in powder snow chunks next to villages. A village chunk that draws powder snow, lava or void now becomes an ordinary solid chunk (`adjacency.rerollNaturalHazards`). After the fix there were 0 deaths in 24 runs (4 versions, 3 seeds, vanilla and mod) and villager and bed counts matched vanilla. Villagers with a trade equalled vanilla on 1.21.11 and were within one on 1.20.1 and 1.21.1 (26.3 reads 0 for both sides: the tool cannot read trades there). The mod world claims fewer job sites than vanilla in the first minute (for example 26.3: 1 against 4, 1.21.11: 3 against 3, 1.21.1: 3 against 4). The workstations are identical blocks and no village chunk was made of a material villagers cannot cross, so the gap is timing: in the full run on 26.3 (6 minutes, then a night) vanilla and the mod ended identical, 12 villagers, 5 beds, 6 job sites, 5 with trades, 5 slept, 0 deaths.
- **Structures** (`structures.py`, 2 seeds per version): beds, doors, workstations, lights, ladders, rails, fences, stairs, slabs, spawners and chests match vanilla, with these exceptions: ancient-city sculk differs by a few blocks (113 to 116 on 1.21.11, 116 to 121 on 1.21.1, 131 to 114 on 26.3); the difference stays with `structures.overrides` set to vanilla, so it comes from sculk patch features placed beside the structure, not from the mod's pass. Mineshaft fences, rails and a spawner differed on one seed and changed between identical runs. Stronghold ladders, doors and torches and fortress fences, which differed before, now match.
- **Water and lava** (`liquids.py`, 16x16 chunks): waterlogged plants and slabs keep their water. Overworld source cells that are no liquid with the mod: 1.21.11 water 167 (of about 1.9 million), 26.3 164, 1.21.1 75, 1.20.1 166; most are cells where vanilla water sat in a block the mod replaced with a solid block (clay, calcite, glow lichen, dripstone, dripleaf). Natural lava inside a water chunk turns to obsidian where it meets the chunk's water at promotion: this is vanilla's lava and water interaction, the same in every version.
- **1.20.1 server checks** (`verify.py`, run in parts because the laptop slept during one run): overworld, forced chunks, spawn, progression, dragon (killed, exit portal appears), fluid leak modes, restart (0 re-marked, 0 regenerated) and End towers all pass.
- **TNT** (`tnt.py`): the cap holds at 2,000 primed on every version. **Hazards:** TNT counts did not change in 3,000 ticks of running; 6 TNT chunks per seed touch natural lava across a border, none ignited.
- **Terrain** (`terrain.py`, with a control): unchanged from the earlier result; the mod's surface equals vanilla's except under trees, and a vanilla-against-vanilla control differs the same way.

## Performance

One run each on one developer machine that also ran other servers and tests; the numbers move by 2 to 4 times between identical runs (1.21.1 explore, one player: 493 ms per tick in the first run, 930 and 853 in the rerun), so read them as orders of magnitude only. There is no previous implementation for 1.21.1 and 1.20.1, so those two are compared with the mod switched off. For 1.21.11 and 26.3 the "before" column is the jar from before the version-support change (the files that were in `dist/`, SHA256 `ab016922...` and `cd143f6f...`), run in the same session as the rebuilt jar.

Wall-clock chunk generation with `forceload` (`tools/perf.py`, Overworld 20x20 chunks, Nether 14x14), ms per chunk, and the mod's own pass per chunk:

| | Overworld | Nether |
|---|---|---|
| 1.20.1, mod disabled | 97 | 153 |
| 1.20.1, mod on | 103 (pass 8.8 ms) | 158 (7.1 ms) |
| 1.21.1, mod disabled | 100 | 103 |
| 1.21.1, mod on | 107 (pass 4.5 ms) | 107 (3.0 ms) |
| 1.21.11, mod disabled | 146 | 152 |
| 1.21.11, rebuilt | 147 (7.2 ms) | 155 (3.7 ms) |
| 1.21.11, before the change | 161 (7.1 ms) | 166 (4.2 ms) |
| 26.3, mod disabled | 112 | 86 |
| 26.3, rebuilt | 123 (7.4 ms) | 98 (5.9 ms) |
| 26.3, before the change | 123 (7.3 ms) | 91 (3.8 ms) |

Generation with the mod is 3 to 12% slower than vanilla on every version, and the rebuilt 1.21.11 and 26.3 jars are within run-to-run spread of the earlier ones. The mod's pass on 1.20.1 is the most expensive (8.8 ms) because it also rebuilds the status table, which makes each chunk wait for a larger ring of neighbours; it adds one ring of generated chunks around loaded areas (see KNOWN_LIMITATIONS.md).

Live server load (`tools/live.py`), a bot teleported 40 times 96 blocks apart (explore) or three bots at once (multi), mean milliseconds per tick sampled at each stop (lower is better); on 1.20.1 there is no `/tick query`, so the wall time of the same script is given instead:

| | vanilla | mod, rebuilt | before the change |
|---|---|---|---|
| 1.21.11 explore, one player | 505 | 510 | 532 |
| 26.3 explore, one player | 56 | 91 | 115 |
| 1.21.1 explore, one player (two runs) | 493 / 930 | 853 | n/a |
| 1.21.1 multi, three players | 1,437 | 1,568 | n/a |
| 1.20.1 explore, wall seconds | 173 | 189 | n/a |
| 1.20.1 multi, wall seconds | 280 | 313 | n/a |

The new 1.21.1 and 1.20.1 versions cost about 5 to 12% more than vanilla in these runs, inside the spread of the 1.21.1 repeat. On 1.21.11 and 26.3 the rebuilt jars are not slower than the earlier ones. Nothing here is a statistical benchmark: one machine, one run per cell, other work going on.

## Open observations

- Contained mode keeps generated fluids still, but a player breaking a block next to one starts a normal vanilla flow. Contained mode also discards the fluid ticks vanilla queued at generation, so a few water cells that vanilla would have turned into source blocks stay flowing.
- Entity chunks are not implemented.
- The test harness writes `eula=true` for its throwaway servers.
- Covered grass and mycelium chunks turn partly to dirt over time (vanilla random ticks).
- 1.20.1: no `/tick` command, so liquids cannot be compared with ticks frozen and per-tick timing is not available; the fluid numbers there include early physics.
- 1.20.1: `verify.py` was cut off once by a harness fault (`tick sprint` does not exist there); the first part (overworld, forced, end, spawn, progression, dragon) and the second part (leak, restart) ran as separate invocations with the fixed harness. Logs of both are in the same state they were produced.
- Villagers dying in villages was traced to powder snow chunks (see Release validation) and fixed; a smaller gap in claimed job sites remains.
- Natural lava inside a water chunk turns to obsidian where it touches the chunk's water while the chunk is promoted (136 of 953 cells in the large window, same on 1.21.1 and 1.21.11); this predates the version support.
- The single-cell tracing tool `tools/celltrace.py` generates the same seed with the mod off and on and prints the blocks around a cell; it was used for the lost-water cells above.
- Not tested at all: Fabric Loader versions other than the one the harness downloads, other Fabric API builds than the ones listed in the README, mod combinations, dedicated servers with more than three players, and anything on a human-played world.

## Customization round (blacklist, whitelist, weights, live edits, modded blocks)

All on the final jars of 1.20.1, 1.21.1, 1.21.11 and 26.3, servers run one at a time.

| Check | Tool | Result |
|---|---|---|
| Every command, the menus, persistence, filters, weights, live setblock/reroll/reset/undo, cancel and confirm | `tools/config_test.py` | 105 of 105 on each version |
| Draw unchanged by this round: the plan of 90,601 chunks (seed 8675309) against the previous jars | `tools/plan_same.py` | identical hash on all four versions |
| Modded blocks with a real block mod (`tools/testmod`: plain, light-emitting, randomly ticking and slab blocks): off by default, listed, blacklist, whitelist, weight, assign, setblock, undo with a modded id | `tools/modded_test.py` | 15 of 15 on each version; the ticking block and the slab stay out |
| A connected bot: refusal of lava with a player inside, the held-block form, the client sees the edit and the undo, and matches the saved chunk | `tools/live_play.py` | passes on each version, 0 server errors |
| A cut-off edit is rolled back at the next start (hand-written journal) | `tools/journal_test.py` | passes on each version |
| A nether portal lights in a frame that spans two obsidian chunks | `tools/obsidian_test.py` | passes on each version |
| Cost of an edit: mean tick time over 100 ticks, 26.3, 28,000-block chunks | `tools/perf_live.py` | 0.3 ms idle, 0.5 to 1.2 ms right after an edit; a 28,000 block edit takes about 7 ticks |

Reused from the earlier release validation because the generation code did not change (the draw is identical, and the
chunk pass is untouched): structure, villager, liquid, End, TNT and parity runs listed above.

Not tested: a human player; more than one player editing chunks at once; edits of chunks in the Nether and End (the code
path is the same, only the overworld was exercised); modded blocks beyond the test mod; interrupting the server inside an
edit with a real crash (the journal was written by hand).

## Compatibility round (1.20 to 1.21.10)

Smoke test (`tools/compat_smoke.py`) and the 105-check suite (`tools/config_test.py`) on the new versions; results per version are in
the matrix in [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md). Not run on the new versions: structures, villages, liquids, End, TNT,
restart, performance and multiplayer-bot suites (they exercise code shared with the first four jars, but that is an argument, not a test).
Found by the suite: a single 1.21.2 to 1.21.10 jar crashed at startup on 1.21.9 and 1.21.10 (removed spawn API) and its chat menus
would have failed on 1.21.5 and later (click events); fixed by splitting into three jars. The smoke test originally ran with spawn
safety off, which hid the crash; it now uses the default config and opens a menu.
Harness issues, not mod bugs: `/tick` does not exist before 1.20.3 (the 1.20.2 run hung until the harness was fixed), and a wrong `plan` syntax in the first smoke script.

### Automated gameplay validation (bot client, representative versions)

On 1.21.4, 1.21.8, 1.21.10 and 1.20.4 (`tools/live_play.py`): a bot joins, lava is refused around the player, the held-block form warns,
the client sees a live edit and its undo, 0 server errors. On 1.21.8 and 1.21.10: `tools/verify.py spawn restart` (spawn safe
in three seeds, commands run, restart reloads the same world, 0 chunks differ) and a nether portal in an obsidian chunk. The first
run of the spawn check failed on both because a parallel run's cleanup killed its server (harness issue); the rerun passed.
In the larger-area reload on both versions one block (a birch leaf, `(1,-5)`) differs between the two reads; I did not investigate it,
and it may be the leaf distance property, but that is a guess.
Not run on any new version: structure, loot container and spawner counts, villages, the End, TNT, liquids, performance and a second
simultaneous player. The 1.20.5 to 1.21.10 range was therefore tested for connection, commands, menus, live edits, spawn and restart only.

### Second validation round (1.20.5/1.20.6 jar, 1.21.8, 1.21.10)

- 1.20.5 and 1.20.6: new `pipeline-status` layer. 1.20.6 passes the smoke test, the 105-check suite, the bot live edit, `tools/play.py` (two players see each other's edits, Nether water, a 30,000-block TNT chunk, falling sand, reconnect after restart, 0 server errors), `tools/structures.py` (functional blocks of village, stronghold, ancient city, mineshaft, fortress, bastion and End city equal to vanilla, except sculk 130 vs 110), `tools/village.py` (6 villagers, 0 deaths, 54 of 54 crops ripe), `tools/tnt.py`. 1.20.5 only passes the smoke test.
- 1.21.8: play (same checks), structures (all functional blocks equal, spawners 24 of 24 and chests 21 of 21 in a trial chamber, portal frames 12 of 12, sculk 115 vs 117), spawn and restart (0 of 165 chunks differ). The village test timed out after the first minute (6 villagers, 5 with a bed, 3 with a workstation and trades): inconclusive, not a pass.
- 1.21.10: play and TNT chain pass.
- Not completed: `tools/verify.py` with `forced` timed out on 1.20.6 and 1.21.8 after the spawn and restart parts (those parts passed); liquids could not run on 1.20.6 (the harness needs a block catalog file for the version); End, towers, dragon, nether portal on 1.20.6 and the village test on 1.21.8 and 1.21.10 were not run. The structure test covered the nearest structure of each kind only, with nothing about loot contents beyond chest counts.

### The leaf difference on 1.21.8 and 1.21.10

What is established: in a `birch_leaves` chunk next to the spawn (chunk 1,-5, seed 8675309, 1.21.8) there are about 66 natural, non-persistent leaves
with distance 7 and no logs, in two canopy-shaped groups in the interior of the chunk. They exist right after the first generation, and they are
the ones that decay on random ticks after the restart (7 of 26,662 leaves became air). The mod's own leaves are persistent and do not decay.
A strip of 24 assigned `birch_leaves` chunks elsewhere (no trees) has none, on 1.21.8 and on 1.21.1.
What is not established: why the chunk pass leaves the canopy leaves of those two trees unreplaced. The pass replaces leaves as full blocks, and the
ordering hook is checked at startup. The likely cause is the generation-order effect on trees already noted in the terrain tests (see above), but I did not prove it.
Effect: cosmetic and tiny (a few leaves of a leaves chunk disappear), same code on every version; no fix made.
