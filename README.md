# Random Chunk World

Minecraft, but every chunk is made of one random block.

Each newly generated 16x16 chunk gets exactly one material, chosen from the world seed, an
optional extra seed, the dimension and the chunk coordinates. The terrain shape stays
vanilla: mountains, caves, trees and structures keep their geometry, but every block of
the chunk, from bedrock level to the sky, becomes that one material. Some chunks are water,
lava, TNT, sand or void.

It is a server-side mod. Unmodded clients can join a dedicated server, and it works in
single player (the integrated server runs it).

Supported Minecraft versions: 1.20, 1.20.1 to 1.20.4, 1.21 to 1.21.11 and 26.3, with eight jars (two more, the first release's 1.20.1 and 1.21.1 jars, are also in `dist/`) (1.20.5, 1.20.6 and the 26.1 to
26.4 versions other than 26.3 are not supported). The version matrix with what was tested on each is in
[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) and the upload steps are in [docs/CURSEFORGE.md](docs/CURSEFORGE.md). The first
four versions below keep their own jars:

| Minecraft | Java | Fabric API tested with |
|---|---|---|
| 1.20.1 | 17 | 0.92.13+1.20.1 |
| 1.21.1 | 21 | 0.116.19+1.21.1 |
| 1.21.11 | 21 | 0.141.7+1.21.11 |
| 26.3 | 25 | 0.169.0+26.3 |

All of them need Fabric Loader 0.20.1 or newer (what the tests used) and the matching Fabric API. Every version has the
same features, commands, configuration and rules; the block pool follows what each version has (312 blocks on 1.20.1,
331 on 1.21.1, 341 on 1.21.11, 357 on 26.3).

## Install

1. Install Fabric Loader for your Minecraft version and put the matching Fabric API in `mods/`.
2. Put `random-chunk-world-mc<version>-<mod version>.jar` in `mods/`.
3. Create a **new world**. Chunks that already exist are never changed.
4. Edit `config/randomchunkworld.json` if you want; see [CONFIGURATION.md](CONFIGURATION.md).

On a dedicated server nothing is needed on the client.

## What a chunk can be

| Kind | Behaviour |
|---|---|
| Ordinary block | Natural, building, wood and decorative blocks, ores and metal blocks, functional blocks like crafting tables, hay and glowstone. Every block in the pool is exactly as likely as every other. |
| Water / lava | Real source blocks in the shape of the terrain. Flow depends on `fluids.mode` (default: natural). Water works in the Nether. |
| Void | All terrain removed, bedrock too by default (`voidChunks.removeBedrock`). |
| TNT | Ordinary TNT. A cap on lit TNT per dimension keeps chain reactions from freezing the server. |
| Infested, magma, cobweb, powder snow | One block each in the pool like any other. |
| Sand, gravel, concrete powder, anvils, ice, frosted ice | Not used: falling blocks collapse and ice melts. Other blocks that melt, decay or change by themselves are left out too, see [docs/MATERIALS.md](docs/MATERIALS.md). |

Special chunks are as rare as any single block (about 0.3% each, one in 340) and kept apart: TNT never touches lava, infested or other TNT chunks,
water and lava chunks never touch each other or a void chunk, with at least one chunk between them.
A TNT chunk that holds natural lava becomes an ordinary chunk. See [CONFIGURATION.md](CONFIGURATION.md).

Air stays air. Natural water and lava (oceans, rivers, lakes, aquifers, lava pools, the Nether lava ocean) stay exactly
where they generated, in every chunk including void, water and lava chunks; the solid blocks around and under them take the chunk's material. Portal frames, portals, spawners, vaults,
gateways and chests keep their blocks. Inside naturally generated structures, planks, logs and other full
blocks take the chunk's material while doors, beds, workstations, rails, stairs, crops and the like stay
(`structures.mode`). The stronghold portal room and the blaze spawner room stay intact in chunks that could
not hold them up. The End's obsidian towers, crystals and cages stay exactly as vanilla, and the four chunks
around the End's centre are never void, fluid or TNT.

New worlds get their spawn moved to dry, solid ground with plain solid chunks around it.

## Commands

All under `/randomchunks`, operator level 2 (console works too). `<block>` is a block id; `minecraft:` may be left out, and
other namespaces (`mymod:ruby_block`) work without quotes. Tab completion lists the blocks, categories and groups.

| Command | What it does |
| --- | --- |
| `help`, `status`, `inspect`, `stats`, `catalog` | Information about the rules, the chunk you stand in, counts and the pool |
| `locate <material or category> [radius]` | Finds the nearest chunk of a material or category |
| `plan <x0> <z0> <x1> <z1>` | Writes the planned materials of an area to a file |
| `reload`, `enable`, `disable` | Reload the configuration; turn the mod on or off for new chunks |
| `setblock` | Turns the current chunk into the block in your main hand |
| `setblock <block> [chunkX chunkZ]` | Turns a chunk into a named block; works on chunks that are already generated |
| `reroll [chunkX chunkZ]` | Gives a chunk another random ordinary material (also on generated chunks) |
| `reset [chunkX chunkZ]` | Back to the material the world assigned the chunk first |
| `undo` | Restores the blocks the last chunk change replaced (the last 8 changes, until the server stops) |
| `assign <block> [chunkX chunkZ]`, `unassign [chunkX chunkZ]` | Choose or drop the material of a chunk that is not generated yet |
| `confirm`, `cancel` | Answer a warning (valid for one minute) |
| `blacklist` / `whitelist` | Open the chat menu |
| `blacklist add\|remove <block, category:x, group:x or #tag>`, `list`, `clear`, `presets` | Edit the list; `clear` asks for `confirm` |
| `whitelist add\|remove ...`, `list`, `clear`, `presets`, `enable`, `disable` | Same for the whitelist; `enable` restricts the pool to it |
| `weight set <block> <value>`, `get <block>`, `list`, `reset <block>`, `reset all` | Optional weights; the default is 1 for every block, so all are equally likely |
| `moddedblocks enable\|disable\|status` | Experimental blocks from other mods; off by default |

Changing a list, a weight or a setting only affects chunks generated from then on. Existing chunks change only with
`setblock`, `reroll`, `reset` and `undo`.

### Changing chunks that already exist
The pass runs on a copy in memory and the result is written in batches of 4096 blocks per tick, so the server never stalls
and clients receive normal block updates. Before it starts you see a warning and must type `confirm`. Rules:

- Blocks with block entities (chests with their loot, spawners, vaults, signs, furnaces, beds) are never touched, which also
  means nothing can be lost or duplicated by `undo` or `reset`. Natural water and lava, portals and structure blocks follow
  the same rules as at generation.
- Blocks that players built cannot be told from natural ones; they are replaced and the warning says so.
- Refused: a material that would burn or drop a player standing in the chunk, TNT or lava next to a chunk it may not touch
  (the adjacency rules use the neighbours that exist), TNT in a chunk with natural lava, and a village chunk that would kill villagers.
- A journal of the old blocks is written to the world folder before the first block changes; if the server stops during
  an edit the blocks are put back, and again at the next start after a crash.
- `undo` puts back a block only if it still holds what the edit placed; blocks changed since stay as they are.
- Choices are saved inside the world folder (`randomchunkworld/chunks.json`), so two worlds with the same seed stay separate.

### Blacklist, whitelist and groups
Entries are block ids, `#tags`, `category:<name>` or `group:<name>`. Categories: `common`, `building`, `decorative`,
`valuable`, `functional`, `hazardous`, `infested`, `water`, `lava`, `void`, `tnt`. Groups: `ores`, `stone`, `wood`, `leaves`,
`glass`, `wool_concrete`, `animated`, `performance` (leaves, glass and the animated blocks: magma, sea lantern, prismarine,
sculk, respawn anchor, crying obsidian). Nothing is blacklisted by default.
The chat menus show every block with `[x]`/`[ ]`, its chance, a search (`search <text>`), pages, select all and clear for the
shown blocks, category presets, and the pool size after your choices; nothing is saved until you click `[APPLY]`.

## Build

Gradle must run on JDK 25 (Fabric Loom requires it); each Minecraft version compiles with its own toolchain (Java 17, 21
or 25). The shared code is in `core` (no Minecraft types) and `mod`; what differs between versions lives in small
`compat/<layer>` folders that `versions.json` lists per version.

```powershell
.\gw.ps1 build
```

Jars appear in `versions/build/<mc>/build/libs/`. `gw.ps1` also reuses an existing dependency cache
if `D:\random-block-world` is present; edit it if your layout differs.

## Docs

- [CHANGELOG.md](CHANGELOG.md)

[CONFIGURATION.md](CONFIGURATION.md), [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md), [docs/FREQUENCIES.md](docs/FREQUENCIES.md), [TESTING.md](TESTING.md), [PLAY_TEST.md](PLAY_TEST.md),
[KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## License

MIT. The project's architecture and testing approach build on the author's earlier Random Block World project.
