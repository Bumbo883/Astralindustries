# Beta 1 — The Astral Field Manual

The first Beta milestone introduces a native in-game guide to Astral Industries, from your first industrial machine to A.R.I.S. MK V. The existing space exploration and industrial progression remain unchanged.

## The Field Manual
- 31 pages across six chapters, available in English and Brazilian Portuguese.
- Learn the first machines and power networks, fuel and rockets, planetary exploration and survival, orbital logistics and remote mining, Dyson engineering and dark energy, and Eventide and A.R.I.S. development.
- A custom notebook interface with a searchable chapter index, page navigation, scrollable content and item icons.
- 98 reference recipes based on Astral's own recipe data. These are reference diagrams, not a live modpack recipe viewer; consult your recipe book or JEI for changes made by datapacks or other mods.
- No GuideME or Patchouli dependency. The manual is optional and does not gate progression.

## Obtaining the manual
- New players and existing players receiving it for the first time are granted a copy. Respawning without a manual requests another copy.
- Inventory and offhand checks prevent extra grants while a manual is already carried. If inventory space is unavailable, the grant waits rather than dropping or replacing items.
- Craft a replacement with one book, one copper ingot and one paper. The paper distinguishes this recipe from the Irons Jewelry guide in the tested integration profile.

## Validation
- 153 required GameTests passed, including grant, respawn request, duplicate prevention, full-inventory retry and recipe checks.
- The exact candidate was exercised in real Minecraft in both languages, including old-save migration, manual navigation and actual Survival crafting with all three ingredients consumed.
- Integration smoke: 199 JARs including the QA harness, 19,774 loaded recipes, 137 Astral recipes and 220 recipe-matching checks with zero collisions. Both guide-book recipes resolved independently, and 21/21 KubeJS server scripts loaded without errors.
- The fullpack matcher verified the replacement recipe; actual crafting-table extraction was verified natively. Organic progression from a fresh world through MK V, simultaneous dedicated multiplayer, and performance benchmarking remain Beta validation work.
- Back up your worlds before updating, and use matching client/server versions.

## In-game gallery

![Field Manual — Portuguese](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/field-manual-index-pt.png)

![Field Manual — English](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/field-manual-index-en.png)

![Coal generator recipe reference](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/generator-recipe.png)

![Searchable guide](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/search.png)

![Eventide chapter](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/eventide.png)

![A.R.I.S. MK V](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/aris-mkv.png)

![Replacement manual in the crafting table](https://raw.githubusercontent.com/Bumbo883/Astralindustries/v0.9.0-beta.1/docs/release/beta.1/images/replacement-crafting.png)

🌻
