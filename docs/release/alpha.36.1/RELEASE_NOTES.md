# Astral Industries - v0.9.0-alpha.36.1

## Alpha 36.1 - Celestial Odyssey: Maintenance Update

This maintenance release follows Alpha 36 and resolves verified issues identified during a focused integrity, survival, progression and performance audit. It preserves the established visual identity, recipes and progression; Eventide and A.R.I.S. are not included in this release.

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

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

## In-game gallery

The screenshots were captured in Minecraft with the validated maintenance candidate. The tooltip and station screenshots are from the full integration profile.

| **Moon - normal consumption** | **Moon - sprinting** |
| --- | --- |
| ![Moon - normal consumption](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/survival-moon-normal.png) | ![Moon - sprinting](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/survival-moon-sprint.png) |

| **Europa - normal consumption** | **Europa - sprinting** |
| --- | --- |
| ![Europa - normal consumption](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/survival-europa-normal.png) | ![Europa - sprinting](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/survival-europa-sprint.png) |

| **Pressurized habitat** | **Migrated orbital station** |
| --- | --- |
| ![Pressurized habitat](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/survival-moon-habitat.png) | ![Migrated orbital station](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/migration-station-hud.png) |

| **Conversion warning (Portuguese)** | **Conversion warning (English)** |
| --- | --- |
| ![Conversion warning (Portuguese)](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/tooltip-pt_br.png) | ![Conversion warning (English)](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.36.1/docs/release/alpha.36.1/images/tooltip-en_us.png) |

[CurseForge changelog](https://github.com/Bumbo883/Astralindustries/blob/v0.9.0-alpha.36.1/docs/release/alpha.36.1/CURSEFORGE_CHANGELOG.md)

**Official JAR SHA-256:** `614FE37574ADF003505E37AEDBE38325ED16B9246962C4CF6D10D72FB99CE1F0`

Thank you for exploring Astral Industries! 🌻
