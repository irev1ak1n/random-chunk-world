# Random Chunk World

Minecraft, but every chunk is made of one random block.

Each newly generated 16x16 chunk gets exactly one material, chosen from the world seed, an
optional extra seed, the dimension and the chunk coordinates. The terrain shape stays
vanilla: mountains, caves, trees and structures keep their geometry, but every block of
the chunk, from bedrock level to the sky, becomes that one material. Some chunks are water,
lava, TNT, sand or void.

It is a server-side mod. Unmodded clients can join a dedicated server, and it works in
single player (the integrated server runs it).

Supported Minecraft versions, one jar each (the details are in [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)):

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

`/randomchunks` (operators, level 2): `help`, `status`, `inspect`, `locate <material|category> [radius]`, `assign <material> [chunkX chunkZ]`, `reroll [chunkX chunkZ]`, `unassign [chunkX chunkZ]`,
`plan <x0> <z0> <x1> <z1>` (writes the planned materials to a file), `enable`, `disable`, `reload`, `stats`, `catalog`.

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
