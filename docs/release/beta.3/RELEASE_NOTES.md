# Beta 3 - Planetary Field Repairs

The second field-feedback update focuses on rendering compatibility, industrial fluid handling, flight presentation and planetary exploration quality of life. The existing space progression and previously approved skies remain intact.

## Fauna rendering
- Fixed incomplete custom creature models in the tested ModernFix integration. Astral now isolates its procedurally shaped model cubes before modifying their geometry, rather than mutating shared cached cubes. ModernFix remains enabled; creature artwork is unchanged.
- Reviewed all 14 custom fauna targets in the actual integration profile, including the Lunar Alien, Basalt Grazer, Icebreaker, Amber Floater, Ice Warden, Prismatic Grazer and Void Guardian. A.R.I.S. also passed a separate native render check.

## Industrial logistics
- Added 1,000 mB buckets for crude petroleum, refined oil, rocket fuel and cryogenic fuel, with distinct inventory icons and English and Brazilian Portuguese names.
- Fill and empty these buckets through compatible fluid tanks. Incompatible fluids and partial bucket transactions are rejected without consuming the bucket or fluid. Existing canisters and the industrial extraction chain remain intact.
- Fluid pipes now select an unambiguous connected outlet on ordinary placement and can turn a previously dangling input into a connected corner. Horizontal and vertical connections preserve directed flow and valid existing pipe settings. Manual rotation remains available; this is not an unrestricted bidirectional network.

## Visual and flight refinements
- Removed overlapping surfaces from the launch pad guide and edge models and the Titan Survey Sample Case to reduce z-fighting.
- Improved the Europa approach lamp model with a rear mounting contact and supports for its generated pillar placement.
- During a successfully applied external cinematic camera, the first-person hand and normal gameplay HUD are hidden for launch and descent. The Astral flight overlay remains visible, and the ordinary HUD returns after flight. Camera collision fallback and the existing scene-skip control remain intact.
- Dry, protected Eventide camera positions no longer receive the local wave mesh, immersion tint or residual wave spray while the wave overlaps the shelter. Exposed players still experience the wave and its existing impact damage. Wave timing, dimensions, movement and authoritative shelter rules remain unchanged.

## Exploration and rewards
- Improved supplies in the small repeatable Mars survey shelters, both Europa Ice Mine chests, and the Proxima b monolith chests. A monolith chest now guarantees one Proxima Crystal while retaining its existing randomized material pool. The four-fragment Eventide authorization gate is unchanged.
- Reduced Mars survey shelter candidates to one per four regions and halved the candidate density of Europa's mines, stations and survey markers. Geological seams, major structures, laboratory and observatory selection rules, and existing terrain remain intact. The new placement rules apply to future generated chunks.
- The major Mars canyon, excavation and underground structures, Europa laboratory and observatory rewards, and Proxima b mountain laboratory and vault loot were not changed.

## Validation
- 155 required GameTests passed, including four industrial bucket types, directed corner and vertical transfers, deterministic Mars shelter selection and Europa population checks.
- Integration profile: 198 JARs including the QA harness (196 third-party mods, Astral and the harness), 19,696 loaded recipes and 21/21 KubeJS scripts without errors. All 14 fauna targets were inspected in-game. The configured shader file was unavailable, so Iris ran without an active shader pack.
- Native Minecraft: seven real Survival bucket interactions checked conservation and rejection cases; a real pipe placement turned an input and connected the vertical outlet. The T1 Earth–Moon–Earth flight completed with fuel 16 → 8 → 0; the external camera hid the gameplay HUD and restored it after landing. The player took ordinary hostile mob damage while on the Moon.
- Controlled native tests checked two wave scenarios (exposed impact and dry shelter), 80 actual loot-table chest samples with no reroll, launch pad configurations from 1×1 to 5×5, and A.R.I.S. rendering.
- No existing crafting recipe was changed or added in this update. The non-fauna integration flows were tested natively, not repeated across the entire modpack. Full organic progression, active shader packs, simultaneous dedicated multiplayer and a dedicated old-save migration comparison remain wider Beta validation work.
- Back up your worlds before updating. Use matching mod versions on clients and servers.

## In-game gallery

![Lunar Alien restored in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/lunar-alien.png)

![Basalt Grazer restored in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/basalt-grazer.png)

![Icebreaker restored in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/icebreaker.png)

![Void Guardian restored in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/void-guardian.png)

![A.R.I.S. native render check](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/aris.png)

![Launch pad surface and corner checks](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/launch-pad.png)

![Titan survey sample case](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/titan-sample-case.png)

![Europa approach lamp attached to supports](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/europa-approach-lamp.png)

![Four new industrial buckets in the inventory](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/industrial-buckets.png)

![Automatically connected vertical pipe corner](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/fluid-pipe-corner.png)

![External launch camera during real lunar flight](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/external-launch.png)

![External touchdown camera during real lunar landing](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/external-descent.png)

![Exposed to the Eventide wave in a controlled Survival fixture](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/eventide-exposed.png)

![Dry shelter during the same wave overlap test](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/eventide-shelter.png)

![Example monolith loot from a controlled chest-table test](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.3/docs/release/beta.3/images/monolith-loot.png)

🌻
