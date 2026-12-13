# Random Chunk World

Minecraft, but every chunk is made of one random block.

Each newly generated 16x16 chunk gets exactly one material, chosen from the world seed, an
optional extra seed, the dimension and the chunk coordinates. The terrain shape stays
vanilla: mountains, caves, trees and structures keep their geometry, but every block of
the chunk, from bedrock level to the sky, becomes that one material. Some chunks are water,
lava, TNT, sand or void.

It is a server-side mod. Unmodded clients can join a dedicated server, and it works in
single player (the integrated server runs it).

Supported: Minecraft **1.21.11** (Java 21) and **26.3** (Java 25), Fabric Loader 0.20.1+ and
Fabric API.

## Install

1. Install Fabric Loader for your Minecraft version and put the matching Fabric API in `mods/`.
2. Put `random-chunk-world-mc<version>-<mod version>.jar` in `mods/`.
3. Create a **new world**. Chunks that already exist are never changed.
4. Edit `config/randomchunkworld.json` if you want; see [CONFIGURATION.md](CONFIGURATION.md).

On a dedicated server nothing is needed on the client.

## What a chunk can be

| Kind | Behaviour |
|---|---|
| Ordinary block | Natural, building, wood and decorative blocks, ores and metal blocks, functional blocks like crafting tables, hay and glowstone. Every region of 32x32 chunks draws its own mix. |
| Water / lava | Real source blocks in the shape of the terrain. Flow depends on `fluids.mode`: the default `auto` lets them flow freely except with the extreme preset, which limits it. Water works in the Nether. |
| Void | All terrain removed, bedrock too by default (`voidChunks.removeBedrock`). |
| TNT | Ordinary TNT. A cap on lit TNT per dimension keeps chain reactions from freezing the server. |
| Infested, magma, cobweb, powder snow | Uncommon. |
| Sand, gravel, concrete powder, anvils | Not used: whole chunks of falling blocks collapse. Switch them on in Custom with `categoryWeights.gravity`. |

Special chunks are uncommon and kept apart: TNT never touches lava, infested or other TNT chunks,
water and lava chunks never touch each other or a void chunk, with at least one chunk between them.
Natural lava inside a TNT chunk becomes TNT too, so nothing ignites it. See [CONFIGURATION.md](CONFIGURATION.md).

Air stays air. Natural water and lava (oceans, rivers, lava lakes, the Nether lava ocean) stay as generated
in ordinary chunks; only water, lava and void chunks override them. Portal frames, portals, spawners, vaults,
gateways and chests keep their blocks. Inside naturally generated structures, planks, logs and other full
blocks take the chunk's material while doors, beds, workstations, rails, stairs, crops and the like stay
(`structures.mode`). The stronghold portal room and the blaze spawner room stay intact in chunks that could
not hold them up. The End's obsidian towers, crystals and cages stay exactly as vanilla, and the four chunks
around the End's centre are never void, fluid or TNT.

New worlds get their spawn moved to dry, solid ground with plain solid chunks around it.

## Commands

`/randomchunks` (operators, level 2): `help`, `status`, `inspect`, `locate <material|category> [radius]`,
`preset <classic|balanced|extreme|custom>`, `enable`, `disable`, `reload`, `stats`, `catalog`.

## Build

Gradle must run on JDK 25 (Fabric Loom requires it); each Minecraft version compiles with its own toolchain.

```powershell
.\gw.ps1 build
```

Jars appear in `versions/build/<mc>/build/libs/`. `gw.ps1` also reuses an existing dependency cache
if `D:\random-block-world` is present; edit it if your layout differs.

## Docs

[CONFIGURATION.md](CONFIGURATION.md), [docs/FREQUENCIES.md](docs/FREQUENCIES.md), [TESTING.md](TESTING.md), [PLAY_TEST.md](PLAY_TEST.md),
[KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## License

MIT. The project's architecture and testing approach build on the author's earlier Random Block World project.
