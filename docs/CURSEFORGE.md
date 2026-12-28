# CurseForge upload steps (not done yet; nothing is published)

For every file: Game: Minecraft, Mod Loader: **Fabric**, Environment: **Server side** (works on unmodded clients), Release type: **Beta**
(no human has played it yet), Required dependency: **Fabric API**. Change log: copy the 0.1.0 and Compatibility round sections of
`CHANGELOG.md`. Checksums are in `dist/SHA256SUMS`; compare them after downloading.

| File in `dist/` | Game versions to tick | Java |
|---|---|---|
| `random-chunk-world-mc1.20-1.20.1-0.1.0.jar` | 1.20, 1.20.1 | 17 |
| `random-chunk-world-mc1.20.2-1.20.4-0.1.0.jar` | 1.20.2, 1.20.3, 1.20.4 | 17 |
| `random-chunk-world-mc1.20.5-1.20.6-0.1.0.jar` | 1.20.5, 1.20.6 | 21 |
| `random-chunk-world-mc1.21-1.21.1-0.1.0.jar` | 1.21, 1.21.1 | 21 |
| `random-chunk-world-mc1.21.2-1.21.4-0.1.0.jar` | 1.21.2, 1.21.3, 1.21.4 | 21 |
| `random-chunk-world-mc1.21.5-1.21.8-0.1.0.jar` | 1.21.5, 1.21.6, 1.21.7, 1.21.8 | 21 |
| `random-chunk-world-mc1.21.9-1.21.10-0.1.0.jar` | 1.21.9, 1.21.10 | 21 |
| `random-chunk-world-mc1.21.11-0.1.0.jar` | 1.21.11 | 21 |
| `random-chunk-world-mc26.3-0.1.0.jar` | 26.3 | 25 |

`random-chunk-world-mc1.20.1-0.1.0.jar` and `random-chunk-world-mc1.21.1-0.1.0.jar` (the first release's jars, which accept only
1.20.1 and 1.21.1) are in `dist/` too. Do not upload them separately: the range jars above cover those versions.

Do not tick 26.1, 26.2 or 26.4: there is no jar for them. Describe the beta status and the known
limitations (`KNOWN_LIMITATIONS.md`) in the description. Publishing is a separate step the owner does.
