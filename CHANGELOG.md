# Changelog — Astral Industries

All notable changes are documented here. Format based on "Keep a Changelog"; versions follow the mod version folder (`Astral-Industries-0.9.0-alpha.25`).

## [Unreleased]

### [0.9.0-beta.6] - Precision & Stability

#### Fluid handling and recipe visibility
- Added direct bucket refueling to the Launch Fuel Module, with sided capability validation, fluid conservation and rejection of invalid transfers.
- Improved client-side fluid pipe prediction at the Launch Fuel Module, preserving authoritative server routing and the deck-facing connection restriction.
- JEI now displays five existing industrial fluid processes across the refinery and alloy smelter, with their actual volumes and additives. The Titan-only polymer process is marked accordingly.
- Added localized stored-energy and fluid-capacity tooltips to batteries and tanks.

#### Audio and industrial polish
- Aligned external rocket motor selection and attenuation to a 24-block spherical range. Cockpit propulsion and all 17 approved sound assets are unchanged.
- Orbital receivers now emit their operating cue only while collecting; ordinary buffer distribution stays silent.
- Refueling cues now cover successful manual, orbital and cryogenic transfer paths, with a shared per-position cooldown to prevent repeated cues.
- Corrected interaction between vertically adjacent Europa airlock pieces of different roles, retaining the generated two-part doors and flood-lock rules.

#### Performance and lifecycle
- Removed the idle fluid tank ticker; visual refreshes are scheduled after committed changes and on load or placement.
- Reduced Eventide wave mesh allocations while preserving vertex geometry, transparency, immersion, damage and shelter protection.
- Bound the Europa laboratory generation cache and clear it when the server stops.
- Reduced A.R.I.S. local dock lookup and sided capability wrapper allocation; streamlined opaque machine GUI line rendering and Field Manual layout caching.

#### Validation and scope
- 157 required GameTests passed. Native targeted JEI, Oritech and Pipez checks passed, including full-bucket conservation and visual prediction.
- Tier VI completed a native Earth–Proxima b–Earth round trip from its valid 1×1 platform, with correct fuel, full health, continuous propulsion and no residual loops. External observer range was checked at 18 and 29.7 blocks.
- Native Eventide exposure and dry-shelter checks preserved existing impact damage, immersion and particle cleanup.
- Existing recipes, progression, world generation, ownership rules, approved art and audio assets remain intact. This is a focused maintenance release, not a claim of full modpack or statistically measured FPS/MSPT certification.

### [0.9.0-beta.5] - Industrial Soundscapes & Fluid Refinements

#### Industrial soundscapes
- Added 12 distinct machine sound identities and 17 new OGG sound assets, with localized subtitles.
- Machine sounds are emitted only while the corresponding machine is working; idle machinery stays quiet.
- Refueling, rocket ignition, ascent and descent now have dedicated audible cues. Continuous propulsion follows the active flight phase and fades or stops when the phase ends. Crewed landings have a touchdown cue; cargo return does not use that cue.

#### Fluid handling and industrial interfaces
- Improved client-side pipe placement prediction for known local connections while preserving authoritative server routing and directed flow.
- Dark-energy receiver progress now follows the configured work duration and stays within the valid display range.
- Fluid tanks skip redundant idle visual refresh work and update after actual fluid changes or reload.
- Compatible fluid-handling machines now support full-bucket interactions with conservation and rejection of invalid exchanges. Industrial fuel recipes preserve their empty bucket remainders.
- Added Aerospace Forge recipe visibility to JEI, including synchronized recipes and its crafting station.

#### Validation
- 155 required automated GameTests passed.
- All nine rocket profiles were exercised in native gameplay: six crewed tiers and three cargo variants. Flight-phase sound events, loop lifetime and shutdown were checked. Cargo missions were dispatched and the rockets returned to their decks.
- Native targeted Oritech, Pipez and JEI compatibility checks passed; no complete modpack regression claim is made.
- Existing progression and published worlds remain unchanged.

### [0.9.0-beta.4] - Field Manual & Fluid Compatibility

#### Field Manual, catalog and localization
- Added Optical Telescope to the Navigation Data and Charts page, including its existing recipe.
- Restored Lunar Ilmenite Ore to the Astral creative catalog; verified visibility in JEI.
- Improved Brazilian Portuguese translations for Black Hole Cargo, containment components and related laboratory text.

#### Industrial logistics
- Astral fluid tanks now recognize standard compatible filled fluid buckets and compatible foreign bucket items, while preserving full-bucket volume conservation and failure rejection.
- Tested water, lava and Oritech diesel in Survival and real Pipez fluid transfer. Entity-bearing buckets and arbitrary partial containers are excluded.

#### Eventide
- Removed duplicate client immersion/shelter checks and unnecessary shelter checks on ticks with no live particles or emission. Existing gameplay, visual protection and immediate particle cleanup remain intact.

#### Validation
- 155 GameTests, native Eventide and focused Oritech/Pipez/JEI client checks passed. Archived fullpack boot/recipe load and inventory conservation confirmed; complete fullpack regression not repeated.

### [0.9.0-beta.3] - Planetary Field Repairs

The second field-feedback update focuses on rendering compatibility, industrial fluid handling, flight presentation and planetary exploration quality of life. The existing space progression and previously approved skies remain intact.

#### Fauna rendering
- Fixed incomplete custom creature models in the tested ModernFix integration. Astral now isolates its procedurally shaped model cubes before modifying their geometry, rather than mutating shared cached cubes. ModernFix remains enabled; creature artwork is unchanged.
- Reviewed all 14 custom fauna targets in the actual integration profile, including the Lunar Alien, Basalt Grazer, Icebreaker, Amber Floater, Ice Warden, Prismatic Grazer and Void Guardian. A.R.I.S. also passed a separate native render check.

#### Industrial logistics
- Added 1,000 mB buckets for crude petroleum, refined oil, rocket fuel and cryogenic fuel, with distinct inventory icons and English and Brazilian Portuguese names.
- Fill and empty these buckets through compatible fluid tanks. Incompatible fluids and partial bucket transactions are rejected without consuming the bucket or fluid. Existing canisters and the industrial extraction chain remain intact.
- Fluid pipes now select an unambiguous connected outlet on ordinary placement and can turn a previously dangling input into a connected corner. Horizontal and vertical connections preserve directed flow and valid existing pipe settings. Manual rotation remains available; this is not an unrestricted bidirectional network.

#### Visual and flight refinements
- Removed overlapping surfaces from the launch pad guide and edge models and the Titan Survey Sample Case to reduce z-fighting.
- Improved the Europa approach lamp model with a rear mounting contact and supports for its generated pillar placement.
- During a successfully applied external cinematic camera, the first-person hand and normal gameplay HUD are hidden for launch and descent. The Astral flight overlay remains visible, and the ordinary HUD returns after flight. Camera collision fallback and the existing scene-skip control remain intact.
- Dry, protected Eventide camera positions no longer receive the local wave mesh, immersion tint or residual wave spray while the wave overlaps the shelter. Exposed players still experience the wave and its existing impact damage. Wave timing, dimensions, movement and authoritative shelter rules remain unchanged.

#### Exploration and rewards
- Improved supplies in the small repeatable Mars survey shelters, both Europa Ice Mine chests, and the Proxima b monolith chests. A monolith chest now guarantees one Proxima Crystal while retaining its existing randomized material pool. The four-fragment Eventide authorization gate is unchanged.
- Reduced Mars survey shelter candidates to one per four regions and halved the candidate density of Europa's mines, stations and survey markers. Geological seams, major structures, laboratory and observatory selection rules, and existing terrain remain intact. The new placement rules apply to future generated chunks.
- The major Mars canyon, excavation and underground structures, Europa laboratory and observatory rewards, and Proxima b mountain laboratory and vault loot were not changed.

#### Validation
- 155 required GameTests passed, including four industrial bucket types, directed corner and vertical transfers, deterministic Mars shelter selection and Europa population checks.
- Integration profile: 198 JARs including the QA harness (196 third-party mods, Astral and the harness), 19,696 loaded recipes and 21/21 KubeJS scripts without errors. All 14 fauna targets were inspected in-game. The configured shader file was unavailable, so Iris ran without an active shader pack.
- Native Minecraft: seven real Survival bucket interactions checked conservation and rejection cases; a real pipe placement turned an input and connected the vertical outlet. The T1 Earth–Moon–Earth flight completed with fuel 16 → 8 → 0; the external camera hid the gameplay HUD and restored it after landing. The player took ordinary hostile mob damage while on the Moon.
- Controlled native tests checked two wave scenarios (exposed impact and dry shelter), 80 actual loot-table chest samples with no reroll, launch pad configurations from 1×1 to 5×5, and A.R.I.S. rendering.
- No existing crafting recipe was changed or added in this update. The non-fauna integration flows were tested natively, not repeated across the entire modpack. Full organic progression, active shader packs, simultaneous dedicated multiplayer and a dedicated old-save migration comparison remain wider Beta validation work.
- Back up your worlds before updating. Use matching mod versions on clients and servers.

[Full release notes and in-game gallery](docs/release/beta.3/RELEASE_NOTES.md).

### [0.9.0-beta.2] - First Field Feedback

The first player-driven Beta maintenance update focuses on clearer navigation, item identity, the creative and JEI catalogs, and the Overworld sky. Existing progression, recipes, armor protection and astronomical event scheduling remain intact.

#### Field Manual
- Click a reference-item icon directly to open its recipe. The Guide button returns to the same page and scroll position; items without a referenced recipe display an explanatory card.
- The Rockets chapter now explicitly explains how to craft and power a Radio Observatory MK I, export Navigation Data to your inventory, craft a chart, and use it at Mission Control.
- The tutorial explains the preceding destination requirement and observatory upgrades through MK VI, including the required upgrade materials. An Orbital Observatory is a later alternative, not a requirement for the first flight.
- Removed the fixed Beta 01 header and shortened the reference-click hint. English and Brazilian Portuguese are supported.

#### Catalog and item visuals
- Fixed missing item/block translations for the Orbital Observatory and Mine Tower Brace.
- The creative tab and JEI now share one visibility policy for 145 scenery/structure items. Their registrations, world generation and drops are unchanged. Both Radio and Orbital Observatories are present in the creative tab, and all 124 distinct Astral recipe outputs remain accessible.
- Six Navigation Data items have distinct original 32-pixel icons with destination-specific colors and symbols: Moon, Mars, Europa, Titan, Triton and Proxima b.
- The Thermal, Pressurized Thermal and Reinforced Pressure Chestplates have distinct icons and silhouettes. The original Pressure Chestplate and all armor attributes/protection rules remain unchanged.

#### Overworld sky
- Reduced the apparent Sun sprite diameter by 50% and increased the Moon's by 50%. Solar eclipse silhouette, crossing path and corona match the new Sun scale; the lunar eclipse uses the enlarged Moon.
- Distant planets and the black hole follow the same daily longitude rotation as the star atlas, with continuous motion and existing catalog positions and relative scales preserved. Other dimensions, time progression, and the event calendar are unchanged.

#### Validation
- 153 required GameTests passed, including direct recipe lookup, preserved recipe references, shared catalog visibility and cyclic starfield rotation.
- The exact candidate was exercised in native Minecraft with JEI: 145 scenery items absent from both catalogs, 205 items in the Astral creative tab, all 124 distinct recipe outputs present, and actual left-click recipe navigation in the manual. Real fixed-clock captures verify the Sun, Moon, both eclipses and distant celestial motion.
- Integration smoke: 199 JARs including the QA harness, 19,774 loaded recipes (137 Astral), 220 recipe-matching checks with zero collisions, and 21/21 KubeJS server scripts with zero errors. Reopening an older QA save preserved one manual and the same A.R.I.S. MK V logical identity. The English manual and direct recipe navigation worked; 145 scenery items stayed hidden and all 124 recipe outputs were present in both creative and JEI catalogs. Existing external texture/model warnings remain outside this maintenance scope.
- QA used isolated saves and explicit setup fixtures. Full organic Survival progression, simultaneous dedicated multiplayer and comparative performance benchmarks remain broader Beta work.
- Back up your worlds before updating, and keep the same mod version on servers and clients.


[Full release notes and in-game gallery](docs/release/beta.2/RELEASE_NOTES.md).

### [0.9.0-beta.1] - The Astral Field Manual

The first Beta milestone introduces a native in-game guide to Astral Industries, from your first industrial machine to A.R.I.S. MK V. The existing space exploration and industrial progression remain unchanged.

#### The Field Manual
- 31 pages across six chapters, available in English and Brazilian Portuguese.
- Learn the first machines and power networks, fuel and rockets, planetary exploration and survival, orbital logistics and remote mining, Dyson engineering and dark energy, and Eventide and A.R.I.S. development.
- A custom notebook interface with a searchable chapter index, page navigation, scrollable content and item icons.
- 98 reference recipes based on Astral's own recipe data. These are reference diagrams, not a live modpack recipe viewer; consult your recipe book or JEI for changes made by datapacks or other mods.
- No GuideME or Patchouli dependency. The manual is optional and does not gate progression.

#### Obtaining the manual
- New players and existing players receiving it for the first time are granted a copy. Respawning without a manual requests another copy.
- Inventory and offhand checks prevent extra grants while a manual is already carried. If inventory space is unavailable, the grant waits rather than dropping or replacing items.
- Craft a replacement with one book, one copper ingot and one paper. The paper distinguishes this recipe from the Irons Jewelry guide in the tested integration profile.

#### Validation
- 153 required GameTests passed, including grant, respawn request, duplicate prevention, full-inventory retry and recipe checks.
- The exact candidate was exercised in real Minecraft in both languages, including old-save migration, manual navigation and actual Survival crafting with all three ingredients consumed.
- Integration smoke: 199 JARs including the QA harness, 19,774 loaded recipes, 137 Astral recipes and 220 recipe-matching checks with zero collisions. Both guide-book recipes resolved independently, and 21/21 KubeJS server scripts loaded without errors.
- The fullpack matcher verified the replacement recipe; actual crafting-table extraction was verified natively. Organic progression from a fresh world through MK V, simultaneous dedicated multiplayer, and performance benchmarking remain Beta validation work.
- Back up your worlds before updating, and use matching client/server versions.


[Full release notes and in-game gallery](docs/release/beta.1/RELEASE_NOTES.md).

### [0.9.0-alpha.38] - Celestial Phenomena

Look up. The final Alpha feature milestone brings rare celestial events to the Overworld, improves landing resilience on Eventide, and protects the stored energy in A.R.I.S. stations. The next phase focuses on Beta refinement and player feedback.

#### Astronomical events - the Overworld

- Experience a solar eclipse with a circular Sun, a gradually advancing lunar silhouette, a bright corona at totality and temporary visual dimming. The same Sun is rendered before, during and after the event.
- Watch a full Moon take on a copper-red tint during a lunar eclipse, then gradually return to its normal appearance.
- Look for luminous moving meteor trails against the night sky and Milky Way.
- Events follow a persistent server-owned calendar tied to the existing world clock: solar and lunar eclipses recur on their respective new/full-moon phases in a sixteen-day cycle, and meteor showers occur on eligible nights in a four-day cycle.
- The observatory catalog forecasts the next event or the time remaining during an active event. The event display supports English and Brazilian Portuguese and does not require additional energy or a new research resource.
- A client-side option can disable astronomical event effects. These three events are cosmetic: they do not damage players or infrastructure, modify fuel or energy production, alter gameplay lighting/spawn rules, change the world clock, or gate progression. They are limited to the Overworld; Eventide waves and the established planetary skies remain independent.

#### Eventide - resilient landings

- A valid explicit or player-registered landing deck is now honored. Otherwise the existing natural or legacy landing site is preserved whenever it remains safe and unobstructed.
- If the usual site is obstructed or occupied by another visible vehicle, the flight can select a nearby valid three-by-three surface using a bounded search. It does not destroy or generate a replacement platform.
- If no safe arrival is available at preflight, the mission is refused without debiting fuel. The native landing checks run again during the flight; standard Tier 6 round-trip reserve and return mechanics are unchanged.

#### A.R.I.S. station charge preservation

- Breaking and replacing an Assembly Station or Rest Station now preserves its stored FE in the dropped block item, up to its existing capacity (2,000,000 FE and 8,000,000 FE respectively). A charged item displays its stored FE in the tooltip.
- Only the energy component is portable. Station ownership, inventories, reconstruction/upgrade jobs, and home/operation state do not move inside the item; normal material drops and recovery rules are unchanged. Existing items without stored charge remain empty.
- Fixed a missing particle texture alias on the open Europa airlock door without changing its visual faces.

#### Validation and known limits

- Official build: 152 required GameTests passed. Real isolated Minecraft tests covered all three astronomical effects, save re-opening, the observatory forecast, the client visual toggle, and a Tier 6 Earth-Eventide-Earth round trip with an obstructed original berth (80 to 40 to 0 cryogenic fuel, full health).
- Both A.R.I.S. stations retained their exact charge through two real Survival break-and-replace cycles. Material drops did not duplicate; automated tests covered charge clamping, old items, zero charge, stack splitting and distinct charge values.
- Integration smoke: 199 JARs including the QA harness, 19,773 loaded recipes, 136 Astral recipes, 219 matching checks without collisions, and 21/21 KubeJS server scripts loaded without errors. Existing A.R.I.S. MK V identity, Resource module, personality and expedition progress were preserved. Solar activation and restoration were also observed.
- The integration profile includes Sodium, Jade and Lootr; shaders were disabled for the smoke test. External texture sizes lower the fullpack mipmap level; Astral alone retains level 4.
- Individual QA scenarios use disposable saves and explicit setup fixtures. This is not a claim of uninterrupted fresh-world Survival, simultaneous multi-client dedicated-server testing, or a comparative performance benchmark. The Alpha feature scope is approved for closure; wider astronomical events and remaining refinement/compatibility work are deferred to Beta or later decisions. The next planned Beta milestone is the in-game field manual.
- Back up your worlds before updating and keep the same version installed on clients and servers.

[Full release notes and in-game gallery](docs/release/alpha.38/RELEASE_NOTES.md).

### [0.9.0-alpha.37] - Beyond the Event Horizon

## Eventide — Beyond the Event Horizon

- A new Tier 6 destination unlocked through the Proxima b expedition, with an exclusive cinematic approach, crossing and emergence sequence.
- A dark ocean world with rocky landing islets, walkable shallows, deeper regions and local abyssal zones. A dominant black hole and its amber accretion disk frame the horizon.
- Colossal waves approximately 40–60 blocks tall recur every 3,600 ticks, traveling at approximately six blocks per second. A distant low sound warns players before approaching waves become visible. Waves damage and push exposed players without destroying placed blocks; exposure can deal periodic damage, while properly enclosed dry shelters provide protection. Deep diving avoids the initial impact but does not prevent exposure damage.
- Five distinct abandoned facilities: Research Center, Industrial Platform, Submerged Station, Shipwreck and Remote Archive. Investigate their terminals, recover the five unique components, and return to Earth. Each facility includes a small decorative potted sunflower.
- Post-expedition remote survey and mining: MK III satellites, rovers and drones discover and exploit finite sectors of abyssal minerals and gravitational crystals. Fully depleted campaigns can be renewed by consuming another eligible satellite, not by a free reserve reset. New resources provide alternative structural-alloy and advanced-circuit production recipes.

## A.R.I.S. — a personal industrial companion

- Assemble one personal A.R.I.S. on Earth using the five recovered components. Ownership and logical identity are persistent; invalid, foreign or duplicate assembly attempts do not consume resources.
- Original robotic model, animation, companion and standby modes, local controls, technical status and configurable personality with optional context-aware dialogue in English and Brazilian Portuguese. No external AI service is required.
- Battery capacities increase from 100,000 FE in MK I to 300,000 FE in MK V. Active operation consumes energy, standby conserves it, and a low-charge warning gives time to recharge.
- A dedicated Rest Station supports charging, nearby low-battery return, emergency rescue and reconstruction after confirmed destruction. Rescue costs 500,000 FE; reconstruction costs 4,000,000 FE plus advanced industrial components. Both preserve the logical companion identity; stale physical entities are rejected.
- Upgrade the same unit through MK II, III, IV and V at the Assembly Station with tier-specific resources and expedition records. Existing modules, configuration and identity persist.

## Modular automation

- **MK I (2 slots):** Fuel Management and Flight Optimization for authorized cargo operations. Cargo dispatch savings scale from up to 30% at MK I to 50% at MK V; crewed flight costs are unchanged.
- **MK II (3 slots):** Agricultural Management operates a configured 9 × 9 plot, harvests mature crops, uses real seeds to replant, and stores the output. It pauses for missing inputs, storage or energy.
- **MK III (4 slots):** Mission Control schedules authorized cargo missions at configurable intervals; eligibility, fuel and energy are rechecked at dispatch. Cancelling a pending schedule does not debit resources.
- **MK IV (5 slots):** Industrial Management supervises supported native machines, including genuine pause/resume of production without discarding inputs or progress.
- **MK V (7 slots):** Energy Management and Resource Management introduce priority-aware native machine energy distribution, configurable stock thresholds, and authorized transfers through dedicated storage. Optional sided item automation is off by default; when enabled, supply input and product output are kept separate. Tested with Pipez in the integration profile.
- The new assembly, rest, control, agricultural, mission, industrial, energy and resource interfaces provide status, costs and feedback in both supported languages.

## Integrity, compatibility and technical changes

- Includes the Alpha 36.3 maintenance fixes: deployed-rocket hopper protection, mining/drone and battery persistence, habitat sealing, gravity and rendering improvements.
- Upgrading an energy battery to a dark energy battery now retains its stored FE rather than silently discarding the charge.
- Corrected missing particle texture aliases on seven door/hatch models, restored Eventide map portraits, and made A.R.I.S.'s displayed tier dynamic (including Jade).
- No mandatory dependency on Pipez, Jade or JEI; native systems work without them. The full integration profile contained 199 JARs including the QA harness, with overlapping space mods disabled.

## Validation and known limits

- The official build passed 149 GameTests. The final candidate was tested in real Minecraft, including the Tier 6 Earth–Eventide–Earth round trip (80 → 40 → 0 fuel, full health), exposed and sheltered wave behavior, the preserved five installations, A.R.I.S. identity and settings, finite mining campaigns, alternate recipes and real Pipez transfers.
- The integration profile loaded 19,773 recipes, including 136 Astral recipes. 219 recipe matching checks found no collisions; KubeJS's 21 server scripts loaded without errors. Earlier save copies preserved existing A.R.I.S. tiers, ownership, expedition records, inventory and battery state.
- QA used disposable saves and explicit setup fixtures for individual scenarios. This is not a claim of an uninterrupted fresh-world survival campaign or a simultaneous multi-client playtest. Full dedicated-server concurrency and comparative performance testing remain important future validation.
- External textures in the integration pack lower mipmap levels; Astral alone retains level 4. No requirement to install another space mod.
- This release concludes the Eventide and A.R.I.S. feature expansion, not every remaining roadmap gate. Combat, personal carrying inventory and external storage-system integration are not included; wider astronomical events and final roadmap acceptance are separate milestones.
- Back up worlds before updating. Match the mod version on clients and servers.

[Full release notes and in-game gallery](docs/release/alpha.37/RELEASE_NOTES.md)

### [0.9.0-alpha.36.3] - Celestial Odyssey: Integrity & Survival Hotfix

This focused maintenance update fixes verified inventory, mining, rendering, and survival issues without expanding the existing progression. Eventide and A.R.I.S. are not included.

## Inventory and logistics

- Deployed rockets and cargo vessels can no longer be collected by vanilla hoppers or hopper minecarts, preserving their fuel, cargo bay and route stock. Normal loose items remain collectible.
- Restored proper pickaxe drops for 24 recoverable blocks, including launch pads, local mining drones and observatories. Protected bunker loot rules remain unchanged.
- Breaking an upgraded local mining drone returns its installed upgrade tier and stored items without duplicating previous upgrades.
- Energy batteries and dark energy batteries now preserve their stored charge when broken and placed again.

## Mining and survival

- Lunar mining drones now recognize ilmenite and can work across adjacent loaded chunk boundaries without forcing chunk generation.
- Habitat pressure controllers now support sealed rooms when positioned in the floor or ceiling, while retaining the existing pressure volume limit and leak checks.
- Proxima b now uses a synchronized gravity attribute (30% of Earth's gravity), with consistent client/server jumping and proper removal of the modifier when leaving the planet.

## Rendering

- Corrected ten texture dimensions to support mipmap level 4 without changing their normalized UV layout.
- Fixed missing neighboring faces around the orbital observatory, antimatter synthesizer and orbital refiner. Their collision shapes remain unchanged.

## Validation

- All 122 required GameTests passed on the official build.
- Real survival tests confirmed the corrected drops, battery charge retention, habitat sealing, lunar mining, and hopper protection.
- Two crewed round trips (Moon and Mars) and four cargo missions completed with exact fuel costs. A copied Alpha 36.2 QA world retained cargo owners, fuel, cargo bays and route stock.
- Back up your worlds before updating, and use the same mod version on clients and servers.

[Full release notes](docs/release/alpha.36.3/RELEASE_NOTES.md)


### [0.9.0-alpha.36.2] - Celestial Odyssey: Progression Hotfix

A focused follow-up to Alpha 36.1, resolving a crafting conflict and improving access to pressure equipment without changing the established progression or armor specializations.

## Crafting and progression

- **Mission Control and Cargo Launch Control:** Both previously shared the same crafting arrangement, so the cargo console could take precedence and prevent Mission Control from being crafted. The original Mission Control recipe is unchanged. Cargo Launch Control now uses a distinct arrangement with exactly the same ingredients and cost.
- **Pressure Module:** A renewable crafting recipe now uses two Europa salts, one structural alloy plate and one advanced circuit. The guaranteed module in Europa observatory chests remains available. This gives explorers and multiplayer worlds an alternative to relying exclusively on one-time chest loot.
- Added recipe-book unlocks for Mission Control, Cargo Launch Control, the Pressure Module and the pressurized thermal chestplate.
- The thermal and reinforced pressure chestplates retain their existing attributes, specialized roles and conversion warning. This update does not change fluid capabilities: the existing pipe-based refinery and launch-fuel chain was verified working.

## Validation

- All 119 required GameTests passed on the official build, including the new crafting progression regression.
- Real survival crafting confirmed both control outputs, two crafted pressure modules, consumption of exactly one module in a pressurized thermal chestplate, and rejection of an incomplete module recipe.
- A copy of an older Alpha 36.1 QA world preserved existing crafted controls and pressure equipment, as well as its stored launch-fuel volume. Existing loot, worlds, sky rendering, flight mechanics and armor balance are unchanged.
- Back up your worlds before updating, and use the same mod version on clients and servers.

[Full release notes](docs/release/alpha.36.2/RELEASE_NOTES.md)


### [0.9.0-alpha.36.1] - Celestial Odyssey: Maintenance Update

This maintenance release follows Alpha 36 and resolves verified issues identified during a focused integrity, survival, progression and performance audit. It preserves the established visual identity, recipes and progression; Eventide and A.R.I.S. are not included in this release.

## Item recovery and cargo integrity

- Oxygenators and pressure controllers now drop their own block item when mined with the correct tool. Existing inventory recovery is retained; breaking a loaded oxygenator returns its stored items exactly once.
- Cargo rockets with nonempty route stock cannot be recovered into the player's inventory. Use Unstow in Cargo Launch Control (Retirar in Brazilian Portuguese) before recovering the vehicle. Ownership, remaining fuel, the cargo bay and stock handling are unchanged.

## Cryolite and exploration

- Cryolite ore now yields cryolite with an appropriate pickaxe, allowing the mined material to be used in the cryogenic analyzer. Silk Touch returns the ore block; Fortune does not increase this specialized mineral's one-item yield. Mining tool requirements are unchanged.

## Life support

- The existing oxygen HUD now estimates remaining time from the server's effective consumption rate, including suit protection, sprinting and Europa's environment. The reserve and actual consumption are unchanged. A pressurized habitat displays recharge status without a misleading depletion countdown.
- Oxygen canister and oxygenator refill messages reflect the estimated duration at the current consumption rate or active habitat protection.
- A sealed pressure controller now activates only when its stored energy meets the configured per-tick cost. Zero-cost operation is supported, and insufficient energy is rejected without losing the remaining charge.

## Orbital loading and armor guidance

- Earth orbital foundation checks no longer load orbital chunks before a habitat shipment is due. Real delivery still prepares the station and preserves ownership and existing progress.
- Existing pressurized thermal and reinforced pressure chestplates retain their recipes and armor attributes. New English and Brazilian Portuguese tooltips explain that the abyssal conversion trades thermal protection for reinforced pressure protection. Neither armor is changed into a universal upgrade.
- No new systems, planets, terrain, flight mechanics or visual redesigns are introduced by this maintenance release.

## Validation and compatibility

- Minecraft 26.1.2, NeoForge 26.1.2.130+, Java 25. Install the same mod version on client and server.
- All 118 required GameTests passed on the official build, including the extended cargo-stock recovery regression.
- The exact homologated development candidate was tested in a real Minecraft client: loaded machine recovery, cargo ownership and stock recovery, cryolite mining and analyzer use, oxygen consumption/time across seven scenarios, pressure-energy boundary checks and orbital foundation creation.
- A 199-JAR integration profile with Sodium, Jade, Lootr and JEI opened three older disposable QA worlds. Existing orbital station ownership, three expansion modules, four cargo vehicles and twelve observatories were retained. The older cargo save had empty route stock; nonempty stock persistence was covered by the save/load GameTest. Both tooltip languages, the oxygen HUD, the existing abyssal recipe and recovery of a loaded oxygenator were verified in the pack.
- The integration test used a profile without Sky Aesthetics and Stellaris, as in the final Alpha 36 visual validation. Old blocks belonging to removed mods may be replaced by Minecraft defaults. Back up your worlds and test an isolated copy before changing your modpack; Astral's migration checks do not guarantee preservation of third-party content removed from a save.

[Full release notes and in-game gallery](docs/release/alpha.36.1/RELEASE_NOTES.md)

### [0.9.0-alpha.36] - Celestial Odyssey

Look up before taking off. Alpha 36 gives Astral Industries a renewed visual identity, a more deliberate mission flow, cinematic journeys, modular orbital infrastructure, and distinctive skies from Earth to Proxima b. This is an alpha pre-release.

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

## Items, rockets and scientific instruments

- Redesigned 104 direct inventory and hotbar item icons with clearer silhouettes, material colors and more readable visual identities. Nine rocket inventory models now reflect the approved vehicle designs.
- Refined crewed and cargo rocket presentation, landing modules, launch platforms, and scientific equipment. Radio and orbital observatories are visually distinct across six tiers.
- Redesigned the Planetary Controller, dedicated Dyson and Black Hole controllers, Horizon Interferometer and Cargo Launch Control with purpose-specific diagrams and clearer status displays.

## Mission Control and launch safety

- Earth departures now use Mission Control beside the launch pad. The rocket must be deployed, the linked console and deck must be valid, and the route must satisfy the vehicle's tier and fuel requirements before launch.
- Tiers 1 and 2 require a 3x3 launch deck, Tiers 3 and 4 require 5x5, and Tier 5 requires 7x7. Missing deck tiles, disconnected consoles and invalid routes are rejected before fuel is spent.
- Outside Earth, right-click the landing module for emergency return; the linked Earth platform remains the return destination. English and Brazilian Portuguese tooltips describe the new flow without the old direct-launch instruction.
- Rocket fuel capacities, travel times and consumption remain tied to the established progression and actual flight.

## Cinematic spaceflight

- Introduced an integrated countdown, ignition, exterior launch camera following the actual vehicle, 3D space transit, module separation, approach and touchdown sequence.
- The flight camera avoids block intersection and returns control to the player after landing. Cinematics can be skipped without changing the underlying flight.
- During interplanetary loading, an Astral-themed route and destination screen replaces the generic loading presentation; the loading indicator corresponds to the real world transition. Ordinary world loading is unchanged.
- Moved the touchdown confirmation panel away from the top-center inspection overlay, leaving it, the oxygen HUD and normal player information readable.

## Orbital stations and cargo logistics

- Establish an Earth orbital station by delivering its foundation kit with a cargo rocket, then unlock crewed station travel. Access before successful foundation delivery is rejected without wasting fuel.
- Expand the station with storage, refueling and laboratory modules. Rounded architectural forms, visible solar panels and glazed passages distinguish the completed structure. Duplicate module installation is blocked.
- Three cargo vehicle classes have role-appropriate launch controls and route restrictions, including planetary, long-distance and dedicated black-hole deliveries. A mission cannot dispatch to a gated destination before the required discovery/visit.
- Existing satellite, rover, drone, Dyson and accretion-ring progress remains part of the established scientific and logistics loop.

## Earth and the six exploration worlds

- Overworld: a layered star field, a subtle Milky Way, round distant disks for Mars, Jupiter and Saturn, and a small black hole with a visible accretion ring. Normal daytime sky and weather behavior are retained; the night effect can be disabled in the client configuration.
- Moon: detailed blue Earth, an airless black sky and a distant star field with other bodies scaled to the observer's location.
- Mars: warm dusty daylight, a cool blue sunset halo, a gradual day/night transition, and a darker landscape under stars. Dust storms retain their atmosphere and dim the sky.
- Europa: a large Jupiter over the glacial landscape with cloud bands and its Great Red Spot moving across the sphere. Jupiter stays near its chosen sky position while the surface appearance rotates.
- Titan: a persistent amber haze and large ringed Saturn at appropriate apparent scale, with correct occlusion of more distant bodies.
- Triton: a cold, dark sky and detailed Neptune above the glacial highlands.
- Proxima b: a red-dwarf star near the horizon, violet twilight and a more prominent distant black hole. Inner-system planets appear much smaller; this world retains its own lighting behavior.
- Apparent sizes and environmental effects are artistically scaled to distinguish nearby and distant worlds rather than reproduce a literal astronomical simulation.

## Life support and multiplayer fixes

- Reworked the oxygen display into a compact, server-synchronized 12-segment HUD, with remaining time, low/critical color states and habitat-recharge indication. It does not appear in breathable Earth environments.
- Audited oxygen consumption and replenishment across the supported environments. Legitimate sources include oxygen canisters, a supplied oxygenator and pressurized habitats; ordinary clicks must not create oxygen.
- Fixed the server disconnect caused by accidental left-click attacks on Astral rocket entities. Crewed rockets, cargo vehicles and the landing module ignore invalid attacks while normal right-click interactions and the server's other entity protections remain intact.

## Compatibility and validation

- Minecraft 26.1.2 / NeoForge 26.1.2.130+ / Java 25.
- The official build passed all 118 required GameTests. All 8,019 internal JAR file entries match the approved development candidate except for its official version metadata.
- The integrated 201-JAR staging profile validated six actual planetary round trips, six powered observatory/chart tiers, 15 machine interfaces, the factory chain, four cargo missions, station foundation and three expansions, 104 item icons, and 84 oxygen checks across 12 dimensions.
- A dedicated server tested 40 accidental attack attempts across ten rocket/module variants without a player disconnect from those entities. The normal invalid-item-attack protection remained active.
- The final 199-JAR profile retained Sodium and Lootr, confirmed the restored Overworld sky, and repeated real Earth-Moon-Earth and Earth-Mars-Earth trips on the final approved candidate. Both ended with exact fuel use and full health on return. All six crewed rocket tooltips were checked in both supported languages. Natural lunar danger remains.
- Three audited older QA saves retained prior charts/visits, calibrated Dyson sectors, black-hole commissioning, mapped deposits, rover/satellite progress and inventory. Back up your worlds before upgrading an Alpha build.
- Compatibility note: the tested Sky Aesthetics version overrides Astral's Overworld sky when active. The final visual proof used the profile without Sky Aesthetics and its dependent Stellaris; no blanket compatibility patch or removal from personal saves was performed. Existing client profiles may retain overworldCelestialSky=false; for the new sky set celestialSkyEnabled and overworldCelestialSky to true in astral_industries-client.toml. Use a separate test profile when removing content mods.
- These are staged Survival, integration, multiplayer interaction and migration checks, not a complete organic campaign, comprehensive FPS benchmark or guarantee for every modpack combination.

## What comes next

- Eventide and A.R.I.S. remain planned for future Alpha milestones. This update completes the approved visual and interaction review without adding new destinations.

Full release notes and in-game gallery: [Alpha 36](docs/release/alpha.36/RELEASE_NOTES.md).



### [0.9.0-alpha.35] - Engines of Discovery

From your first steel plate to a fully calibrated Dyson megastructure, Alpha 35 makes industry, exploration and scientific progression feel like one connected journey.

---

## 🏭 Industrial Overhaul

- Redesigned the coal generator, aerospace forge, industrial press, smelter, oil pump and refinery with distinct faceted geometry, visible processing and functional animations.
- Machine activity follows actual processing: the press pauses with power loss, the generator flame follows combustion, and the pump arm follows extraction.
- Refineries display actual input and output fluid levels and fluid types.
- Energy cables and fluid pipes connect to their actual neighbors. Active energy paths glow cyan, while pipes display the transferred fluid's color; idle paths remain dark.
- Redesigned both tank tiers (16 and 32 buckets), both battery tiers (1 and 8 million FE), life-support equipment and advanced scientific machinery. External gauges reflect real stored resources and operational states.
- Fifteen machine interfaces now feature individual diagrams and layouts, synchronized progress, capacity, inventory and fluid/energy readings. Shift-click transfers remain functional.

## 🚀 Rocket Progression & Refueling

- Reduced repetitive material requirements for the first rocket while retaining its industrial prerequisites.
- Tier 2 requires more processed lunar materials, including ilmenite and lunar alloy plates, plus calibrated navigation. Each destination supports the next technological step.
- Rocket fuel transfers gradually through the fueling module at 250 mB per cycle. Start, pause and resume the process; removing the rocket interrupts the transfer.
- Existing flight capacities and fuel costs are preserved.
- Legacy energy cables reconnect when their chunks load.

## 🔭 Astronomical Research

- Upgrade existing observatories from MK I through MK VI. Each new tier requires materials and a recorded visit to the preceding destination.
- Powered observations generate navigation data used to craft the destination's chart.
- Research progresses from the Moon to Mars, Europa, Titan, Triton and Proxima b.
- Existing navigation charts remain valid; observatory tiers are retained when the block is relocated.

## 🛰️ Satellites & Remote Mining

- Satellite MK I, II and III map 3, 5 and 8 sectors respectively, with progressively more capable sensors.
- Surface reconnaissance helps prepare remote extraction, and the Planetary Controller retains mapped sectors and resource information.
- Mining drones now provide meaningful yields: MK II can recover 24 common and 4 intermediate resources, and MK III can recover 32 common, 8 intermediate and 3 rare resources when the corresponding deposits have been discovered.
- Surveyed reserves are finite. Newly mapped sectors add reserves without restoring extracted resources. Depleted missions are rejected before fuel is spent.
- MK III is recovered with the mission cargo and can be reused; MK II remains consumable. A mission's rewards can only be claimed once.
- Natural planetary ore generation remains unchanged.

## 🌌 Megastructures & Endgame

- Dyson sphere construction retains six sectors and 24 components. Each completed sector is calibrated at the orbital station, consuming 8,000 FE over ten seconds.
- Fully calibrated Dyson infrastructure can provide up to 1,000 FE/t. Antimatter synthesis unlocks following full calibration.
- Black-hole ring commissioning now proceeds across five individual orbits. Completed, activated orbits provide a gradual increase in extraction, up to 75 work units per tick for the complete ring.
- Fixed cargo accounting for bulk Dyson and black-hole deliveries to prevent duplicated components.
- Fixed energy accounting for custom dark-energy synthesis costs, and preserved prior megastructure progress in migrated saves.

## ✅ Technical Notes

- Minecraft 26.1.2 / NeoForge 26.1.2.130+ / Java 25.
- 118/118 required GameTests passed on the official build.
- The validated candidate was tested in the full 201-JAR integration modpack with Sodium: an operating factory produced a steel plate and four buckets of fuel, and the rocket reached its exact 16/16 fuel capacity without loss or duplication.
- Six staged round-trip planetary expeditions validated powered observatory upgrades, chart recipes, real visits and return travel. All six returned with full health.
- Audited copies of Alpha 34 saves preserved legacy cables, fluids, stored energy, inventory, megastructure progress, satellite coverage, and prior visits and charts.
- These are controlled integration and migration tests, not a comprehensive multiplayer or FPS benchmark.
- Back up existing worlds before updating an Alpha build.

## 🔜 What Comes Next

The comprehensive visual audit of remaining items, blocks, interfaces and flight presentation, orbital infrastructure and oxygen mechanics. Eventide and A.R.I.S. remain planned for future Alpha milestones.

Thank you for exploring Astral Industries! 🌠

Full release notes and in-game gallery: [Alpha 35](docs/release/alpha.35/RELEASE_NOTES.md).



### [0.9.0-alpha.34] - Echoes of Ice — Christmas Edition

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

### [0.9.0-alpha.33] - Ice and Amber

Two distant moons, two distinct identities. Alpha 33 reimagines Europa's frozen scientific frontier and Titan's amber industrial wilderness, with new architecture, purposeful expeditions, and more rewarding exploration. This is an alpha pre-release.

## 🧊 Europa — Cryogenic Frontier
- Refined glacial terrain, faceted ice formations, dark fractures, and a clear view of Jupiter.
- Reimagined the Submerged Observatory as a genuinely underwater rounded capsule with a dry interior, working pressure doors, and a functional airlock.
- Redesigned the Ice Mine, Cryogenic Research Station, Frozen Laboratory, and prospecting beacon while preserving scientific functions, ore deposits, access routes and rewards.
- Connected four existing research objectives into the Cryogenic Expedition, with clearer guidance and better-spaced destinations.
- Rebalanced Icebreakers and enabled natural Cryolume and Abyssal Hunter encounters in dedicated aquatic habitats, without overcrowding the safe laboratory route.

## 🟠 Titan — Amber Frontier
- Reworked the amber landscape, horizon, Saturn visibility, geological strata, and chemical fissures.
- Introduced five rare large methane lakes per newly generated world, featuring irregular shorelines, varied depth and reserves, and subtle mist. Natural lakes no longer grant free extraction or refining equipment.
- Redesigned the prospecting shelter and abandoned fuel depot with curved industrial forms, integrated beacons, decorative tanks, and furnished interiors.
- Reduced visible structure density while preserving asterite veins and the depot's original protected 1,000 FE reward system.
- Added the Amber Frontier Expedition: discover a shelter and methane lake, operate a powered pump, produce rocket fuel with methane and copper, and optionally restore the depot.
- Reduced natural Amber Floater crowding without removing the species or deleting existing entities.

## 🪐 Gravity and progression
- Europa now uses approximately 13.4% and Titan approximately 13.8% of Earth's gravity, synchronized with the client; returning to Earth restores normal movement.
- Optional expedition records persist individually, with no added travel restrictions. Existing Moon, Mars, Triton and Proxima b progression is preserved.
- Collectible decorative components are hidden from JEI. Technical protected equipment remains non-collectible; loot and functional energy costs are preserved.

## 🔧 Compatibility and validation
- Minecraft 26.1.2 · NeoForge 26.1.2.130+ · Java 25.
- 118/118 required GameTests passed on the official release build. The 7,083 internal file entries match the validated Dev.62 JAR except for the version metadata. Targeted staged Survival modpack tests validated T3 Europa and T4 Titan round trips, objectives, Lootr rewards and persistence. Titan's standalone fauna and old-save migration passed on the later density-adjusted candidate.
- In the Titan legacy audit, all 170 existing full chunks and two storage containers remained unchanged; 81 Overworld chunks and four containers were preserved.
- Terrain and structure updates only generate in unexplored chunks. Back up existing worlds first. These were staged tests, not a complete from-scratch campaign or multiplayer/visible-window performance benchmark.
- Eventide and A.R.I.S. are planned for later Alpha milestones; not included in this release.

### [0.9.0-alpha.32] - First Frontiers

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

### [0.9.0-alpha.31] - The Proxima Expedition

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+**

## An entirely new frontier
- Proxima b now has its own visual identity: a dark starry sky, distinct rocky terrain, organic crystalline forests, luminous cavern vegetation and gravitically active regions.
- Crystalline trees have varied, faceted silhouettes. Small decorative crystal formations no longer clutter the surface or compete with mineable cave resources.
- Added a collection of distinct planetary and architectural decorations, including faceted hull profiles and a modeled satellite dish. Collectible decorations appear in JEI; protected technical equipment cannot be harvested in Survival.

## Exotic resources and hazards
- Discover Xenoalloy Ore, raw Xenoalloy and refined ingots, together with Resonant Crystal and Resonant Fragments. New underground resources require Netherite-tier mining tools.
- Gravity anomalies telegraph their localized pull with synchronized pulses that accelerate before a brief bright peak. The field affects nearby entities while remaining escapable; reinforced spacesuits mitigate the effect.
- Luminous vines and low-growing cave plants brighten exploration without overloading the cave floor.

## Native life
- Prismatic Grazer: a passive, crystalline creature native to Proxima b, with a distinctive articulated silhouette.
- Void Guardian: a towering, structure-exclusive encounter with telegraphed attacks and 120 health.

## A journey through four discoveries
- Interstellar Research Outposts provide scientific signals, supplies, and the locations of four Ancient Monoliths.
- Each monolith records a unique resonance fragment; collect all four to identify the coordinates of the unique Gravitational Vault.
- The Xenotechnology Laboratory is built into the rocky terrain and analyzes Xenoalloy and Resonant Fragments without consuming samples.
- Restore the vault's two systems, face the Guardian, and unlock the sealed reward chambers. Reinforced containment protects the intended challenge from ordinary mining bypasses.
- Completion records personal clearance for the future Eventide journey. **Eventide is not yet accessible in this release.**

## Compatibility and quality
- Proxima b's new content is generated in previously unexplored terrain. Existing terrain is not retroactively rewritten; expedition locations are saved for consistency across world reloads.
- T6 travel and existing planetary progression remain intact. Back up your world before updating an Alpha build.

## Alpha validation and known limitations
- The previous candidate passed 115 GameTests, native generation surveys across five seeds, the complete expedition and save/reload in a 201-JAR modpack, migration checks on existing planetary chunks, and a T6 round trip.
- Normal visible-window FPS, simultaneous multiplayer and human combat difficulty were not benchmarked. Exceptionally extensive existing pregeneration may require expanding the expedition site search. Back up existing worlds before upgrading.
- Eventide remains unavailable; the new clearance records future progression only.

### [0.9.0-alpha.30] - Astral Horizons

The frontier is getting deeper, not just wider. Alpha 30 connects refined planetary landscapes, optional expeditions, industrial growth and a new endgame dungeon on Triton. This is an alpha pre-release.

### 🌑 Moon — A fairer first expedition
- Refined the original large craters with natural central peaks, smaller impact craters and more varied contours.
- Reduced natural Lunar Alien and Regolith Crawler density, with smaller groups and local and wider-area population checks. Hostile encounters still exist; existing entities are not deleted.
- Protected the reward compartment in newly generated Research Bunkers against mining bypasses while retaining the original restoration objective.

### 🔴 Mars — A world with greater relief
- Refined volcanic shields, mountain slopes, calderas, canyons and basalt layering while preserving ore deposits and existing structures.
- Retained the distinctive Martian surface and existing expedition content, including Dune Burrowers, Crimson Stalkers and the underground research archive.

### 🧊 Europa — Frozen exploration
- Added subtle glacial fractures and terrain variation, with protected areas around existing points of interest and no changes to the sky.
- Improved the submerged lab approach: prevented the newly generated shaft from freezing shut and kept the Abyssal Hunter away from the intended entry/exit route.
- Protected the research reward at the Frozen Laboratory and the Cryogenic Research Station without changing their original requirements; emergency supplies remain freely accessible.

### 🟠 Titan — Hydrocarbon industry
- Expanded the methane-based industrial loop with extraction, storage, refining and fuel production as an alternative to Earth-derived petroleum.
- Developed the fuel depot expedition, including its underground maintenance route and an energy-gated, reinforced reward compartment.
- Preserved the 1,000 FE restoration cost and existing installations.

### 🪐 Triton — Glacial highlands and deep-space research
- Added distinctive blue-violet glacial mountain ranges, ridges and valleys, separating Triton's landscape from Europa's flatter icy terrain.
- Added frozen nitrogen, superconductor-bearing veins and geothermal geysers, following the natural terrain.
- Introduced two optional research structures: the Deep Space Relay for communications and signal recovery, and the Frozen Particle Laboratory for cryogenic research and supplies.
- Improved themed chest rewards with bonus chances and rare industrial components.
- Added the abandoned Cryogenic Research Complex and Cryogenic Vault, concealed in a glacial ravine. Restore its control panel and cooling system, then defeat the guardian to unlock the rewards.
- Introduced the Vault Custodian: a towering industrial security automaton with worn armor, a cyan visor, a defined silhouette and telegraphed attacks.
- Expanded vault rewards with cryogenic materials and advanced components, including a 5% rare bonus chance.

### 🛡️ Dungeon integrity
- Added reinforced walls, bars, glass and sealed reward cabinets designed to be unbreakable in Survival. These technical blocks have no crafting recipes or drops; they are available in Creative and hidden from JEI.
- Reward enclosures cover all six sides. Incomplete protection cannot release the sealed reward; restoration and guard/objective requirements still apply.
- Applied the safeguards to newly generated lunar bunkers, Titan depots, both Europa research installations and Triton's vault. Existing generated structures retain their original operation.
- Opened vaults and collected rewards persist across world reloads.

### 🚀 Progression and quality of life
- Added seven visible First Steps advancements and seven recipe unlocks to guide early industry.
- Simplified the coal generator recipe: iron, copper, redstone and a furnace.
- Improved the flight map's fuel information: onboard, outbound, return and minimum required fuel, with explicit conventional/cryogenic labels in English and Brazilian Portuguese.
- Added clearer Dyson and Accretion Ring counters when applicable.
- Fixed two intermittent automated flight test fixtures without changing the flight mechanics.

### 🔧 Compatibility and validation
- Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25.
- The final Alpha 30 build passed 110/110 GameTests. Its Dev.23 gameplay candidate also completed four staged Survival Earth–Moon round trips (three standalone seeds and one full modpack) without deaths; the final JAR differs internally only in its version metadata.
- Earlier integrated Alpha 30 candidates passed staged T1–T6 flight checks, dungeon restoration and reward persistence, sampled old-world migration and a full-modpack smoke test. Creative-only reinforced blocks resisted Netherite pickaxe attempts without cracks or mining progress, while normal control blocks broke.
- Terrain changes apply to newly generated chunks; back up your worlds before upgrading. Existing natural mobs can move and initial chunk-generated passive mobs may exceed the spawn checks.
- These are targeted automated and in-game tests, not a complete organic campaign or every multiplayer/modpack combination. Further fine-tuning of Vault Custodian combat difficulty and visual polish is planned. Proxima b content is reserved for a future alpha.



## [0.9.0-alpha.28] — Lunar Expeditions and the Research Bunker

### PE-02 Triton crystal fields

- New `astral_industries:triton_crystal_fields` biome for newly generated Triton chunks, selected by temperature noise while preserving the legacy `astral_industries:triton` biome. The new region reuses the same terrain, blue-ice host rock, survey sites, secondary quartz and ice warden spawns; it adds `triton_crystal_fields_ore` with **12 placement attempts** at Y 24-51 for the existing `triton_crystal_ore` feature, versus eight in the legacy biome. No textures, models, sky rendering, IDs or existing recipes changed.
- Frequency samples: legacy Triton averaged 18.3 crystal blocks per chunk over 20 spawn chunks and 17.8 over 13 chunks near the boundary; the crystal fields averaged 52.0 over 10 matching-biome chunks. The measured ratio (~2.9x) is higher than the nominal 12-vs-8 attempts because the sampled terrain/exposure differs; the value stays at 12 as an exploration incentive. Samples are small and not a final balance guarantee.
- Compatibility: in a copy of a world generated with the pre-change resources, sampled legacy chunks stayed `triton` and adjacent new chunks generated without a terrain step, with crystal present on both sides (22/41/30 vs 30/32/33 blocks in the sampled chunks). The automated worldgen test also compares the new generator against a fixed legacy generator column by column for three seeds.
- Validation: offline build, **60/60 GameTests** and the worldgen validator **6/6**. Background QA-client captures (local server, window kept off-screen, no owner input) recorded the legacy surface, the legacy/new seam without a visible terrain step, and the crystal-fields terrain: a synchronous server-side column scan at 608,-576 found the surface at y=89, the wide capture shows the terraced blue-ice terrain clearly, and server biome checks at the fixed column and at the player position both passed for `triton_crystal_fields` (the level capture at pitch 25 is heavily fogged). Crystal ore is placed underground (Y 24-51), so no capture exposes ore; regional proof is the server biome check plus the frequency sampling above. The owner manually flew the full Earth -> Triton -> Earth round trip by rocket and reported both legs 100% functional, with a working transit cutscene and sky bodies (black hole and red dwarf) growing in apparent size as the destination is approached. Evidence: `docs/release/pe02-triton/`.

### PE-02 Proxima crystal fields

- New `astral_industries:proxima_crystal_fields` biome for newly generated Proxima b chunks, selected by temperature noise while preserving the legacy `astral_industries:proxima_b` biome. The region reuses the same terrain, blackstone host rock, caves and secondary amethyst; neither biome carries survey sites. It adds `proxima_crystal_fields_ore` with **6 placement attempts** at Y 18-44 for the existing `proxima_crystal_ore` feature, versus four in the legacy biome. No textures, models, sky rendering, IDs or existing recipes changed.
- Frequency samples on one disposable seed-42 world: legacy Proxima b averaged 5.0 proxima crystal blocks per chunk over 10 confirmed-legacy spawn chunks; the crystal fields averaged 19.4 over 7 biome-confirmed chunks. The measured ratio (~3.9x) exceeds the nominal 6-vs-4 attempts because the sampled terrain/exposure differs; the value stays at six. Samples are small and not a final balance guarantee.
- Terrain continuity: the automated worldgen test decodes the real dimension, confirms both biomes across three seeds, and compares the terrain column by column against a fixed legacy generator. The owner manually flew the full Earth -> Proxima b -> Earth round trip with the T6 interstellar rocket and reported both legs and both transit cutscenes functional. No pre-change-save seam test or assistant client capture was executed in this increment.
- Validation: offline build, **61/61 GameTests** and the worldgen validator **6/6**. Evidence: `docs/release/pe02-proxima/`.

### PE-03 structure baseline

- Baseline protection only (no new structures, templates, loot tables or generation changes): a new `pe03_structure_baseline` GameTest locks the current contracts — the custom lunar-outpost structure (a wrapper over jigsaw) bound only to the legacy Moon biome, its random-spread structure set, template pool and both NBT templates, the `chests/lunar_outpost` loot resource, and survey-site presence across the legacy/regional biomes of Moon, Mars, Europa, Titan and Triton (absent on both Proxima b biomes). Inventory and contracts for the shared template/dungeon/loot increments are recorded in `docs/design/PE03_STRUCTURE_BASELINE.md`. Offline build, worldgen validator **6/6** and **62/62 GameTests** passed.

### PE-03 Research Bunker (Lunar Variant A)

- New `astral_industries:research_bunker` jigsaw structure for the Moon (legacy and ice-fields biomes, random-spread spacing 24 / separation 8), built from the owner-approved Variant A layout (25x13 footprint, 7 high: central corridor and hub, laboratory, archive, energy room, storage, lateral tunnel with a partial rubble obstruction, short-end entrances). Generation applies only to newly generated chunks; existing chunks and saves are untouched.
- New template `structure/research_bunker.nbt` (953 blocks from 16 palette entries, reusing the current lunar-outpost palette: polished andesite, moonstone, glass, copper, sea lantern, iron, polished deepslate) with plume details from the approved v2 art: flat slab roof, rod antenna, facade guide lights and slit windows.
- New blocks `astral_industries:bunker_door` and `astral_industries:bunker_terminal` (models reuse vanilla iron/tinted-glass textures; no new texture art in this increment). Locked bunker doors open through the terminal when the player carries Lunar Survey Data and this bunker's linked core battery (matched by canonical layout offsets under the placed rotation, loaded chunks only) holds at least 5,000 FE: both inputs are consumed, locks open idempotently, and neighbouring unlinked batteries/doors are never touched; entrance, exit and tunnel doors start unlocked as alternate routes. Inventory item definitions (`items/bunker_door.json`, `items/bunker_terminal.json`) and their item models ship in the jar, chaining to the existing block models (verified in the built jar).
- New vanilla chest loot table `astral_industries:chests/research_bunker`: guaranteed Lunar Survey Data, common supplies, and a rare crystal/ilmenite roll. Loot stays in vanilla chests (shared in vanilla; per-player automatically with the optional Lootr mod, never a required dependency).
- Validation: offline build, worldgen validator **6/6**, **64/64 GameTests** (structure/template-piece load and terminal power/data/idempotency mechanics), and a disposable dedicated-server check locating the nearest bunker at (-256, 16) on seed 42 with exactly 1 terminal, 1 chest, 20 door blocks and 1 core battery in the generated footprint (re-verified after the audit fixes below). Independent Codex audit corrections are covered by tests: the placed chest binds `chests/research_bunker` before opening and generates its guaranteed drop, and a charged decoy battery/door beside the terminal stay untouched. Evidence: `docs/release/pe03-bunker/`. **Lunar Alien surface spawning:** natural spawns are now gated to the real motion-blocking surface (loaded chunk required) for `NATURAL` spawns only, preserving the previous moon/light behaviour for all other spawn reasons, frequency, category, model and textures — after a natural specimen was observed underground in a cavity on the legacy Moon biome. Covered by the surface/sky-light GameTests in the final **66/66** run; the directed vanilla-only spawn check then found natural surface aliens on the first poll in both lunar biomes (moon [-28.2, 61.0, 25.3], ice fields [-604.5, 44.0, -566.7], mob biome and ≤2-block surface height verified, zero summon), so the temporary spawn assistance was removed entirely.

### PE-03 R1 lunar structures (graphic patch notes)

- **Graphic change — patch notes.** Six approved R1 boards replace the lunar structure set (new chunks only; existing chunks/saves and all published IDs preserved).
  - `astral_industries:research_bunker_monumental` (`structure/research_bunker_monumental.nbt`, 97x22x73): monumental bunker with ~20-block south facade, grand portal and terrace, buttresses, four floors around an open atrium, real stair blocks in both wells, furnished lab/archive/ops/control rooms, rooftop antenna. Terminal `(48,13,45)`, core battery `(18,1,58)`, vanilla chest loot `chests/research_bunker`. Before: small Variant A bunker (25x7x13, preserved at the legacy path `structure/research_bunker.nbt`).
  - `astral_industries:lunar_outpost_r1` (37x14x29) and `astral_industries:lunar_dome_r1` (27x12x27) now fill the `lunar_outpost` pool: communications tower + damaged barracks with gantry, and glass dome with south airlock and hydroponics. Before: legacy `lunar_outpost` (7x5x7) and `lunar_dome` (17x11x17), both preserved at their original paths.
  - New `astral_industries:mining_complex` (27x13x21) and `astral_industries:crashed_vessel` (23x7x13) with vanilla chest loot; mining tower/hall and west-nose wreck with south breach.
  - Lunar survey shelter enlarged to a 13x11 platform (`SurveySiteFeature` moon branch); no other destinations changed.
  - All templates deduplicated by coordinate (0 duplicate entries, verified by independent NBT parsing). The monumental bunker spawns at exactly three deterministic seed anchors (1500-chunk ring); findable via the admin `/astral_bunker anchors|tp` commands and the prospector distance hint (vanilla `/locate` cannot see custom placements). Rollback: remove the structure sets/pools in a copy; keep template paths and blocks registered while generated chunks exist.
- Validation on the final build: offline build PASS, worldgen validator 6/6, **68/68 GameTests** (real placement of the monumental template with chest loot binding and guaranteed survey data, monumental + legacy terminal binding with decoys untouched, anchor determinism, template spans). Independent visual capture/audit pending with the reviewer; evidence in `docs/release/pe03-lunar-rebrand/`.
- **V3 visual correction pass** (after the reviewer rejected the first client capture round): the bunker facade is now one dominant vertical plane with a free 9x5 portal, copper lintel, blue glass bands, two inclined buttresses and a stair ramp (atrium kept, humanized with lit columns, iron guardrails and gallery consoles); the outpost tower is joined to the barracks by an enclosed walkway with copper bands and cyan slits; the mining tower is an open copper-braced lattice headframe with pulley, rails run from outside into the hall, and the front is a stepped excavated arch in graphite/amber; the vessel has a sloped blue cockpit, paneled light hull with dark seams, a wide side breach and a detached delta wing; the dome glazing is blue stained glass between dark ribs. Other lunar structures and the lunar survey site now exclude the three bunker anchor footprints (`exclusion_zone` chunk_count 12; site Chebyshev 8 chunks, Moon only). Same IDs, sizes and mechanics; revalidated with offline build and **68/68 GameTests** (portal/lintel/column cells asserted). Independent capture round pending.
- **Survey shelter rebuild (board 04):** the lunar survey site's open platform-plus-canopy is now the approved closed module within the same 13x11 platform: graphite/andesite room with copper band, blue windows and stepped roof above a lower west porch, a free 3-block main opening, interior console/worktable, and sample trays beside the porch. Mast, asterite seam and anchor exclusion preserved; other planets and structures untouched in this pass. Revalidated: offline build PASS, **68/68 GameTests**; local entrance/interior coordinates for recapture are recorded in `docs/release/pe03-lunar-rebrand/qa-delivery-r1.md`.
- **Six-tier lunar generation and loot (owner-approved):** densities reduced drastically with salts preserved — T1 vessel spacing 56, T2 visible survey shelter in exactly one deterministic candidate region per 10x10-region sector (960 blocks; the asterite seam still generates in every region for rovers, and the bunker-footprint exclusion now gates only the building), T3 outpost spacing 72, T4 dome spacing 88 as its own structure/set, T5 mining spacing 104, T6 bunker at the unchanged 3 seed anchors. All families now generate in both lunar biomes. Standardized tier loot under new IDs (`chests/t1_vessel` … `chests/t6_bunker`) bound through versioned `*_v2`/`*_r2` templates: guaranteed pools scale from a single oxygen canister (T1) to survey data + alloy plates (T6), extras from 5% lunar crystal up to 50% aerospace steel, and the mining table no longer drops diamond. Legacy templates and loot IDs remain, so chests already placed in old worlds — including unopened ones — keep their previous tables. The prospector now reports the player's 960-block sector, the anchor sector offset and a refining distance band instead of an exact distance (no coordinates shown, no chunks loaded); its ore-scan and sneak-survey chains are unchanged. `roverSite`/`siteCenter`, asterite veins, objectives and mobs untouched. Revalidated: offline build PASS, worldgen validator 6/6, **68/68 GameTests** (tier spacings, T2 one-candidate-per-sector determinism, T6 chest binding, legacy resources). Independent audit pending; evidence in `docs/release/pe03-lunar-rebrand/qa-delivery-r1.md`. Post-audit correction: the approved guaranteed items are now dedicated deterministic pools in each tier table (T2 lunar ice; T3 iron/redstone; T4 lunar ice + one cultivation input; T5 ilmenite ingot; T6 alloy plate) with the six extra chances unchanged and still no diamond at T5; the prospector collects survey data with paper at the outpost or the dome and no longer shows the bunker hint when structure generation is disabled; with structures disabled the tier-2 shelter/chest do not appear (asterite seams still generate). Covered by the new `tier_loot_guaranteed` GameTest; suite now **69/69**. Stage-1 optional lunar expedition objectives are now tracked per player (persistent attachments, idempotent) and listed in a new Expeditions tab of the Planetary Controller (PT/EN): T1 open the wreck chest (even already looted), T2 reveal the asterite vein with the prospector at the site center (diamond mining remains the optional extra), T3 record survey data with paper at the outpost, T4 read the greenhouse record at the dome with survey capability, T5 read the industrial record at the mining panel, T6 restore or consult the recovered bunker terminal without paying again. No new entities, costs or gates; shared world state unchanged. Suite now **70/70** (new `lunar_objectives` test: two-player isolation, idempotency, T1 hook; terminal test covers T6 consultation).
- **Lunar expedition acceptance corrections:** T2 now requires the prospector at a real shelter (platform/console markers) and reports the concrete vein depth or the 12–28 band (the global asterite-break trigger was removed; veins/rovers unchanged); T4/T5 require FE energization per installation (1,000/2,500 FE from a nearby player-installed battery, persisted by structure-start key, insufficient charge consumes nothing, later consultation free); T6 adds vault-archive feedback text. Objectives remain Moon-gated at their entrypoints. Entrypoint audit correction: T2 no longer triggers on mining asterite anywhere — it requires the prospector at a real shelter (markers verified in loaded chunks, exact base found by vertical-interval search instead of the roof-biased heightmap) and reveals the concrete vein depth or the 12–28 band, before the satellite/survey gate; T4/T5 now require deliberate interaction at the real template panels (dome copper cells and mining hall consoles, transformed through the piece rotation, all four rotations tested) with the battery beside the panel, and dome consultation no longer requires prior survey data (legacy paper flow preserved off-panel). Revalidated: offline build PASS, **70/70 GameTests**.
- **PE-04 lunar fauna.** Before, the Lunar Alien was the only lunar creature. New `astral_industries:regolith_crawler` uses a stepped slate shell, four retractable graphite legs and small amber eyes. Camouflage folds its legs under the shell and lowers the body. The defensive pose raises the shell and plants the feet apart. New `astral_industries:lunar_sentinel` uses graphite armor, an inset visor, oxidized-copper shoulders and knees, a shoulder repair patch and two amber chest lights. It folds its arms forward with a cyan visor in standby and unfolds with an amber visor in alert. Models and poses live in `PlanetFaunaRenderer` with dedicated 256×96 sprites under `textures/entity/regolith_crawler*.png` and `textures/entity/lunar_sentinel*.png`. New IDs are additive to existing saves. Crawlers spawn on the lunar surface. Natural Sentinel placement is restricted to the four approved installation families and keeps the Lunar Alien in their override lists. Validation: all 70 gameplay GameTests passed, followed by an offline build and a four-shot native client capture on the final visual revision. The isolated client confirmed the Sentinel spawn predicate in a generated bunker and on the open surface. The visual approval and natural spawn frequency playtest are pending. Evidence: `docs/release/pe04-lunar-fauna-in-game/`. Distribution update: crawlers now form natural groups of 2–3 across both lunar biomes, concentrated deterministically near survey sites, bunker anchors and common-structure candidates (pure seed/grid math, no chunk loading) and sparse elsewhere; each monumental bunker additionally holds a deterministic resident force of **8 sentinels** across four floors (spawned once per approved template cell per installation through the vanilla piece rotation, never duplicated on re-entry/reload/death, stronger health/damage only for those guards), while the bunker's structure override keeps only the Lunar Alien (weight 18) and smaller installations keep their sentinel overrides. Revalidated: offline build PASS, **70/70 GameTests** (crawler proximity near/far, exactly 8 residents, idempotency, no respawn after a kill, strengthened guard health).
- **Lunar encounters and Research Bunker difficulty.** Regolith Crawlers can spawn in groups of 2–3 in both lunar biomes. They are more likely near generated lunar structures and confirmed survey shelters, with a 20% placement roll on otherwise eligible terrain farther away. Lunar Alien spawning is preserved. Each monumental Research Bunker has eight resident Sentinels across its four floors. Bunker guards have 80 HP and 9 attack damage, use a limited pursuit radius, and keep their stronger stats across saves. Defeated guards do not respawn. The three-anchor placement, structure templates, objectives, models, textures and loot are unchanged.

## [0.9.0-alpha.27] - Astral Skies and Planetary Exploration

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





