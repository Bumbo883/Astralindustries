# Alpha 29: Three Worlds, One Frontier

From lunar craters to the ocean beneath Europa’s ice, Alpha 29 gives you new reasons to leave the landing pad. Bring a spare oxygen canister. The Abyssal Hunter has a spawn exclusion zone, not a polite disposition.

## 🌑 Moon | Impact craters and expedition fixes
- Impact craters now generate in both lunar biomes, with raised rims and solid floors. The initial landing area and expedition sites are kept clear.
- The Research Bunker terminal now recognizes all eleven locked door pairs in both monumental layouts. Expedition messages use localized objective names, and the Planetary Controller makes each objective easier to read alongside its status.

## 🔴 Mars | New routes and rewards
- Explore the Research Station, Industrial Colony, Canyon Observatory, and Ancient Excavation. The excavation now has a continuous route from the south entrance to the archive, with supported stairs, clear landings, and a gallery chest along the way.
- Six loot tiers run from basic expedition supplies to the excavation archive. Martian silica and titanium feed new crafting and refining recipes.
- Dust storms reduce visibility without dealing damage. A roof provides shelter. The Dune Burrower and Crimson Stalker now follow through on their warned melee attacks.

## 🧊 Europa | Beneath the ice
- Explore the Submerged Observatory, Ice Mining Facility, Cryogenic Research Station, and Frozen Laboratory. Recover the Pressure Module and prepare a pressurized suit before diving.
- Reach the lab through a vertical shaft and a flooded tunnel. Its airlock works without power and never opens both barriers at once. The chamber only restores oxygen once sealed and drained. Underwater, your pressurized suit prevents drowning while it has oxygen, but the reserve still drains.
- The lab console tracks completion per player. The second player can finish the objective without paying again to activate the console. Shared loot does not reroll when another player opens the chest.
- Hydrothermal vents provide warmth and sulfide for cryogenic fuel. Cryolumes can be sampled without killing them. Abyssal Hunters can spawn in eligible deep water, but not within 20 blocks of the protected lab route, including the vertical shaft.

## 🛠️ Fixes and validation
- Restored the spawn egg icons for the Regolith Crawler, Lunar Sentinel, Dune Burrower, and Crimson Stalker. The two Martian eggs now have English and Brazilian Portuguese names.
- **102/102 GameTests passed.** The final JAR also completed the full Europa survival route with no teleporting or manual refills, returning to the surface at full health with the spare canister unused. In controlled spawn checks, the Hunter was blocked at 17.26 blocks and allowed at 25.47.
- Some block models still emit cosmetic particle warnings. The Mars flight, the lunar route, and the multiplayer session were not manually repeated on this final JAR.

## 📸 Screenshots
<details>
<summary>Europa playtest screenshots (5)</summary>

![Inside the Frozen Laboratory airlock (earlier validation)](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.29/docs/release/alpha.29/europa-lab-hatch.png)

*Inside the Frozen Laboratory airlock (earlier validation).*

![The sealed airlock is breathable](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.29/docs/release/alpha.29/europa-airlock.png)

*The sealed airlock is breathable.*

![Inside the laboratory with suit oxygen remaining](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.29/docs/release/alpha.29/europa-lab-interior.png)

*Inside the laboratory with suit oxygen remaining.*

![Back at the airlock on the return leg](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.29/docs/release/alpha.29/europa-return-airlock.png)

*Back at the airlock on the return leg.*

![Back on the surface at full health](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.29/docs/release/alpha.29/europa-return-surface.png)

*Back on the surface at full health.*

</details>

## 🔧 Compatibility
**Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25.** New structures and craters generate in new chunks. Back up your world before updating.
