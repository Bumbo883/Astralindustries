# Implementation status - Beta 2

- Approved candidate dev2 SHA-256 838FD900C58D94D49FB47204BFB7C0E6FA14A60151369D20D3ABBFC96F7EB42D. Base official Beta1 commit aa668037b9a17e876c95f56cd333777e636869d3.
- Player feedback scope: direct manual recipe lookup and navigation-data tutorial; missing translations; shared catalog visibility (145 scenery items, 205 creative display entries); 6 new navigation-data and 3 armor icons; Sun/Moon apparent scale and common starfield rotation in Overworld.
- 153 required GameTests; native and 199-JAR integration tests: 124 recipe outputs available in creative + JEI, 220 matching checks zero conflicts, 19,774 recipes/137 Astral; EN/PT UI, actual clicks, old QA save one manual and same MKV logical identity. Real fixed-clock Sun/Moon/eclipses and two distant-celestial screenshots.
- Existing gameplay recipes/protection, registry IDs, worldgen, drops, astronomical schedule and other dimensions unchanged. Full organic survival, simultaneous dedicated MP and comparative benchmarks remain Beta validation work.

# Implementation status - Beta 1

- First approved Beta milestone: native Field Manual, 31 pages across six chapters, 98 reference recipes, English and Brazilian Portuguese, searchable index and custom notebook UI.
- Approved candidate dev4, SHA-256 3019A7F99FF81E33426E6C01F88050A86C866BCF22815366CE84CA5AB5094CE7. Base Alpha38 official commit 7cba19e4866630055744202024b61ef6c63f4cb9.
- First grant, respawn request, inventory/offhand and pending grant checks, optional replacement recipe (book, copper ingot, paper). No dependency on GuideME/Patchouli.
- Candidate QA: 153 required GameTests, real native Survival replacement crafting and manual opening, real PT/EN UI, old-save migration. Fullpack 199 JARs (including QA harness), 19,774 recipes, 137 Astral, 220 checks, zero conflicts, 21 KubeJS scripts loaded. Native extraction and fullpack matching are separate proofs.
- No new planetary or automation mechanics, no claim of full fresh-world survival, simultaneous dedicated multiplayer or performance certification. Further Beta scope requires approval.

# Implementation status - Alpha 38

- Active official release: 0.9.0-alpha.38; active source folder Astral-Industries-0.9.0-alpha.25; base official Alpha37 commit 883723589b3d8ac592f6ccb462a936a969c88c0b.
- Approved final candidate: dev5 SHA-256 852FEB3CF47EC186BE56DC2F53781605024FFE6D2523F20BB934CB7D7D052FF4. Official JAR SHA-256 B88B997CC98934F1D50FCFB684870583CAA4AE8C3AD9CE55F6D915EEF2AE0BCB; 8,247 file entries compared, only META-INF/neoforge.mods.toml changed version.
- A09 scoped: cosmetic solar eclipse, lunar eclipse and meteor shower in Overworld; persistent server calendar, observatory forecast, optional client visual effects, no economy/damage/world-clock/gameplay light changes. Original planetary skies and Eventide waves preserved.
- Fix verified: Eventide accepts valid registered/requested pad and searches bounded nearby safe surface when original berth is obstructed or occupied; no destructive platform placement, reject preflight without fuel debit. Real T6 round trip with obstructed center, exact 80/40/0 reserve, full health.
- Fix verified: Assembly and Rest preserve exact stored FE on item (2M/8M capacity), no owner, inventory or active operation portable. Actual Survival two break-and-replace cycles per station. Fixed open airlock particle alias.
- 152 required GameTests; native real scenario tests plus 199 JAR fullpack smoke, 19,773 recipe entries, 136 Astral, 219 matcher checks with zero collisions; 21/21 KubeJS scripts, 0 failures. Existing QA MKV identity, resource module, personality and five-part history preserved. Fullpack mipmap lowering external; native mipmap4.
- Alpha feature scope closed by Lucas; broader astronomical features deferred. Beta refinement, comprehensive multiplayer/dedicated testing, full fresh-world Survival, comparative performance and remaining documentation are not claimed finished. First planned Beta milestone is native bilingual field manual; implementation gated by explicit scope approval.
- Match versions across client/server and back up saves before updating.

## Previous Alpha37 checkpoint
# Implementation status — Alpha 37

- Active release candidate: 0.9.0-alpha.37, active source folder `Astral-Industries-0.9.0-alpha.25`; base Alpha36.3 commit cbe34ce.
- A07/A08 (EH0–EH9): Eventide, T6 exclusive cinematic and round trip, colossal waves, five unique facilities and parts, A.R.I.S. MK I–V with seven functional modules, energy, recovery, optional dialogue and post-expedition mining.
- Final validated candidate: dev72, SHA-256 C7CC561E96C00C0D8336F4C049B30968309C87E34287FC730D3652D67B25E49B.
- Exact candidate: 149 GameTests; real isolated T6 round trip, wave damage/cover, facility persistence, finite-sector missions, alternate recipes, native/fullpack item automation and identity/settings migration.
- Fullpack 199 JARs including QA harness; 19,773 loaded recipes, 136 Astral recipes, 219 match checks without collision; 21/21 KubeJS server scripts loaded without errors.
- Candidate limitations: scenario fixtures are disclosed; not a complete fresh-world survival run or simultaneous two-client playtest. Comparative performance gates remain pending. Fullpack mipmap lowering is from external textures.
- Approved visual assets: Eventide landscape/black hole, cinematic, waves, installations, A.R.I.S. model, stations and interfaces. Release gallery includes only actual gameplay screenshots.
- Roadmap: Eventide and A.R.I.S. feature expansion complete for this release; A09 wider astronomical events and VO14/A10 final gates remain separate. Do not imply Beta approval.
- Combat, personal carrying inventory, and AE2/RS-specific integration remain outside Alpha37.
- Previous A03–A06 implementation history retained in IMPLEMENTATION_STATUS_ALPHA26_ARCHIVE.md.
- Backup worlds and match client/server versions before updating.