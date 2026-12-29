# Alpha 37 — Beyond the Event Horizon

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

Astral Industries expands beyond Proxima b. Cross the event horizon, explore an ocean world under a colossal black hole, recover the five components of a personal robotic companion, and develop its industrial capabilities from MK I to MK V.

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
## In-game Gallery

Actual gameplay screenshots from approved development builds and final integration tests. Some interfaces use Brazilian Portuguese localization; no concept art is included.

| **Tier 6 approaching the event horizon** | **Eventide ocean and accretion disk** |
| --- | --- |
| ![Tier 6 approaching the event horizon](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/black-hole-approach.png) | ![Eventide ocean and accretion disk](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/eventide-ocean.png) |

| **Colossal ocean wave** | **Abandoned research facility** |
| --- | --- |
| ![Colossal ocean wave](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/colossal-wave.png) | ![Abandoned research facility](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/research-facility.png) |

| **Submerged energy facility** | **A.R.I.S. assembly station** |
| --- | --- |
| ![Submerged energy facility](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/submerged-facility.png) | ![A.R.I.S. assembly station](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-assembly.png) |

| **A.R.I.S. recovery station** | **A.R.I.S. control station** |
| --- | --- |
| ![A.R.I.S. recovery station](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-recovery.png) | ![A.R.I.S. control station](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-control.png) |

| **A.R.I.S. agricultural worker** | **A.R.I.S. MK V in the integration profile** |
| --- | --- |
| ![A.R.I.S. agricultural worker](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-agriculture.png) | ![A.R.I.S. MK V in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-mkv.png) |

| **Resource station automation with Pipez** | **Eventide sector reserves and survey campaign** |
| --- | --- |
| ![Resource station automation with Pipez](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/aris-resource-logistics.png) | ![Eventide sector reserves and survey campaign](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.37/docs/release/alpha.37/images/eventide-mining.png) |

**Official JAR SHA-256:** B5CD459C7D5227DFC1DFDF8D4DDCF7ADFBE06FCC45984FEE5502797C032C4C81

Thank you for exploring Astral Industries! 🌻
