# Beta 2 — First Field Feedback

The first player-driven Beta maintenance update focuses on clearer navigation, item identity, the creative and JEI catalogs, and the Overworld sky. Existing progression, recipes, armor protection and astronomical event scheduling remain intact.

## Field Manual
- Click a reference-item icon directly to open its recipe. The Guide button returns to the same page and scroll position; items without a referenced recipe display an explanatory card.
- The Rockets chapter now explicitly explains how to craft and power a Radio Observatory MK I, export Navigation Data to your inventory, craft a chart, and use it at Mission Control.
- The tutorial explains the preceding destination requirement and observatory upgrades through MK VI, including the required upgrade materials. An Orbital Observatory is a later alternative, not a requirement for the first flight.
- Removed the fixed Beta 01 header and shortened the reference-click hint. English and Brazilian Portuguese are supported.

## Catalog and item visuals
- Fixed missing item/block translations for the Orbital Observatory and Mine Tower Brace.
- The creative tab and JEI now share one visibility policy for 145 scenery/structure items. Their registrations, world generation and drops are unchanged. Both Radio and Orbital Observatories are present in the creative tab, and all 124 distinct Astral recipe outputs remain accessible.
- Six Navigation Data items have distinct original 32-pixel icons with destination-specific colors and symbols: Moon, Mars, Europa, Titan, Triton and Proxima b.
- The Thermal, Pressurized Thermal and Reinforced Pressure Chestplates have distinct icons and silhouettes. The original Pressure Chestplate and all armor attributes/protection rules remain unchanged.

## Overworld sky
- Reduced the apparent Sun sprite diameter by 50% and increased the Moon's by 50%. Solar eclipse silhouette, crossing path and corona match the new Sun scale; the lunar eclipse uses the enlarged Moon.
- Distant planets and the black hole follow the same daily longitude rotation as the star atlas, with continuous motion and existing catalog positions and relative scales preserved. Other dimensions, time progression, and the event calendar are unchanged.

## Validation
- 153 required GameTests passed, including direct recipe lookup, preserved recipe references, shared catalog visibility and cyclic starfield rotation.
- The exact candidate was exercised in native Minecraft with JEI: 145 scenery items absent from both catalogs, 205 items in the Astral creative tab, all 124 distinct recipe outputs present, and actual left-click recipe navigation in the manual. Real fixed-clock captures verify the Sun, Moon, both eclipses and distant celestial motion.
- Integration smoke: 199 JARs including the QA harness, 19,774 loaded recipes (137 Astral), 220 recipe-matching checks with zero collisions, and 21/21 KubeJS server scripts with zero errors. Reopening an older QA save preserved one manual and the same A.R.I.S. MK V logical identity. The English manual and direct recipe navigation worked; 145 scenery items stayed hidden and all 124 recipe outputs were present in both creative and JEI catalogs. Existing external texture/model warnings remain outside this maintenance scope.
- QA used isolated saves and explicit setup fixtures. Full organic Survival progression, simultaneous dedicated multiplayer and comparative performance benchmarks remain broader Beta work.
- Back up your worlds before updating, and keep the same mod version on servers and clients.

## In-game gallery

![New navigation data and armor icons](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/navigation-icons-and-armor.png)

![Cleaned creative and JEI catalogs in the integration profile](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/creative-jei-catalog.png)

![Navigation data tutorial](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/navigation-tutorial.png)

![Direct recipe lookup](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/direct-recipe-reference.png)

![Smaller circular Sun](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/overworld-sun.png)

![Solar eclipse totality](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/solar-eclipse.png)

![Larger Moon](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/overworld-moon.png)

![Lunar eclipse](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/lunar-eclipse.png)

![Distant celestial objects and starfield at tick 18000](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/distant-sky-t18000.png)

![Same camera at tick 19200](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.2/docs/release/beta.2/images/distant-sky-t19200.png)

🌻
