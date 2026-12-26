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

## In-game Gallery

Actual screenshots from approved development builds and final integration tests. Some interface captures use Brazilian Portuguese localization; no concept art is included.

| **Overworld Milky Way and Saturn** | **Earth from the Moon** |
| --- | --- |
| ![Overworld Milky Way and Saturn](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/overworld-milky-way.png) | ![Earth from the Moon](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/moon-earth.png) |

| **Blue Martian sunset** | **Jupiter from Europa** |
| --- | --- |
| ![Blue Martian sunset](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/mars-sunset.png) | ![Jupiter from Europa](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/europa-jupiter.png) |

| **Titan's amber sky and Saturn** | **Neptune above Triton** |
| --- | --- |
| ![Titan's amber sky and Saturn](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/titan-saturn.png) | ![Neptune above Triton](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/triton-neptune.png) |

| **Proxima b red dwarf** | **Distant black hole and Mars** |
| --- | --- |
| ![Proxima b red dwarf](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/proxima-red-dwarf.png) | ![Distant black hole and Mars](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/overworld-black-hole.png) |

| **Item icon overhaul** | **Rocket hotbar models** |
| --- | --- |
| ![Item icon overhaul](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/inventory-icons.png) | ![Rocket hotbar models](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/rocket-icons.png) |

| **Six observatory tiers** | **Dyson controller** |
| --- | --- |
| ![Six observatory tiers](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/observatory-tiers.png) | ![Dyson controller](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/dyson-controller.png) |

| **Expanded orbital station** | **Actual 3D flight transit** |
| --- | --- |
| ![Expanded orbital station](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/orbital-station.png) | ![Actual 3D flight transit](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/flight-transit.png) |

| **Corrected landing and guidance (Portuguese)** | **Corrected landing and guidance (English)** |
| --- | --- |
| ![Corrected landing and guidance (Portuguese)](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/landing-pt.png) | ![Corrected landing and guidance (English)](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/landing-en.png) |

| **Full oxygen reserve** | **Low oxygen warning** |
| --- | --- |
| ![Full oxygen reserve](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/oxygen-full.png) | ![Low oxygen warning](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36/docs/release/alpha.36/images/oxygen-warning.png) |

[CurseForge changelog](https://github.com/Bumbo883/Astralindustries/blob/v0.9.0-alpha.36/docs/release/alpha.36/CURSEFORGE_CHANGELOG.md)

**Official JAR SHA-256:** `5E918FE869276578E8442B93F900D190AB1ABEC7C5CEDF9E8361DA81B2F67962`

Thank you for exploring Astral Industries! 🌻
