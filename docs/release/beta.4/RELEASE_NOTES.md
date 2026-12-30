# Beta 4 - Field Manual & Fluid Compatibility

A focused maintenance update for the Field Manual, fluid interoperability, Brazilian Portuguese localization, and client-side wave processing. Existing planetary progression and Eventide gameplay rules remain intact.

## Field Manual and catalog
- Added the Optical Telescope to the Navigation Data and Charts page, including access to its existing recipe.
- Restored Lunar Ilmenite Ore to the Astral creative catalog and verified its visibility in JEI.
- Improved Brazilian Portuguese translations for Black Hole Cargo, containment components and related Proxima b laboratory text.

## Industrial fluid compatibility
- Fluid tanks now accept compatible filled fluid buckets, including standard water and lava buckets and compatible modded bucket items.
- Survival tests confirmed exact 1,000 mB deposits and withdrawals, rejection of incompatible fluids or insufficient free capacity, and dry adjacent blocks. The existing four industrial fuel buckets retain their transfer behavior.
- Entity-carrying buckets and arbitrary partial fluid containers are not converted into generic tank inputs. Industrial fuels remain non-placeable as terrain.
- Validated real Oritech diesel bucket deposits/withdrawals and a separate 1,000 mB Pipez fluid transfer in a targeted interoperability profile.

## Eventide
- Removed redundant raw immersion and dry-shelter checks within the same client rendering and particle-update calls.
- Preserved the existing wave geometry, timing, damage and authoritative shelter behavior. In the native test, exposure dealt 8 HP; the protected player remained at 20 HP with no wave immersion.
- Dry cover immediately clears tracked whitewater particles even on client ticks that skip particle emission. No FPS improvement is claimed.

## Validation
- 155 required automated GameTests passed, including the extended bucket and manual references.
- Native Eventide client validation passed, including live-particle cleanup on an odd tick.
- Targeted client interoperability tests passed with actual Oritech, Pipez, and JEI JARs: exact fluid round trips, creative catalog and live JEI visibility, real manual search, and live PT-BR names.
- The archived full modpack loaded its world and KubeJS recipes with zero recipe failures. Its first bucket fixture was affected by automatic inventory refill; the saved QA inventory verified fluid and bucket conservation. A complete fullpack regression was not repeated; targeted interoperability tests were completed separately.

## In-game test gallery

![Optical Telescope displayed in the Field Manual](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/field-manual-telescope.png)

![Vanilla water tank interaction](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/vanilla-water-tank.png)

![Oritech diesel bucket transfer fixture](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/oritech-diesel-tank.png)

![Pipez fluid transfer between Astral tanks](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/pipez-fluid-transfer.png)

![Exposed Eventide wave in a controlled Survival fixture](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/eventide-exposed.png)

![Dry shelter under the wave](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.4/docs/release/beta.4/images/eventide-shelter.png)

🌻