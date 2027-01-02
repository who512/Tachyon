# Tachyon

> **Tachyon**
>
> A standalone Fabric performance mod: all optimizations are implemented inside this mod,
> with no dependency on (or auto-detection of) Sodium / Lithium / Iris.

Supported versions: **Minecraft 1.21.8 / 1.21.9 / 1.21.10 / 1.21.11** (Yarn mappings, Java 21+)
and **26.1.2 / 26.2 / 26.3 / 26.4.1** (unobfuscated, Mojang names, Java 25+), Fabric.

---

## Features

| # | Feature | Side | Default | Description |
|---|---|---|---|---|
| 1 | Particle distance culling | Client | ON, 40 blocks | Particles beyond the configured distance are never spawned |
| 2 | Weather particle thinning | Client | ON, 0.65 | Rain / snowflake particles are probabilistically dropped |
| 3 | Entity render distance culling | Client | ON, 64 blocks | Entities beyond the distance are not rendered; the local player, camera target, other players, named mobs, vehicles/passengers and Ender Dragon/Wither are never culled |
| 4 | Block entity render distance culling | Client | ON, 64 blocks | Chests, signs, spawners, banners, beds... beyond the distance are not submitted for rendering; beacons (beam) are excluded |
| 5 | Leaves inner-face culling (experimental) | Client | ON | Adjacent same-type leaf blocks skip their touching faces (fast-leaves style); big FPS win inside tree canopies. Disable `leavesFaceCulling=false` if a dynamic-trees-style mod punches holes in foliage |
| 6 | XP orb merging | Server | ON | Cluster of XP orbs near players are merged into one, value is synced through TrackedData |
| 7 | Item stack merging | Server | ON, 1.0 block | Nearby item entities with the same item **and** components are merged into larger stacks up to max stack size |
| 8 | Merge worker threads | Server | ON, 2 threads | Snapshot on the main thread → O(n²) neighbour pairing on worker threads → validation & mutation back on the main thread |
| 9 | Idle item tick throttling | Server | ON, 48 blocks / 1:2 | Settled (on-ground, zero-velocity) item entities farther than N blocks from any player tick once every N ticks |
| 10 | Mob AI tick skipping | Server | ON, 48 blocks / 1:2 | Mobs with no player within range run AI only every N ticks |
| 11 | Global particle cap | Client | ON, 512/tick | No more than N particles are spawned per client tick; the rest are dropped |
| 12 | Sound throttling | Client | ON, 32/tick, 48 blocks | Positional sounds farther than the distance are skipped; at most N sounds are played per tick |
| 13 | Far mob hibernation | Server | ON, 128 blocks | Mobs farther than `entityHibernateDistance` from every player skip their whole tick (frozen) |
| 14 | Always-loaded chunks | Server | ON, radius 2 | Chunks within `alwaysLoadRadius` of each player are force-loaded (vanilla `/forceload` mechanism, entity-ticking) |

### On "hidden faces of mobs and blocks"

Vanilla already does hardware back-face culling and full-cube face culling, plus same-block hidden-face removal (glass/ice).
The remaining hidden faces — between non-full shapes (stairs, slabs, fences, connected glass of different types) and inside
mob models — would require a geometry-level chunk mesher / model occlusion pass, i.e. a renderer rewrite. Tachyon does
not touch the chunk mesher or the GL pipeline, so it stays compatible with other render mods.

## Compatibility

- All injections are `@Inject(HEAD, cancellable)`: no `@Redirect`, no `@Overwrite`, no GL state changes,
  so mods that also patch the same methods (e.g. Sodium/Iris or other optimizers) can coexist.
- Every feature has its own switch in `config/tachyon.properties`.
- **Sodium 0.8.0 for MC 1.21.11 is broken with Fabric API** (not a Tachyon issue): that jar declares
  `fabric-renderer-api-v1:contains_renderer` but ships without the FRAPI implementation, so Indigo backs
  off and `Renderer.get()` throws when a piston moves a block. Use Sodium **0.8.1+ (e.g. 0.8.15)**.
- Entity culling always skips: the local player, camera entity, other players, entities with custom names,
  vehicles/passengers and Ender Dragon / Wither.
- Block entity culling always skips beacons so beams stay visible from far away.
- Leaves inner-face culling (experimental) may conflict with mods that give leaves non-cube shapes
  (dynamic-trees style); set `leavesFaceCulling=false` if foliage shows holes.
- Far mob hibernation freezes mobs beyond `entityHibernateDistance` (default 128 blocks):
  farms / mob farms must stay inside that radius, or disable `entityTickHibernation`.
- Always-loaded chunks reuse vanilla forced chunks and are released on server stop; after a crash
  residual chunks can be cleaned with `/forceload remove all`. Keep the radius modest (2-6).
- If a future Minecraft version moves an injection target, `defaultRequire: 0` degrades it to a warning
  instead of crashing.

## Multithreading model

Merging is the only place where the mod does real parallel work, and it is split so that
**no Minecraft object is ever touched from a worker thread**:

1. **Main thread** — scans players' neighbourhoods (radius 32) and copies id / position / item-id
   into immutable `record` snapshots (`MergePlanner.Group` / `Snap`).
2. **Worker pool** (`Tachyon-Merge-Worker`, configurable `workerThreads`, 1–8) — runs the O(n²)
   proximity pairing on plain numeric arrays. No world, entity or item access.
3. **Main thread** — receives the plan on a later tick, re-fetches each entity by id, re-validates
   alive / distance / item equality, and only then mutates or discards.

At most one plan is in flight at a time; if the previous round has not finished, the next
submission is skipped instead of piling up.

### About parallel terrain generation

True multithreaded terrain generation (the C2ME class of mods) requires rewriting Minecraft's
chunk status machine and noise generators, which are stateful and not thread-safe. That is a
multi-week project with a high crash risk and is **not included** in this release. This mod's
threading is deliberately confined to snapshot → compute → apply so it stays safe.

## Commands

| Command | Description |
|---|---|
| `/tachyon status` | Print version and active switch state |
| `/tachyon stats` | Print merge worker statistics (rounds submitted / applied / merges / in-flight) |
| `/tachyon reload` | Reload `config/tachyon.properties` |
| `/tachyon reset` | Reset to factory defaults (`profile=custom` + all default values) and save |
| `/tachyon profile <name>` | Switch profile: `custom` / `performance` / `balanced` / `quality` |

## Optimization profiles

Set `profile=` in `config/tachyon.properties`, or run `/tachyon profile <name>` on the server:

| Profile | Meaning |
|---|---|
| `custom` | Use the per-key values in the config file (default) |
| `performance` | Tightest culling: distances 16-32 blocks, 128 particles/tick, always-loaded chunks OFF |
| `balanced` | Identical to the factory defaults |
| `quality` | Visual first: culling relaxed to 96-128 blocks; only merge/async (no visual impact) stay on |

While a preset is active the per-key values in the file are ignored — set `profile=custom` to
tune individual keys.

## In-game settings screen

Open **Options → Video Settings** (or **Options**, or **Sodium's video settings screen** if Sodium replaces it):
a **"Tachyon 设置..."** button is added at the bottom-left.
It opens a 4-page config screen (client render / client throttling / server merge / server ticks & chunks):
booleans are click-to-toggle buttons, numbers are draggable sliders. Every change is written to
`config/tachyon.properties` immediately. A **"重置为默认" (reset to defaults)** button sits above
"Done" on every page. `workerThreads` (and `asyncMerge` enabled at runtime) takes
effect after a restart.

## Configuration

Generated at `config/tachyon.properties` on first launch.

```properties
particleCulling=true          # client: distance-cull particles
particleMaxDistance=40.0
weatherParticleThinning=true  # client: thin rain/snow particles
weatherDensityMultiplier=0.65
entityRenderCulling=true      # client: distance-cull entity rendering
entityRenderMaxDistance=64.0
blockEntityRenderCulling=true # client: distance-cull block entity rendering
blockEntityRenderMaxDistance=64.0
leavesFaceCulling=true        # client: experimental fast-leaves inner-face culling
particleCap=true              # client: per-tick particle cap
particleMaxPerTick=512
soundThrottling=true          # client: per-tick sound cap + distance culling
soundMaxPerTick=32
soundDistanceCulling=true
soundMaxDistance=48.0

xpMerge=true                  # server: merge XP orbs
itemMerge=true                # server: merge item stacks
itemMergeRadius=1.0
mergeCheckInterval=20         # scan every N ticks

asyncMerge=true               # compute pairing on worker threads
workerThreads=2               # 1-8

itemTickThrottling=true       # server: skip ticks for far, settled items
itemTickMaxDistance=48.0
itemTickSkipDivisor=2
entityAiCulling=true          # server: skip AI for distant mobs
entityAiMaxDistance=48.0
entityAiSkipDivisor=2
entityTickHibernation=true    # server: freeze mobs beyond entityHibernateDistance
entityHibernateDistance=128.0
alwaysLoadChunks=true         # server: force-load chunks around each player
alwaysLoadRadius=2            # chunks radius, 0-16
debugLog=false
```

## Building

The wrapper uses **Gradle 9.9.4**. Two Gradle projects live in this repository:

| Project | Minecraft | Mappings | Loom | Java |
|---|---|---|---|---|
| root | 1.21.8 – 1.21.11 | Yarn | `fabric-loom` 1.17.21 | 21+ |
| `mc26/` | 26.1.2, 26.2, 26.3, 26.4.1 | none (jars are unobfuscated, Mojang names) | `net.fabricmc.fabric-loom` 1.20.2 | 25+ |

```bash
./build-all.sh                  # build all 8 supported versions into dist/
./build-all.sh 26.4.1           # build only the listed versions

./gradlew build                 # root project, default Minecraft 1.21.11
./gradlew -p mc26 build         # mc26 project, default Minecraft 26.4.1

# override versions:
./gradlew build -Pminecraft_version=1.21.10 -Pyarn_mappings=1.21.10+build.3 -Pfabric_version=0.138.4+1.21.10
./gradlew -p mc26 build -Pminecraft_version=26.2 -Pfabric_version=0.161.2+26.2
```

Version switches live in `gradle.properties` (and `mc26/gradle.properties`); version-specific code is
isolated in `src/compat/<mc_version>/`:

- 1.21.x: `McCompat.java` (`getWorld()` in 1.21.8 vs `getEntityWorld()` in 1.21.9+),
  `MixinBlockEntityRender*.java` (1.21.8 dispatcher vs 1.21.9+ manager),
  `tachyon.be.mixins.json`
- 26.x: `BeaconCompat.java` (`BlockEntityType.BEACON` in 26.1.2 vs `BlockEntityTypes.BEACON` in 26.2+)

## Requirements

| Component | 1.21.x | 26.x |
|---|---|---|
| Minecraft | 1.21.8 – 1.21.11 | 26.1.2 – 26.4.1 |
| Fabric Loader | ≥ 0.20.1 | ≥ 0.20.1 |
| Fabric API | required (see `build-all.sh`) | required (see `build-all.sh`) |
| Java | ≥ 21 | ≥ 25 |

## License and credits

MIT. All optimization code is written independently for this project. The feature direction
(distance culling, merging, tick skipping) was informed by publicly documented ideas from
Sodium / Lithium; no source code from those projects is copied or bundled.

- Note: Sodium is distributed under the **PolyForm Shield License** (source-available, not an
  OSI open-source license), and Lithium under **LGPL-3.0**. Copying their code into an MIT
  project would not be license-compatible, so this mod contains its own implementations only.

## Development Notes

- 1.21.x compiled against Yarn mappings; 26.x compiled against the unobfuscated jars directly
  (Mojang names, which differ from Yarn — e.g. `Mob#serverAiStep`, `ParticleEngine#createParticle`,
  `BlockEntityRenderDispatcher#submit`)
- Mixin configs use `defaultRequire: 0` — a missing injection target degrades to a warning
  instead of crashing
- All mixin targets were verified against the target MC jars with `javap`; server-side mixins were
  verified on running Fabric dedicated servers (1.21.11, 26.4.1, 26.1.2)
- History: v1.0.0 shipped without an `entrypoints` block in `fabric.mod.json`, so its
  `onInitialize()` never ran (config file was never created). v2.0.0 adds the entrypoint.
