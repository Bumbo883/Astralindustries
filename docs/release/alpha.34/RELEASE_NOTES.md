A quieter frontier beyond Neptune, and a renewed cast of creatures across the Solar System. Alpha 34 brings Triton’s **Echoes of Ice** expedition together with the planetary fauna overhaul, as a Christmas alpha pre-release.

## ❄️ Triton — Echoes of Ice
- Reworked Triton’s dark blue-violet glacial terrain, frost, layered ice, native rocks, and night sky with Neptune on the horizon. Existing resources and previously generated chunks are preserved.
- Redesigned the Deep Space Relay and Frozen Particle Laboratory with curved, faceted architecture, scientific equipment and clearer access.
- Integrated the Cryogenic Research Complex into its natural ravine, refining the entrance and interior while preserving its protected vault, restoration requirements, guardian and loot.
- Connected four optional expedition records: recover the relay signal, restore the particle laboratory, repair the complex, and defeat the Vault Custodian to recover the vault.
- Improved prospecting guidance and widened fallback searches when a predicted site cannot generate. Reduced structure clustering while preserving mineral veins.
- Reduced Ice Warden crowding, synchronized Triton’s gravity (approximately 7.9% of Earth’s), and refined the Custodian encounter. The guardian has 120 health and retains a telegraphed attack.

## 🧬 Planetary Fauna Overhaul
Eleven existing creatures received new articulated, facet-based geometry and pixel-art textures while preserving their entity IDs, attributes, collision boxes, AI and spawning rules.
- **Moon:** Lunar Alien, Regolith Crawler, Lunar Sentinel.
- **Mars:** Basalt Grazer, Dune Burrower, Crimson Stalker.
- **Europa:** Icebreaker, Cryolume, Abyssal Hunter.
- **Titan:** Amber Floater.
- **Triton:** Ice Warden.

Prismatic Grazer, Void Guardian and Vault Custodian retain their previously approved designs. Translucent veils, luminous ice fractures, bioluminescent aquatic anatomy and angular armor now distinguish the different habitats.

## 🛠️ Rendering Compatibility
- Fixed a Sodium incompatibility in which its cached cuboid renderer drew the initial placeholder faces instead of Astral’s custom post-bake polygons.
- The client now draws only explicitly marked custom meshes using their actual vertices, normals and UVs. Normal cubes and other mods retain their existing rendering path. Sodium does not need to be disabled.
- Verified the 11 remodelled creatures and the three preserved designs with Sodium active in the full integration modpack.

## 🚀 Validation & Compatibility
- Minecraft 26.1.2 · NeoForge 26.1.2.130+ · Java 25.
- Triton: staged Survival T5 round trip in the full integration modpack, all four objectives, four Lootr chests, permanent gate unlock, and no guardian respawn after reopening.
- Legacy migration: 522 previously generated Triton chunks, ten storage containers, and 81 Overworld chunks remained unchanged in the audited copy.
- Fauna: 28 in-game captures of 14 staged subjects in their home dimensions with the 201-JAR integration profile (including the QA probe), successful normal client shutdown. The staged render test is not a natural-spawn or full multiplayer/performance benchmark.
- 118/118 required GameTests passed on the official Alpha 34 build; all 7,369 internal entries match the validated Dev.3 candidate except for version metadata.
- Back up your worlds before upgrading an Alpha build. Existing chunks are not retroactively rebuilt; the new terrain and structure generation applies in unexplored areas.
- Eventide and A.R.I.S. remain planned for future Alpha milestones. The existing orbital infrastructure, Overworld visuals and global mechanics are next for review, including the reported oxygen-refill issue.

Merry Christmas, and thank you for exploring Astral Industries! 🎄

## 📸 In-game Gallery

Actual screenshots from the approved Triton development builds and the final Sodium-compatible modpack test.

| **Triton glacial landscape** | **Neptune on the horizon** |
| --- | --- |
| ![Triton glacial landscape](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-landscape.png) | ![Neptune on the horizon](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-neptune.png) |

| **Deep Space Relay** | **Frozen Particle Laboratory** |
| --- | --- |
| ![Deep Space Relay](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-relay.png) | ![Frozen Particle Laboratory](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-laboratory.png) |

| **Scientific displays** | **Cryogenic ravine** |
| --- | --- |
| ![Scientific displays](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-research.png) | ![Cryogenic ravine](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-ravine.png) |

| **Cryogenic Research Complex** | **Protected vault** |
| --- | --- |
| ![Cryogenic Research Complex](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-complex.png) | ![Protected vault](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/triton-vault.png) |

| **T5 landing** | **Lunar Alien** |
| --- | --- |
| ![T5 landing](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/t5-landing.png) | ![Lunar Alien](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/lunar-alien.png) |

| **Regolith Crawler** | **Lunar Sentinel** |
| --- | --- |
| ![Regolith Crawler](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/regolith-crawler.png) | ![Lunar Sentinel](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/lunar-sentinel.png) |

| **Basalt Grazer** | **Dune Burrower** |
| --- | --- |
| ![Basalt Grazer](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/basalt-grazer.png) | ![Dune Burrower](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/dune-burrower.png) |

| **Crimson Stalker** | **Icebreaker** |
| --- | --- |
| ![Crimson Stalker](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/crimson-stalker.png) | ![Icebreaker](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/icebreaker.png) |

| **Cryolume** | **Abyssal Hunter** |
| --- | --- |
| ![Cryolume](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/cryolume.png) | ![Abyssal Hunter](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/abyssal-hunter.png) |

| **Amber Floater** | **Ice Warden** |
| --- | --- |
| ![Amber Floater](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/amber-floater.png) | ![Ice Warden](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.34/docs/release/alpha.34/images/ice-warden.png) |


[Full changelog](https://github.com/Bumbo883/Astralindustries/blob/v0.9.0-alpha.34/CHANGELOG.md)

SHA-256: `CBA1191397F5EFDBA0E075B6DA23C35981A75F5A6EB88C7F713C7DD43E6E7DCB`


