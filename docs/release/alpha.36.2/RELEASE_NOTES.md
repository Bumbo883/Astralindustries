# Alpha 36.2 — Celestial Odyssey: Progression Hotfix

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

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

**Official JAR SHA-256:** `E3DBA1B1BB8CD05F6945458F95EA0A0BE42578E68271C200B8F8948BEE18806C`

Thank you for exploring Astral Industries! 🌻
