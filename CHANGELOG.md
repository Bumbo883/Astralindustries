# Changelog — Astral Industries

All notable changes are documented here. Format based on "Keep a Changelog"; versions follow the mod version folder (`Astral-Industries-0.9.0-alpha.25`).

## [0.9.0-alpha.27] — Astral Skies and Planetary Exploration

- **Aerospace Forge exterior** (`astral_industries:aerospace_forge`): replaced the shared industrial shell with a graphite and ceramic block featuring twin feed ports, cooling vents, and a recessed chamber with a grille. Both states use the same geometry. During production, the chamber switches from dark copper to amber. Updated `models/block/aerospace_forge{,_on}.json` and added the six textures under `textures/block/aerospace_forge/`. The existing block ID, item model link, state, recipe, and saved machine data are preserved.
- **Final package validation:** offline build, worldgen checks for all six configured destinations, and 59/59 GameTests on the isolated rerun. The packaged JAR produced aerospace steel and changed from idle to active and back to idle in an isolated client with JEI. The final T4 Titan round trip also passed, including module separation, skipping with K and returning to the linked Earth dock. Actual idle and active captures appear in the release notes. The initial GameTest run had one intermittent `rocket_boarding` failure.

### Rocket transit and flight map (unreleased)

- **Transit HUD and cutscene** (`RocketTransitScene.java`, `RocketFlightOverlay.java`): the plain transit screen now displays an exterior view with moving stars, the rocket's existing item model, and the departure and arrival bodies. Titan uses the existing Titan and Saturn sky textures with procedural rings. A first landing can show the existing `astral_industries:landing_module` model separating after the arrival vehicle confirms it. The rebindable `key.astral_industries.skip_transit_scene` defaults to K and hides the scene for the current transit. Localized in English and Brazilian Portuguese. No asset replacements, audio changes, save migration or changes to flight duration and fuel.
- **Flight map** (`FlightMapScreen.java`): transit, Dyson/ring status, equipment, and mining guidance have separate rows, with space before the launch button. The Titan departure map was captured in CurseForge with JEI active.
- **Arrival handoff:** the module shot now starts when the gameplay view is visible, with a bounded wait for the arrival vehicle. Its 32 ticks run over the ongoing descent. The flight timer and landing rules are unchanged.
- **Validation:** offline build and 59/59 GameTests passed. A muted CurseForge run captured the Earth departure, Titan approach, and cabin descent. A separate hidden client loaded the same packaged JAR, JEI, and MezzConfig from the CurseForge profile. It captured the module separating on the outbound leg, then injected K through Minecraft's key binding on the return. The transit HUD stayed visible and the T4 landed on the original dock with zero cryogenic fuel. Owner approval is pending.

### PE-02 worldgen baseline (unreleased)

- Europa now generates `europa_salt_fields` in new chunks. The regional placement uses 12 attempts for the existing salt ore at Y 20–50, up from eight in the legacy biome. Surface geometry, Europa Ice, secondary ore, sites and spawns are preserved. A disposable save retained the sampled legacy chunk after upgrade. No graphics, models, audio or sky rendering changed.
- Mars now generates `mars_hematite_fields` in new chunks alongside its original biome. The new region uses 15 placement attempts at Y 12–62 for the existing hematite ore. The legacy region retains 10. Survey sites, other ores, terrain geometry and existing content IDs are preserved. Tested across three biome seeds and in a copy of a pre-change save. No graphics, models, audio or sky rendering changed.
- Added a GameTest for the six legacy biome/noise-settings and resource references and a deterministic JSON validator for the dimension-to-biome and placed/configured-feature links. No terrain, resources, biomes, structures, saves or IDs were changed by this increment.
- **Graphic patch notes — lunar region prototype:** Before: all new Moon chunks used the `moon` biome with two underground lunar-ice placement attempts per chunk. After: new chunks can also use `moon_ice_fields` (`data/astral_industries/dimension/moon.json`, `worldgen/biome/moon_ice_fields.json`, `worldgen/placed_feature/lunar_ice_fields_ore.json`), with five attempts at Y 8–36 using the existing ore texture; legacy regions retain two attempts. No textures, models, sky rendering or IDs of existing assets changed. Dedicated-server QA on a copy of a pre-change save preserved all three sampled legacy chunks (`moon`) beside new `moon_ice_fields` chunks with continuous height (±1 block); lunar outposts were located on both test seeds. Frequency sampling (49 chunks per biome) measured 0.88 ice-ore blocks/chunk in `moon` and 2.16 in `moon_ice_fields` (2.45×), matching the 5-vs-2 attempts; the value stays at five. Singleplayer visual inspection found the two regions' surfaces identical (same terrain, rock, sky and structures), so the boundary is not visible; diagnostic 2×2-chunk cuts (`docs/release/pe02-region/ore-map-*.png`) show both ore families with visibly more ice ore in the ice fields. Four client sessions had no `ERROR`/`FATAL`. The worldgen test now also asserts the y=80 lunar landing deck stays clear (y72–80) on three seeds. Visual approval of this prototype region was recorded under the owner's explicit delegation, limited to visual identity/continuity; a manual in-client flight was not performed.

### Celestial sky in-world rendering correction (unreleased)

> **Graphic change — patch notes.** The sky PNGs themselves are unchanged; this corrects their placement/compositing in `src/main/java/dev/astralindustries/client/CelestialSkyRenderer.java`.
>
> | Asset family / IDs | Before | After |
> | --- | --- | --- |
> | `astral_industries:sky/*` (Sun, Earth, Moon, Mars, Jupiter, Saturn, Europa, Titan, Neptune, Triton, Proxima Centauri; station Earth limb) | Only one triangle of each four-vertex disc rendered, leaving a diagonal hole over the underlying halo | Two explicit triangles form the full textured disc; the sky texture pass does not write world depth |
> | Planet/moon phases | Offset circular shadows overflowed the discs and reversed the lit side | Shadow strips stay inside each disc and use the Sun-facing side |
> | Star halos / distant bodies | Opaque oversized glow covered sky details; planets in other star systems appeared as dots | Translucent compact glow; sub-threshold distant planets are omitted |
> | Overworld `sun` and `moon` | Oversized discs dominated the sunset sky | Disc radii reduced to one quarter on the Earth surface only; Moon/Earth views from other sites retain their scales |
> | Celestial fan layers (halo, stars, phases, rings) | Vanilla `SKY` pipeline ignored alpha; star tint also forced fully opaque alpha, so a beige solar disc and bright stars covered the scene | A dedicated blended sky-fan pipeline respects translucency; star tint preserves the calculated day/night alpha |
> | Overworld `sun` / `moon` sky positions | Raw orbital vectors could put both beside each other and did not track `/time set` | Sun rises east and sets west on the Overworld clock; Moon uses the opposite direction (rises as Sun sets), including the station's Earth reference |
> | Planet families (`earth`/`moon`, `mars`, `jupiter`/`europa`, `saturn`/`titan`, `neptune`/`triton`) | Several bodies clustered next to the star in the same patch of sky | Stable per-family azimuth offsets spread the discs while keeping the observer's parent body in its original direction; orbital positions, IDs and travel data remain unchanged |
> | `black_hole` | Catalogued below the sky horizon from Earth (`y=-12000`), so its distant disc could not be spotted | Sky offset raised above the horizon (`y=+12000`); still deliberately small from the Overworld, separate from the future dominant Eventide view |
> | Distant planet discs (`mars`, `jupiter`, `saturn`, `proxima_b`, `neptune`), `proxima_centauri` and `black_hole` | Shared angular sizing left several planets too large and did not enforce the owner's distant-body hierarchy | Renderer-scale radius order: Mars 1.4 > Jupiter 1.05 > Saturn including rings 0.94 > Proxima b 0.55 > Neptune 0.32; red dwarf 0.45, distant black hole 0.16 (scaled only to 0.45 in farther views). These are render units, not changes to orbital sizes or save data. Proxima b still lacks an approved PNG, so it is **not rendered** from distant observers. |
> | Moon and planet phases (`moon`, `earth`, `mars`, etc.) | Shadow overlay used alpha 215/255, obscuring the approved surface textures | Shadow alpha reduced to 95 for moons and 70 for planets; physical lighting direction no longer depends on the stylized display azimuth. Sky PNGs remain unchanged. |
> | Distant planets and satellites (`mars`, `jupiter`, `saturn`, `proxima_b`, `neptune`, `earth`, `europa`, `titan`, `triton`, `moon`) | Previous small-disc layout still looked too close; Jupiter and Saturn could share a sightline | Distant discs reduced by about 25% (Mars 1.05, Jupiter 0.79, Saturn 0.30 + rings 0.70, Proxima b 0.41, Neptune 0.24 renderer units); Saturn/Titan family offset changed from 145° to 50°, without changing orbital data or locally dominant parent views. Proxima b remains unrendered at long distance pending approved art. |
> | `black_hole` apparent disc | Fixed-width accretion band and near-side strip (0.8/0.7 units) exceeded the 0.16-unit shadow, producing a diffuse streak | Shadow radius raised to 0.85 units so the motif resolves; both band thicknesses now scale with radius, and the glow is omitted in distant views. Maximum in closer views is 2.55 units. No texture, ID or save changes. |
> | Overworld celestial sky (`sun`, `moon`, planets, stars, black hole) | Distant bodies remained visible during the day, as in the owner's daytime screenshot | In the Overworld only, from clock time 0–11999 the renderer draws just the Sun; from 12000–23999 the other bodies and starfield return (Sun remains subject to the horizon). Other dimensions, sky positions, orbital data, telescope rules, IDs and saves are unchanged. PNGs were not edited. |
>
> No block/item/model PNGs, IDs, saves or recipes changed. The temporary unapproved `proxima_b.png` (a copy of Mars) was removed; distant Proxima b is below the visibility threshold from other worlds, and the observer does not draw its own planet. The telescope uses the same Overworld clock for Sun/Moon horizon checks; other orbital metadata is unchanged. `build --offline` and 53/53 GameTests passed after the daytime-only-Sun change (one known intermittent rocket timing failure on an earlier run, passed on rerun). The owner confirmed the day/night behavior in game without a new screenshot and the corrected black hole with an in-game screenshot, then approved the **currently implemented sky as a whole in principle**. This does not approve the missing distant Proxima b texture or future Eventide sky; later visual changes require review of the changed scope.

## [0.9.0-alpha.26] — Industrial Rebalance + logistics (A00 + TA-01/PE-01, A01 inc. 1–6, A02 inc. 1–6)

> Release candidate. MC 26.1.2 / NeoForge 26.1.2.130 / Java 25. JEI opcional.

### Planetary mining tiers (TA-01 / PE-01) — commit `37414ec`

- **Exclusive ores now require diamond pickaxes** on Moon, Mars, Europa and Titan (previously iron): `lunar_iron_ore`, `lunar_crystal_ore`, `lunar_ice_ore`, `martian_crystal_ore`, `martian_hematite_ore` (newly classified; previously in no tier tag), `europa_salt_ore`, `titan_compound_ore`, `asterite_ore`. Example: an iron pickaxe now breaks `lunar_iron_ore` with **no drop**; a diamond pickaxe drops raw iron (verified manually in a test client).
- **Triton and Proxima b ores now require netherite** (`triton_crystal_ore`, `proxima_crystal_ore`) via the new NeoForge tag `data/neoforge/tags/block/needs_netherite_tool.json`. Example: a diamond pickaxe breaks `triton_crystal_ore` with no drop; a netherite pickaxe drops Triton Crystal.
- `needs_iron_tool` no longer lists ores (machines keep their iron requirement). Vanilla Overworld mining is unchanged.
- **Vanilla secondary deposits are dimension-gated server-side**: copper ore on Mars/Titan, iron ore on Titan, nether quartz ore on Triton and amethyst block on Proxima b require the planet's tier without changing Overworld/Nether ore mining (`PlanetaryMiningRules` + `PlayerEvent.HarvestCheck`).
- **Explosions can no longer destroy gated ores** (TNT bypass closed).
- **Local mining drone**: gained a persisted mining-module tier. On the Moon it only extracts with a tier 2+ module; install by using a tier 2/3 drone item on the drone block. Pre-existing tier 1 drones idle until upgraded.
- **Remote drone missions**: launch now blocked with "Mining drone module tier too low" below the required tier; missions launched before the rule complete on claim **without resources** (legacy-save handling).
- Recipes: `mining_drone_tier_2` now consumes a **diamond pickaxe** (was iron); `mining_drone_tier_3` now consumes a **netherite pickaxe** (was diamond).
- **UI (only visual change in this batch)**: the flight map now shows a "Diamond/Netherite pickaxe required for mining" line for the selected destination. No textures, models, sounds or block/machine artwork were created or modified.

### Energy network fairness + instrumentation (A01 inc. 1 / TA-02) — commit `fdf992c`

- Machine energy distribution is now **fair**: eligible receivers get equal shares of the 1.000 FE/t budget in round-robin order (persistent `transfer_cursor`), instead of the first BFS target taking the whole budget every tick. Transactional conservation is preserved; battery-to-battery looping remains blocked.
- Cable route search limit is now the server config `cableSearchLimit` (default 128, range 16–2048) and route searches are counted (`EnergyRoutes` stats) for profiling.

### Server configs (A01 inc. 2 / TA-04) — commit `8bb747f`

- New server-side options with **unchanged defaults**: `generatorFuelTicks=1600`, `miningDroneFePerTick=20`, `miningDroneCapacity=48000`, `miningDroneWorkTicks=100`. Verified in the generated `astral_industries-server.toml`. No gameplay values changed.

### Scale profiling + visual baseline (A01 inc. 3 / TA-02 + VO-00) — commit `1c7642a`

- Isolated profile with 1.020 machines (340 generators + 340 cables + 340 batteries) in a test world sustained **20,03 TPS** over 461 ticks (`/debug`); the temporary datapack used for the profile was removed and the test area cleaned.
- Visual inventory baseline (`VO00_VISUAL_INVENTORY.md`): 328 PNGs by family (167 block, 127 item, 12 entity, 24 GUI), 153 models, 40 blockstates, 9 client screens; gaps recorded (no own audio, no own particle textures, duplicated `pressure_suit.png` path to verify). **No artwork was created or modified.**

### Owner-approved balance decisions + config expansion (A01 inc. 4)

- **D1 — Target generation scale approved as direction** (coal 80; liquid 320; nuclear 2.000; orbital 8.000; fusion 32.000; Dyson 128.000; dark-energy generation 1.000.000 FE/t). Applied now only where a system exists (coal 80 already in effect); the remaining tiers enter when their systems are built (A06) — no placeholder reactors created. Dark energy remains a synthesis/material chain, not FE generation.
- **D2 — Press proposal applied**: manual crafting of aerospace plate is now **2 steel → 1 plate** (was 2 plates); the industrial press stays 1 → 1 at 4.000 FE/operation. No advanced press exists, so none was added.
- **D3 — Dyson kept**: sphere bonus 192 FE/t and advanced receiver 256 FE/t unchanged until the A06 rework.
- **D4 — Antimatter cycle audited**: capsules are only consumed as material (advanced propulsion core); no path converts them back into energy, so no free-energy cycle exists. Invariant recorded: any future annihilation-for-energy must cost more than synthesis (76.800 FE).
- **D5 — Config expansion (unchanged defaults)**: `generatorCapacity=40000`, `batteryCapacity=1000000`, `darkEnergyBatteryCapacity=8000000`, `satelliteFuel=8`, `roverFuel=12`, `droneFuel=16`, `satelliteDuration=200`, `roverDuration=400`, `droneDuration=600`, all range-validated server-side.

### Per-machine FE/t configs + verified common tag (A01 inc. 5)

- Server configs with unchanged defaults: `alloySmelterFePerTick=40`, `oxygenatorFePerTick=40`, `orbitalRefinerFePerTick=1` (cost and receive limit), `oilRefineryFePerTick=8`, `oilPumpFePerTick=6`, `antimatterSynthesisFePerTick=128`, `darkEnergyFePerWorkUnit=1`, `habitatPressureFePerTick=1`.
- Common tag verified against NeoForge 26.1.2 conventions: only `lunar_iron_ore` (drops vanilla raw iron) joined `c:ores/iron`. Custom materials (martian hematite, aerospace steel, alloys) were deliberately not declared equivalent to common materials.

### Work durations configurable (A01 inc. 6)

- Server configs with unchanged defaults: `pressWorkTicks=100`, `alloySmelterWorkTicks=160`, `oxygenatorWorkTicks=300`, `orbitalRefinerWorkTicks=200`, `oilPumpWorkTicks=80`, `oilRefineryWorkTicks=100`, `antimatterSynthesisWorkTicks=600`, `darkEnergyWorkPerCell=60000`. In-flight progress is clamped to the new total on reload.

### Route stock and chaining (A02 inc. 5, decisions 1b)

- Per-rocket route stock (persisted, cap 8, only payloads valid for the current target/sector): LOAD_STOCK moves matching payloads from the player inventory (drains whole stacks), CLEAR_STOCK returns them (leftovers stay queued, never voided). Console shows count + first 3 payload names. After each delivery+return with auto-route ON, the next stocked payload moves into the empty bay and the countdown auto-starts when READY — unattended multi-cycle routes while fuel lasts. Restart-safe (no spurious launch from idle or from NBT restore).
- Payloads still stack to 1 and the bay still holds 1, so stock is the multi-cycle mechanism (no multi-payload bay UI needed).

### Batch delivery for megastructures (A02 inc. 6, decision 2: 4 parts, fuel xN)

- One flight delivers up to 4 identical parts (`Shipment.count`, 1–4, backward-compatible default 1): Dyson sectors validate the whole batch against remaining slots; ring orbits validate against accepting pairs and fill them in order on arrival. 1 pending per sector/orbit kept; over-capacity batches rejected as FULL with nothing consumed. `CargoMission` carries `batch` (fuel × batch, same duration); the console projects the batch from bay + identical route-stock prefix (capped by stock, 4/flight and destination room) and shows cost total + "Batch ×N".
- Physical dispatch consumes bay (1) + stock extras after a successful dispatch; in-memory only, so a crash before save rolls everything back consistently.
- During implementation, caught and fixed a real regression (batch capacity check shadowing NEEDS_COLLECTORS) via the pre-existing ring test.

- New auto-route toggle on the Cargo Launch Control: with the flag ON (persisted per rocket, `cargo_auto_route`), loading a valid payload onto a fueled, parked rocket starts the countdown without pressing LAUNCH; every cycle still passes full `readiness`, fuel and payload checks. Toggling OFF, aborting, or restarting mid-countdown behaves as before; loading during entity NBT restore never auto-launches. New console button + EN-US/PT-BR strings (no texture/model changes — text only).
- New GameTest `auto_route`: toggle on → load → COUNTDOWN without LAUNCH; toggle off → READY waits for LAUNCH; flag survives save/load.
- Limitation (by design, payloads stack to 1 and the bay holds 1): each cycle still needs the player to load the next payload + fuel. A multi-payload bay/stock for unattended cycles is the explicit next step.

- Server configs with unchanged defaults: `dysonCollectorFuel=14`, `dysonCollectorDuration=240`, `dysonSegmentFuel=20`, `dysonSegmentDuration=360`, `blackHoleCollectorFuel=24`, `blackHoleCollectorDuration=600`, `blackHoleStabilizerFuel=32`, `blackHoleStabilizerDuration=800`. `DysonArray.Part` and `BlackHoleArray.Part` read the config; existing tests kept passing unmodified (they already use `Part.duration()` dynamically).

### Cargo console layout fixes (A02 UI, after the alpha.26 jar) — not in the published jar

> Found during in-game validation of the published alpha.26 build. Ships in the next build; the `.jar` attached to v0.9.0-alpha.26 is unchanged.

- **Route toggle label**: the button is wider (104 → 116 px), so `Auto route: OFF` / `Rota auto: DESLIGADA` is no longer clipped on the left. Text unchanged.
- **Status message**: moved up (y 104 → 97) and widened (96 → 108 px), so two-line messages such as "Refuel the rocket on deck" no longer overlap the Stow/Unstow buttons.
- **Batch line**: the separate "Batch ×N" line overlapped the second line of the fuel text. In batch mode (N > 1) the panel now shows one two-line label, `Batch ×N · cost X` (PT-BR: `Lote ×N · custo X`), replacing the `cargo_batch` key (EN-US and PT-BR). Trade-off: the tank value ("Tank X /") is hidden while a batch is projected; single-part display is unchanged.
- Text and layout only: no textures, models, sounds or artwork were created or modified.
- Validation: `compileJava` and `build --offline` successful; `runGameTestServer` 48/48 (one `rocket_crewed_route` timing flake in two earlier runs, passed on rerun); both lang JSONs parsed; in-game check in the dev client (`runClient`) on the QA world confirmed the three layouts and the single-part display.

### Ilmenite artwork implemented (lot A v3, owner-approved variant C)

> **Graphic change — patch notes.** Owner chose variant **C (Tricromia)** and approved the family; raw/ingot/plate were recolored to the C palette before implementation.
>
> | Asset | Before (placeholder) | After |
> |---|---|---|
> | `astral_industries:lunar_ilmenite_ore` | `lunar_iron_ore` texture (orange iron nuggets) | own 16×16: lunar rock with mixed dark/rust/steel nuggets, shading and iridescent glints (`textures/block/lunar_ilmenite_ore.png`) |
> | `astral_industries:raw_ilmenite` | vanilla `raw_iron` | own rusty lump (`textures/item/raw_ilmenite.png`) |
> | `astral_industries:ilmenite_ingot` | vanilla `iron_ingot` | own rust/steel ingot with violet-blue glints (`textures/item/ilmenite_ingot.png`) |
> | `astral_industries:ilmenite_alloy_plate` | `structural_alloy_plate` | own rust→steel gradient plate with rivets/glints (`textures/item/ilmenite_alloy_plate.png`) |
>
> Models repointed to the new textures; IDs, recipes and worldgen unchanged (no save impact). Validation: model JSON parse, `runGameTestServer` 53/53 (one timing flake on `rocket_launch_deck_revalidation`, passed on rerun), `build --offline`; textures verified inside the jar. **Not yet captured in game.**

### Lot C sky refinements in the celestial renderer — moon detail, layered halos, starfield, planet phases (next build)

> **Graphic change — patch notes.** Implements the owner-approved lot C direction within the current solid-disc pipeline; the elliptical Saturn ring, Gargantua-style black-hole geometry and textured planet discs remain for the next step (see `docs/release/vo-lote-c/previews/README_REALISTA.md`).
>
> | Element | Before | After |
> |---|---|---|
> | Moon in celestial sky (incl. Overworld with `overworldCelestialSky=true`) | flat disc + single hard terminator disc | seeded maria spots (stable per moon id) + softened three-layer terminator shadow |
> | Planets (e.g. Earth from the Moon) | always full flat disc | phase shadow also applied (mixed toward the sky color) |
> | Sun / Proxima / black-hole halo | one hard-edged band (2.1×, mix 0.55) | three layered fans (1.28/1.55/1.90, mixes 0.78/0.88/0.94) |
> | Stars | 4-segment diamonds at 1.6× size, uniform white | round 8-segment discs at 0.9× size with per-star brightness (0.35–1.0) and slight tint variation |
>
> The Overworld toggle stays **off by default**, so the vanilla sky (including the vanilla Moon) is untouched unless the player enables `overworldCelestialSky`. IDs, saves and configs unchanged. Validation: `compileJava`, `runGameTestServer` 53/53, `build --offline`. **Not yet captured in game** — dev-client screenshots per dimension still pending.
- **Procedural surface detail on all discs** (same POSITION/SKY pipeline, no new PNG textures): Earth continents/clouds/polar caps + atmosphere rim, Mars dark patches + cap, Jupiter/Saturn bands (+ Great Red Spot), Neptune dark storm + cirrus, sun granulation spots.
- **Saturn ring per owner reference**: wide multi-band elliptical ring (7 bands incl. the dark Cassini gap) tilted, back half behind the disc and front arc over it — replaces the circular halo disc.
- **Black hole (Gargantua style)**: shadow + thin photon ring + segmented doppler accretion band + lensed top/bottom arcs + near-side strip, **no diffuse halo** (only a faint tight glow). Apparent size scales by observer distance: smallest from Earth/Moon/Mars, larger from Europa/Titan/Triton, largest (still small) from Proxima b; Eventide remains a future dimension.
- **Orbital station Earth limb**: only at the `STATION` site (reachable in survival after cargo assembly/dock preparation) a large detailed Earth limb is drawn below the horizon. The Overworld (surface Earth) is unchanged — Earth never appears in its own sky.
- **Surface detail refined from owner references**: Jupiter wavy turbulent band boundaries + polar mottling + inner Great Red Spot shading, Neptune elongated Great Dark Spot with a cirrus arc, Earth two-landmass continents with cloud swirls, red-dwarf starspots/faculae, and Moon clustered maria with Tycho/Copernicus ray craters — mirrored in `surfaceDetail`/`moonSpots` and in the lot C v4 previews.
- **Textured planet discs (all bodies incl. Sun)**: per-body procedural PNG textures under `textures/sky/` (earth, moon, mars, jupiter, saturn, neptune, europa, titan, triton, sun, proxima_centauri) drawn as textured quads through a custom `sky_textured` pipeline (`POSITION_TEX_COLOR`, depth-tested like the sky fans), with terminator shadows and the Saturn front ring overlaid in a separate fan pass. The earlier procedural fan spots/bands are superseded by the textures for disc bodies.

### Lot B artwork implemented: telescope and observatories (VO lot B, owner-approved previews)

> **Graphic change — patch notes.** Owner-approved previews (`docs/release/vo-lote-b/previews/`) implemented with geometry/texture copied faithfully from the approved renders; no redesign.
>
> | Asset | Before | After | Paths |
> |---|---|---|---|
> | `astral_industries:optical_telescope` | vanilla `minecraft:item/spyglass` texture | own 32×32 brass/graphite icon with cyan lens | `textures/item/optical_telescope.png`, `models/item/optical_telescope.json` |
> | `astral_industries:radio_observatory` | vanilla copper cube | graphite base with inclined voxel parabolic dish, tripod and feed horn | `models/block/radio_observatory.json` (124 elements) |
> | `astral_industries:orbital_observatory` | vanilla iron cube | graphite base, stepped ceramic dome, dark slit with cyan edge, antenna | `models/block/orbital_observatory.json` (51 elements) |
>
> Block models reuse the approved `approved_energy`/`equipment` textures (no new block PNGs). IDs, recipes and saves are unchanged; collision remains the full block. Validation: JSON parse + texture-reference check, `runGameTestServer` 53/53, `build --offline` successful. **Not yet captured in game** — screenshot check in the dev client is still pending.

### Planetary controller: explicit mission objectives (next build)

> **Graphic change — patch notes.** The planetary controller Mission panel gains three text lines; no new texture, item or model.
>
> | Element | Before | After |
> |---|---|---|
> | Line at y=172 (satellite in flight/ready) | rover waypoint or the generic "dispatch missions in the Cargo Control Station" hint | `Satellite: +3 sectors on completion` (cyan) |
> | Line at y=172 (rover present, no satellite) | rover waypoint | unchanged |
> | New line y=182 | — | `N sectors left for rover · M for drone` |
> | New line y=192 | — | `Next discovery in N sectors`, or `Maximum discovery` at tier 3 |
>
> Paths: `client/PlanetaryControllerScreen.java`, `assets/astral_industries/lang/{en_us,pt_br}.json`. IDs untouched; no save impact (the values are derived on the client from the synced sector count).

- Coverage and discovery goals are now shown per mission instead of only as a generic hint.
- The maths lives in `PlanetState.coverageRemaining` / `PlanetState.discoveryRemaining`, so the screen and the tests share one source.
- Validation: `runGameTestServer` 53/53 with new assertions for coverage/discovery at 3, 4, 8 and 12 sectors. `build --offline` successful. **Not yet captured in game** — the layout still needs a real screenshot check.

### Aerospace Forge (next build)

> **Graphic change — patch notes.** New block `aerospace_forge` (Aerospace Forge / Forja Aeroespacial). It uses **placeholder textures and models copied from the Alloy Smelter** (`block/alloy_smelter`, `block/alloy_smelter_on`) until art is approved. No new PNG was added. Not yet captured in game.

- New machine dedicated to aerospace steel: two inputs (iron ingot, coal) and one output, 40 FE/t, 160 ticks (shares the alloy smelter's FE/t config for now).
- New recipe type `astral_industries:forging` (separate from alloying, so the alloy smelter keeps its steel slot).
- Build recipe: 6 iron ingots + 1 copper ingot + 1 furnace (vanilla materials only, so the forge is available early).
- Aerospace steel is no longer hand-crafted: the forge makes it. The industrial press keeps making aerospace plates from steel.
- The hand craft of aerospace plate was removed; the industrial press is now the only source of aerospace plates (steel → plate).
- The industrial press recipe no longer needs a basic circuit or industrial frame: `iron / piston / aerospace steel / diamond` in a `P I P / S D S / P I P` pattern. This breaks the plate → press → circuit → plate loop without changing any other recipe.
- Validation: `runGameTestServer` 53/53 (new `forging_steel`). `build --offline` successful. Not validated in game.

### Lunar ilmenite replaces lunar iron (next build)

> **Graphic change — patch notes.** New block and items use **placeholder textures** that reuse existing assets until art is approved (see `docs/release/vo-lote-a/previews/`): `lunar_ilmenite_ore` shows the `lunar_iron_ore` texture; `raw_ilmenite` reuses the vanilla raw iron sprite; `ilmenite_ingot` reuses the vanilla iron ingot sprite; `ilmenite_alloy_plate` reuses the structural alloy plate sprite. No new PNG was added to the build. Not yet captured in game.

- Moon generation: `lunar_ilmenite_ore` replaces `lunar_iron_ore` in the Moon biome (diamond tier, drops raw ilmenite). The old `lunar_iron_ore` block stays registered so existing saves keep working, but it is no longer generated.
- New chain: raw ilmenite smelts into an ilmenite ingot; the industrial press turns one ingot into one ilmenite alloy plate (1 → 1, the press's single-ingredient recipe). The hand craft was removed.
- Base machines: the alloy smelter and industrial press now craft with iron ingots instead of aerospace plates, removing the circular start-up dependency. The aerospace steel and plate hand crafts remain until a machine produces steel.
- Rocket assembly: T2, T3, T4 and T6 use ilmenite alloy plates in the plate slot (T5 uses one). T1 and cargo rockets keep iron-based plates.
- Validation: `runGameTestServer` 52/52 (ore tier and T2 plate requirement asserted). `build --offline` successful. Not validated in game.

### Satellite coverage rework (mechanics, next build)

> **Graphic change — patch notes.** Planetary Controller: the survey bar goes from 4 to 12 segments (`screen.astral_industries.planetary_mapped` now reads the true percentage of 12 sectors), and the planet portrait shows 4 marks, each lit by 3 mapped sectors. No textures or models changed. Save impact: existing planets migrate automatically (4-sector legacy value × 3); no IDs changed. Not yet captured in game.

- Each orbital satellite now maps **3 of 12 sectors** per planet (4 satellites complete a planet). Rovers still map their payload tier in sectors.
- Discovery tier is proportional: `sectors × 3 / 12`, capped at 3 (one tier per 4 sectors). A single T3 satellite no longer grants the full drone reward.
- Coverage gates: rover needs 3 mapped sectors (the lunar recon satellite still unlocks the Moon rover); drone needs 4. Blocked missions show "Map more sectors: rover needs 3, drone needs 4" (new status `COVERAGE_REQUIRED`, replacing `SATELLITE_REQUIRED`).
- Validation: `runGameTestServer` 52/52, including a legacy planet migration assertion (4-sector save → 6 of 12). `build --offline` successful. Not validated in game.

### Megastructure snapshot on the star map (A06 inc. 3 / AS-07) — next build, not in the published jar

> **Graphic change — patch notes.** The flight map gains one muted line (`Dyson X/6 - Ring Y/50`). No textures changed. Layout was iterated twice with in-game checks: y=218 would be clipped by the 222 px panel, y=196 ran under the launch button, and the line now sits in the free right column at y=172.

- The map now carries a compact, server-authoritative megastructure snapshot: completed Dyson sectors and active accretion-ring pairs. Values travel in the existing flight-map menu data slots (same sync path as fuel/status), so no new network channel and no per-frame traffic; they refresh whenever the menu broadcasts.
- Values come from the saved data, so in-transit cargo never counts as installed.
- Evidence (`docs/release/a06-inc3/star-map-megastructures.png`): flight map opened from a deployed T1 rocket in the Overworld showing `Dyson 0/6 - Anel 0/50`, no overlap with the launch button.
- Validation: `build --offline` successful; `runGameTestServer` 52/52; capture above. First attempts failed because the fixture was built in the orbital station (no ground) — fixed by building the deck on solid stone in the Overworld.

### Accretion ring projection (A06 inc. 2) — next build, not in the published jar

> **Graphic change — patch notes.** The Interferometer screen gains one text line (remaining collectors/stabilizers and fuel, amber when a stabilizer is waiting for its collector); no textures changed. First layout attempt overlapped the orbit buttons and was moved to its own row (y=164) before shipping.

- Ring progress projection: remaining collectors, remaining stabilizers and remaining fuel (24 per collector, 32 per stabilizer), derived from installed pairs so in-transit cargo is not counted. The line turns amber while a delivered collector still waits for its stabilizer.
- Shared ring capacity was already authoritative (`claimWork` resets each tick and caps the sum of consumer work at the active pair count); this increment adds assertions around the projection and keeps that behaviour untouched.
- Evidence (`docs/release/a06-inc2/ring-projection.png`): empty ring shows 50/50 and 2,800 fuel, matching 50×24 + 50×32.
- Validation: `build --offline` successful; `runGameTestServer` 52/52 (new projection assertions in `black_hole_array`).

### Shared Dyson output and progress projection (A06 inc. 1) — next build, not in the published jar

> **Graphic change — patch notes.** The Dyson tab gains two text lines (remaining parts/fuel and the current bottleneck); no textures or layouts changed beyond those rows. No save-format change (the projection is computed from installed parts; the shared budget is in-memory per tick).

- **Fixed a real A06 defect**: every Dyson receiver was granted `min(generation, capacity)` per tick, so N receivers multiplied the sphere output. Output is now one authoritative per-tick budget (`DysonArray.drawSolar`): receivers draw from the same pool and the sum of draws never exceeds the sphere's generation. Behaviour with a single receiver is unchanged.
- **Progress projection** in the Dyson tab: remaining parts and remaining fuel to finish the sphere, plus a bottleneck line ("Next: collectors before segments") when a sector still needs collectors. Values are derived from installed parts, so in-transit shipments are not counted as installed.
- Evidence (`docs/release/a06-inc1/dyson-projection.png`): empty sphere shows 24 parts / 408 fuel (12 collectors × 14 + 12 segments × 20) and the collectors-first bottleneck.
- Validation: `build --offline` successful; `runGameTestServer` 52/52 (new assertions: first receiver takes the full output, second receiver in the same tick gets 0, fresh budget next tick, and the remainder is capped).

### Orbital observatory (A05 inc. 4 / AS-08) — next build, not in the published jar

> **Graphic change — patch notes.** New block `astral_industries:orbital_observatory` (placeholder iron-block model/texture until the VO art gate) with blockstate, block model and item definition. No existing assets changed. Also includes the missing `OrbitalStation.preparePlanetary(level, layout)` overload that A03 inc. 4 needed (it had stayed out of that commit, leaving HEAD without the variant `PlanetaryStations` calls).

- The Orbital Observatory is the AS-08 orbital variant: same observation sheet and radio-mode recording, but it can only be **placed in a station/orbit dimension** (rejected in the Overworld with a translated message, item not consumed). It has its own FE buffer and a cheaper scan cost (1,000 FE, halved to 500 with the Radio Array research).
- Evidence (`docs/release/a05-inc4/`): `orbital-placement-rejected-overworld.png` (placement refused in the Overworld), `orbital-observatory-screen.png` (sheet opened from the placed block at the orbital station), `orbital-scan-needs-energy.png` (scan refused with the FE message, no telescope needed).
- Validation: `build --offline` successful; `runGameTestServer` 52/52 (orbital charge + cheaper scan + existing research assertions); the three in-game captures above.

### Stellar research unlocks (A05 inc. 3 / §5 Stellar line) — next build, not in the published jar

> **Graphic change — patch notes.** The observation screen gains two research buttons and the screen height grows (196 → 224) to fit them; no textures changed. Saves gain a new `celestial_research` data file (per-player unlocks/spent); old saves simply start with no unlocks.

- New `CelestialResearchData`: per-player unlocks bought with stellar data (discoveries − spent, recomputed server-side). Two Stellar-line unlocks: **Radio Array** (3 data — radio scans cost 2,000 instead of 4,000 FE) and **Deep Field** (6 data — telescope recording accepts bodies down to −0.10 elevation instead of above-horizon only). Purchases are server-validated and reject duplicates/insufficient balance without side effects.
- The observation screen shows the available stellar-data balance (synced in menu data slot 1) and disables research buttons that are owned or unaffordable.
- Evidence (`docs/release/a05-inc3/research-screen.png`): balance 1 from the persisted Moon discovery, both research buttons correctly disabled below cost, black hole still locked despite being above the horizon.
- Validation: `build --offline` successful; `runGameTestServer` 52/52 (purchase/insufficient/duplicate assertions added to `celestial_discovery`); in-game screen capture above.

### Radio observatory and stellar data (A05 inc. 2 / AS-08) — next build, not in the published jar

> **Graphic change — patch notes.** New block `astral_industries:radio_observatory` (placeholder copper-block model/texture until the VO art gate) with its item model definitions; no existing assets changed. The observation screen gains a stellar-data counter (discovery count, synced from the existing bitmask).

- The Radio Observatory is an FE-powered block (48,000 FE buffer, connects to the cable network like the mining drone). Opening it shows the same observation sheet in radio mode: recording spends 4,000 FE per scan on the server and waives the horizon requirement (signals), while the telescope mode keeps its horizon rule. Already-recorded and black-hole cases are rejected before any energy is spent.
- The screen now shows the player's stellar data total (one per recorded discovery), persisted from inc. 1 — the foundation for the research lines of §5 (unlocks land in a later increment).
- Validation: `build --offline` successful; `runGameTestServer` 52/52 (observatory charge/spend assertions added to `celestial_discovery`); in-game: block placed and GUI opened from it, stellar-data counter shows the inc. 1 Moon discovery persisted, item-model warnings resolved (0 in the client log). Block-face visual check from a submerged test angle was inconclusive — owner manual look recommended.

### Optical telescope and discovery recording (A05 inc. 1 / AS-08) — next build, not in the published jar

> **Graphic change — patch notes.** New item `astral_industries:optical_telescope` (shaped recipe: copper, amethyst shard, spyglass; placeholder model reusing the vanilla spyglass texture until the VO art gate) and a new observation screen (dark panel UI, no texture assets). No existing textures/models changed. Discovery state is new server-side SavedData (`celestial_discoveries`); removing the mod leaves saves readable (unknown data file ignored by vanilla).

- Using the telescope opens the celestial observation sheet: all 13 catalog bodies with type, parent, local elevation, angular size and rocket tier (where applicable), plus per-player discovery checkmarks synced from the server.
- Recording is server-authoritative: the server re-checks that the player holds the telescope, that the body is above the observer's horizon at the current epoch, and that it is not already recorded; the black hole stays locked until the Eventide arc (A07). Discoveries persist per player in `CelestialDiscoveryData`.
- Evidence (`docs/release/a05-inc1/`): `observation-screen.png` (sheet with body list and horizon data), `discovery-recorded-moon.png` ("Descoberta registrada: Lua" confirmation, checkmark on the Moon row, record button disabled).
- Validation: `build --offline` successful; `runGameTestServer` 52/51+1 (new `celestial_discovery` test: duplicate rejection, per-player isolation by construction, codec round trip); in-game record flow captured above with 0 errors in the log after the final build.

### Astral Sky in the Overworld with independent toggle (A04 inc. 4 / AS-02+08.2) — next build, not in the published jar

> **Graphic change — patch notes.** Before: the Overworld always used the vanilla sky. After: an opt-in client config (`astral_industries-client.toml`, defaults preserve current behavior) enables the celestial sky in the Overworld; with it off, or with the master toggle off, the vanilla sky renders unchanged everywhere (fallback). Implementation: the mod ships a byte-identical copy of the vanilla 26.1.2 `minecraft:overworld` dimension type plus the `neoforge:custom_skybox` attribute, so the custom renderer can engage in the Overworld; in-dimension behavior for custom dimensions already shipped in inc. 2 is unchanged except the toggles. Moon visual radius reduced 1.6 → 0.9 (≈26° → ≈15° diameter from Earth, stylized). No textures created; no save-format changes (dimension type content gains one attribute).

- New client config (`ClientSkyConfig`, registered only as CLIENT): `celestialSkyEnabled` (master, default true) and `overworldCelestialSky` (default false). The renderer returns false (vanilla fallback) when disabled or in the Overworld without its toggle; the star floor does not apply in the Overworld.
- Evidence (`docs/release/a04-inc4/`): `overworld-vanilla-default.png` (night, default config — vanilla sky, stars and clouds untouched), `overworld-celestial-on.png` (toggle on — custom starfield, phased Moon disc, catalog bodies; captured before the Moon radius tweak).
- Validation: `build --offline` successful; `runGameTestServer` 51/51 (dedicated-side run also proves the CLIENT config registration is server-safe); in-game captures above with 0 errors in the client log after the final build.

### Astral Sky stars, moon phases and observer profiles (A04 inc. 3 / AS-02/03) — next build, not in the published jar

> **Graphic change — patch notes.** Before (inc. 2): catalog discs only, no starfield, moons always fully lit. After: deterministic starfield (520 seeded stars, denser galactic band), stylized moon phases from Sun–body–observer geometry (dark disc offset by the unlit fraction), and per-observer atmosphere profiles (star attenuation/floor: Moon bright, Mars dim, Titan weakest). Earth visual radius reduced 5 → 2.5 so its disc from the Moon is proportionate. No new textures (vertex-color fans; final art gated by VO). No save changes.

- Evidence (`docs/release/a04-inc3/`): `mars-moon-phase.png` (Sun+halo, Earth, and the Moon with its dark phase offset, from Mars), `moon-stars-earth.png` (starfield over the Moon with Earth and its moon phase companion at the horizon).
- Validation: `build --offline` successful; `runGameTestServer` 51/51; in-game captures above with 0 errors in the log. Bring-up fixes along the way: `draw(firstVertex, vertexCount)` argument order, `POSITION`/`TRIANGLE_FAN` pipeline format, pre-written dynamic transforms, and star span aggregation bug.

### Astral Sky rendering for custom dimensions (A04 inc. 2 / AS-02/04/05) — next build, not in the published jar

> **Graphic change — patch notes.** Before: custom dimensions used the vanilla skybox only (synthetic sun/moon discs, no catalog bodies). After: client-side celestial renderer draws catalog bodies as flat stylized discs (placeholder art, final textures gated by VO) in the Moon, Mars, Europa, Titan, Triton, Proxima b and orbital-station dimension types via the `neoforge:custom_skybox` environment attribute. Overworld keeps the vanilla sky (fallback). No textures created or modified; no save-format changes (attribute is read-only presentation; removing it restores the previous sky).

- New `CelestialSkyRenderer` (client-only, registered through `RegisterCustomEnvironmentEffectRendererEvent`): per-frame geometry from the inc. 1 catalog — Sun with halo, ringed Saturn (ring disc), black hole (dark disc + orange annulus), planets/moons at catalog angular sizes, drawn with the vanilla `SKY` pipeline (`POSITION` triangle fans, per-body `DynamicTransforms` color). Epoch is the dimension's authoritative game time, so all clients agree without extra traffic.
- Dimension types gain `"neoforge:custom_skybox": "astral_industries:celestial"`; unknown/absent observer bodies fall back to the vanilla sky (`renderSky` returns false).
- Evidence (dev client, full-resolution captures in `docs/release/a04-inc2/`): `mars-sun-earth-moon.png` (Sun+halo on the horizon with blue Earth and Moon beside it, seen from Mars), `moon-earth-sun.png` (giant Earth at right, Sun+halo left, Mars on the halo, seen from the Moon), `europa-sky.png` (catalog bodies over Europa ice). Overworld daytime capture with the untouched vanilla sky also verified, 0 errors in the client log after the final build.
- Validation: `build --offline` successful; `runGameTestServer` 51/51 (server-side run confirms the client-only renderer classes never load on a dedicated server); in-game captures above.

### Astral Sky catalog and orbital model (A04 inc. 1 / AS-01+03) — next build, not in the published jar

> Data/model only: no textures, models, sounds or rendering changes in this increment, so there are no screenshots to take yet. Visual increments will ship with in-game prints per the owner's reminder.

- New shared celestial catalog (`CelestialCatalog`/`CelestialBody`): Sun, Earth, Moon, Mars, Jupiter, Europa, Saturn (ringed), Titan, Neptune, Triton (retrograde), Proxima Centauri + Proxima b, and the black hole — with stable ids, parentage, stylized orbit radii/periods/inclinations/phases, axial tilt and local day. Catalog validation rejects duplicate ids, missing parents, cycles and invalid values.
- Orbital model derives positions from the common world epoch (circular inclined orbits, parent-chain sums), apparent directions and angular radii per observer body (flight sites and their orbits map to the correct body). Local-horizon elevation accounts for the observer's rotating tilted spin axis; the test fixture confirms Earth rises above Mars' horizon within two local days.
- Validation: `build --offline` successful; `runGameTestServer` 51/51 (new `celestial_catalog` test: integrity, observer mapping, constant Moon distance, Sun direction coherence, Earth-from-Mars fixture, rejection of broken catalogs).

### Free-form station modules (A03 inc. 5 / TA-07) — next build, not in the published jar

- Station module kits now also work on **any iron block** at a commissioned station you own: the module footprint extends from the clicked mount along the direction you are facing. The three legacy mounts keep their original orientation and footprints, and the owner gate is unchanged (non-owners still get `station_module_not_owner`, kit not consumed).
- Validation: `build --offline` successful; `runGameTestServer` 50/50 (free-placement build + refiner position assertions in `station_layout_shifted`); both lang JSONs parsed. In-game free placement pending manual check.

### Per-player station slots (A03 inc. 4 / TA-07) — next build, not in the published jar

- **Earth station dock slots**: each pilot gets a station slot (slot 0 = legacy layout; further slots offset +64 blocks in X) assigned on first docking and persisted in `EarthStationRegistry`. First arrival without a registered pad now prepares the pilot's own layout; returning pilots keep using their registered pad.
- **Planetary stations per player**: station identity is now `(target, owner)`. The first station at a target keeps the legacy shared slot (keys without owner, same fixed position, readable from pre-existing saves); additional players dispatch their own station at their Earth-registry slot offset once commissioned. Flight gates and the flight map now evaluate the player's own station plus the commissioned legacy one, so existing worlds keep working unchanged.
- Validation: `build --offline` successful; `runGameTestServer` 49/49 (second-player dispatch/reservation/ownership and Earth slot assertions in `planetary_station_dispatch`, codec round trip with legacy key format); dev-client load of the QA world with 0 errors in the log. Two-player in-game arrival at separate slots still pending (single-player client).

### Orbital station layout parameterization (A03 inc. 3 / TA-07) — next build, not in the published jar

- Internal refactor with **no behavior change**: `OrbitalStation` positions are now derived from a `Layout(origin)` record; `DEFAULT` reproduces the legacy fixed station exactly (same dock, wing, habitat box, battery and module mounts — existing saves and landing code untouched). `StationModule` origins are now layout-relative, with legacy signatures delegating to `DEFAULT`. This is the foundation for per-player station slots in a later increment.
- Validation: `build --offline` successful; `runGameTestServer` 49/49 (layout assertions added to `planetary_station_structure`; rotating rocket timing flakes in unrelated tests passed on rerun).

### Earth station identity registry (A03 inc. 2 / TA-07) — next build, not in the published jar

- New server-side registry (`EarthStationRegistry`, SavedData `earth_station`) recording the Earth orbital station's owner and dock position. The first pilot to dock at the Earth station adopts it; legacy saves without the file simply start unowned (no migration, no structure changes — the station stays at its legacy fixed position for now). Per-player station positions remain a later A03 step.
- Validation: `build --offline` successful; `runGameTestServer` 49/49 (adoption assertions in `planetary_station_dispatch`).

### Planetary station module ownership (A03 inc. 1 / TA-07) — next build, not in the published jar

- Only the player who dispatched a planetary station kit (`Station.sender`, already persisted) may install station modules on it. Other players now get "station_module_not_owner" (EN-US/PT-BR) and the kit is not consumed. The dispatch/reservation flow is unchanged; single-station-per-target behavior is unchanged (multiple stations per target remain a later A03 step).
- Validation: `build --offline` successful; `runGameTestServer` 49/49 (owner-gate assertions added to `planetary_station_dispatch`; timing flakes in unrelated rocket tests passed on rerun); both lang JSONs parsed. In-game two-player check pending.

### Local mining drone territorial protection (A02 remaining / TA-06) — next build, not in the published jar

- **Ownership**: the local mining drone now records the player who placed it (persisted `owner` UUID). Only the owner can open its inventory or install mining modules; others get "Only the drone owner can do that." (EN-US/PT-BR). Pre-existing drones without an owner are adopted by the first player who uses them — no save migration needed, no IDs changed.
- **Checks before searching**: the drone now verifies stored energy, installed module tier for the dimension and output space *before* scanning for ore (previously the scan ran first). No ore search happens while unpowered, under-modulled or with a full output.
- **Territorial split between drones**: when scanning, a drone ignores ore that is closer (Chebyshev distance) to another mining drone than to itself, so neighbouring drones do not fight over the same vein.
- Validation: `compileJava` and `build --offline` successful; `runGameTestServer` 49/49 (new `mining_drone_territory` test for owner adoption, outsider block and save round trip; one `rocket_boarding` timing flake on the first run, passed on rerun); both lang JSONs parsed. In-game manual check of the owner gate still pending.

### Logistics baseline (A02 inc. 2)

- New doc `docs/design/A02_LOGISTICS_BASELINE.md`: single mission engines reused per destination (no duplicate classes), idempotency guards, claim rules without silent loss, restart recovery, costs/durations now in config, and the 6-item backlog (permanent routes, minimum stocks, Dyson/ring batch delivery, `Part` fuel/duration to config, territorial protection, dedicated MSPT).

- New GameTest `logistics_idempotency`: a concurrent second dispatch for the same destination/player while a satellite mission is in flight is rejected; the rejected payload count and rocket fuel are untouched and only one mission is in flight. No production-code change — existing `putIfAbsent`/BUSY guards verified.

- New GameTests: `mining_tiers` (10 exclusive ores × wood/stone/copper/iron/gold/diamond/netherite, secondary deposits, Fortune/Silk Touch interactions, explosion immunity, Overworld non-regression), `energy_distribution` (conservation, fairness, persisted cursor, bounded searches), `energy_scale` (90 machines/120 ticks, bounded searches, MSPT recorded).
- Updated: `DarkEnergyProgressionGameTest` (Proxima ore now netherite-gated), `TitanProgressionGameTest` (diamond/netherite tag assertions).
- Suite: **46/46 GameTests passing**; manual client checks (mining-tier matrix, config generation, isolated scale profile) executed in the dev client/QA world.

### Documentation

- Consolidated the eight official design documents under `docs/design/` (master roadmap A00–A10 with PE between A06/A07 and VO between A09/A10, PE-00/01 anticipated into A00/A01), project context in `AGENTS.md`, energy ledger (`A01_INDUSTRIAL_LEDGER.md`) and implementation status.
- No block/item IDs changed; existing saves keep working (tier tags/rules apply to already-placed blocks).

### Pending owner decisions

- TA-03 rebalance values (generation scale, press proposal) — ledger lists hypotheses, none applied.
- Fine-grained MSPT benchmark on a dedicated server (`perf` requires owners-level permission).
- Per-batch visual approvals starting at VO-02.
