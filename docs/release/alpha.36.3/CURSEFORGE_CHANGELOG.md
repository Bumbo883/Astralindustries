# Alpha 36.3 - Celestial Odyssey: Integrity & Survival Hotfix

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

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

**Official JAR SHA-256:** 33E5808DC3B528CB9C6BF7EDB29644B9356FCEE0D32883C857EFD6F46919D43A

Thank you for exploring Astral Industries! 🌻