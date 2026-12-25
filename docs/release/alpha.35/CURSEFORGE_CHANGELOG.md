# 🚀 Astral Industries - v0.9.0-alpha.35

### Engines of Discovery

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
