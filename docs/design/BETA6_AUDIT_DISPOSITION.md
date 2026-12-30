# Beta 6 audit disposition

The Beta 5 audit was reviewed against the official commit and tested Beta 6 candidate. This note records intentional behavior and deferred investigations so static findings are not automatically treated as confirmed regressions.

- **Tier VI launch platform:** 1×1 launch/landing platform is intentional; the exterior clearance volume is independently enforced. Native Earth → Proxima b → Earth round trip and negative platform checks passed. Keep this contract unless the launch design is explicitly changed.
- **Cargo ownership:** local owner and dimensional checks are intentional. A dispatched cargo mission may return independently of the owner; remote dispatch/interaction is not implicitly authorized.
- **Europa airlocks:** west/east roles match existing generated structures, with two halves and flood locks. Beta 6 fixes accidental interaction across distinct stacked roles. Arbitrary N/S rotations are not part of the generated layout contract.
- **Asset references:** a model-only scan is not a safe deletion proof (e.g. petroleum flow is used by a Java renderer). Preserve art and atlas UVs until actual unused resources and measured cost are confirmed.
- **Industrial design:** the configured 1–1000 FE/t transfer range, Coal Generator fuel, pressure suit durability, ordinary non-hermetic conduits, canonical orbital receiver coordinate, and A.R.I.S. ownership/proximity/UI gates are current contracts; balance or new features require separate review. Circular Sun is intentionally permanent even when astronomical events are disabled.
- **Performance:** tank idle ticker, Europa cache, Eventide allocations, A.R.I.S. local lookup/wrappers and UI caching were revised. Energy route and pipe polling, sky/GPU lifecycle, model/atlas complexity and third-party ItemEntity collectors remain candidates for controlled profiling or reproducible interop tests. Do not assume a global FPS/MSPT gain from an allocation model.
- **JEI:** all five fixed fluid processes are displayed using shared production definitions; moving these processes to datapack JSON is a separate migration, not necessary for current discoverability.
- **Sound:** a one-machine-cue-per-chunk budget intentionally limits dense factory noise. Motor range and refuel cues were validated without replacing approved OGG files.

Validation: 157 GameTests and targeted native compatibility, Tier VI flight/audio and Eventide shelter/impact scenarios passed on the Beta 6 dev1 candidate. Full fresh-world survival, simultaneous dedicated multiplayer, full modpack regression and statistical performance comparison are not claimed.
