# Astral Industries 0.9.0-alpha.32 — First Frontiers

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+**

Return to the Moon and Mars. Both worlds have been given their own architectural language, more expressive landscapes and coherent exploration journeys.

### Moon — First Frontier

- Refined crater fields, regolith, lunar dust and faceted rock formations reveal the rugged first frontier of human exploration.
- Redesigned the modular research outpost with a furnished laboratory and supply area, a triangular-panel geodesic dome, the fortified research bunker, the crashed vessel and the lunar mining complex with a modeled extraction drill.
- The First Frontier expedition links six existing objectives: the wreck, prospecting shelter, outpost, dome, mining complex and sealed bunker archive. The prospector guides the next objective and the planetary controller tracks progress.
- Lunar gravity is now synchronized with the player's client at one-sixth of Earth's gravity; returning to Earth restores normal movement.

### Mars — Red Frontier

- Improved the red desert palette with stratified canyon walls, lighter dust, concentrated weathered basalt and varied rocky silhouettes; preserves existing ore and landing locations.
- Redesigned the research station with custom pressure doors, industrial colony with processing equipment and supported stairs, canyon observatory with a faceted parabolic antenna, subterranean ancestral excavation with curved stone arches, and the compact prospecting shelter.
- The Red Frontier expedition now connects five discoveries: survey shelter, sample analysis, industrial restoration, observatory mapping and the ancient archive. The guide points to real sites and preserves existing exploration records and travel unlocks.
- Martian gravity is synchronized at 38% of Earth's gravity, restoring normal movement on Earth.

### Exploration, compatibility and quality

- New decorative materials and architectural pieces are collectible in Survival, hidden from JEI and have no crafting recipes. Fixed scientific displays remain protected, with no collectible item.
- Preserved original structure functions, loot tables, energy requirements and legacy structure templates. New architecture and landscape changes generate in unexplored terrain rather than rewriting existing builds.
- Lootr-compatible loot and persistent per-player mission records. No new travel gate or change to Proxima b's expedition.
- The dedicated Moon/Mars visual and gameplay validation used staged Survival test worlds, not a complete crafting-from-scratch run. Visible-window FPS and simultaneous multiplayer are not yet benchmarked. Back up your worlds before upgrading an Alpha build.

Eventide remains a future destination. Europa is the next planned world for the visual overhaul.

### Validation completed

- Final official JAR: 117/117 required GameTests passed. Its 6,047 file entries match the approved dev39 gameplay candidate byte-for-byte except for the official mod version metadata.
- Staged full-modpack test: T1 lunar round trip and six lunar objectives (dev21); T2 Mars round trip, all five Mars objectives, all six Lootr containers and save/reopen persistence (dev39). The T2 pilot returned to the original launch pad at full health, with the expected fuel consumption (20 → 10 → 0).
- Native gravity: client jumps measured ~1.25 blocks on Earth, ~4.95 on the Moon and ~2.69 on Mars; Earth's normal movement returned after leaving each world. The existing three Martian species spawned naturally.
- Migration on disposable copies from Alpha 29 and Alpha 31: all 3,545 existing Moon/Mars full chunks retained identical block and biome cells; all 101 sampled Moon/Mars storage block entities retained their NBT. Four new boundary chunks generated successfully. Other saved planetary chunks were unchanged in the Alpha 31 sample. Ordinary Overworld fluid/vegetation updates occurred during world ticking; no missing chunks or containers.
- [In-game gallery and historical before/after reference images](Astral-Industries-0.9.0-alpha.25/docs/release/alpha.32/README.md).

SHA-256 (official JAR): `3facb1dce9ed1867cb2b6fbe58350d4a0f19fde73ea960fd5b9a630566fed7c5`
