# Alpha 38 — Celestial Phenomena

**Alpha pre-release | Minecraft 26.1.2 | NeoForge 26.1.2.130+ | Java 25**

Look up. The final Alpha feature milestone brings rare celestial events to the Overworld, improves landing resilience on Eventide, and protects the stored energy in A.R.I.S. stations. The next phase focuses on Beta refinement and player feedback.

## Astronomical events - the Overworld

- Experience a solar eclipse with a circular Sun, a gradually advancing lunar silhouette, a bright corona at totality and temporary visual dimming. The same Sun is rendered before, during and after the event.
- Watch a full Moon take on a copper-red tint during a lunar eclipse, then gradually return to its normal appearance.
- Look for luminous moving meteor trails against the night sky and Milky Way.
- Events follow a persistent server-owned calendar tied to the existing world clock: solar and lunar eclipses recur on their respective new/full-moon phases in a sixteen-day cycle, and meteor showers occur on eligible nights in a four-day cycle.
- The observatory catalog forecasts the next event or the time remaining during an active event. The event display supports English and Brazilian Portuguese and does not require additional energy or a new research resource.
- A client-side option can disable astronomical event effects. These three events are cosmetic: they do not damage players or infrastructure, modify fuel or energy production, alter gameplay lighting/spawn rules, change the world clock, or gate progression. They are limited to the Overworld; Eventide waves and the established planetary skies remain independent.

## Eventide - resilient landings

- A valid explicit or player-registered landing deck is now honored. Otherwise the existing natural or legacy landing site is preserved whenever it remains safe and unobstructed.
- If the usual site is obstructed or occupied by another visible vehicle, the flight can select a nearby valid three-by-three surface using a bounded search. It does not destroy or generate a replacement platform.
- If no safe arrival is available at preflight, the mission is refused without debiting fuel. The native landing checks run again during the flight; standard Tier 6 round-trip reserve and return mechanics are unchanged.

## A.R.I.S. station charge preservation

- Breaking and replacing an Assembly Station or Rest Station now preserves its stored FE in the dropped block item, up to its existing capacity (2,000,000 FE and 8,000,000 FE respectively). A charged item displays its stored FE in the tooltip.
- Only the energy component is portable. Station ownership, inventories, reconstruction/upgrade jobs, and home/operation state do not move inside the item; normal material drops and recovery rules are unchanged. Existing items without stored charge remain empty.
- Fixed a missing particle texture alias on the open Europa airlock door without changing its visual faces.

## Validation and known limits

- Official build: 152 required GameTests passed. Real isolated Minecraft tests covered all three astronomical effects, save re-opening, the observatory forecast, the client visual toggle, and a Tier 6 Earth-Eventide-Earth round trip with an obstructed original berth (80 to 40 to 0 cryogenic fuel, full health).
- Both A.R.I.S. stations retained their exact charge through two real Survival break-and-replace cycles. Material drops did not duplicate; automated tests covered charge clamping, old items, zero charge, stack splitting and distinct charge values.
- Integration smoke: 199 JARs including the QA harness, 19,773 loaded recipes, 136 Astral recipes, 219 matching checks without collisions, and 21/21 KubeJS server scripts loaded without errors. Existing A.R.I.S. MK V identity, Resource module, personality and expedition progress were preserved. Solar activation and restoration were also observed.
- The integration profile includes Sodium, Jade and Lootr; shaders were disabled for the smoke test. External texture sizes lower the fullpack mipmap level; Astral alone retains level 4.
- Individual QA scenarios use disposable saves and explicit setup fixtures. This is not a claim of uninterrupted fresh-world Survival, simultaneous multi-client dedicated-server testing, or a comparative performance benchmark. The Alpha feature scope is approved for closure; wider astronomical events and remaining refinement/compatibility work are deferred to Beta or later decisions. The next planned Beta milestone is the in-game field manual.
- Back up your worlds before updating and keep the same version installed on clients and servers.

## In-game gallery

Actual gameplay screenshots from approved development builds and final QA. The eclipse recording used an accelerated test clock; no concept images or artificial frames are included.

| **Sun before the eclipse** | **Partial solar eclipse** |
| --- | --- |
| ![Sun before the eclipse](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/solar-before.png) | ![Partial solar eclipse](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/solar-partial.png) |

| **Solar totality** | **The circular Sun restored** |
| --- | --- |
| ![Solar totality](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/solar-totality.png) | ![The circular Sun restored](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/solar-restored.png) |

| **Copper-red lunar eclipse** | **Meteor shower beneath the stars** |
| --- | --- |
| ![Copper-red lunar eclipse](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/lunar-eclipse.png) | ![Meteor shower beneath the stars](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/meteor-shower.png) |

**Safe alternative Eventide touchdown**

![Safe alternative Eventide touchdown](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-alpha.38/docs/release/alpha.38/images/eventide-safe-landing.png)

**Official JAR SHA-256:** B88B997CC98934F1D50FCFB684870583CAA4AE8C3AD9CE55F6D915EEF2AE0BCB

Thank you for exploring Astral Industries! 🌻
