# Milestone 1 research and stack evaluation

## Coordinate convention

**Question for M1.1.** At position −0.1, which block owns the player, which section owns that block, and which local index identifies it? A disagreement between raycasting, collision, meshing and persistence can produce an edit that looks correct until the player reloads.

**Observed in the installed Java 26.3 JAR.** Read-only disassembly with Java 25 `javap -p -c` shows that `net.minecraft.core.BlockPos.containing(double,double,double)` floors each axis. `SectionPos.blockToSectionCoord(int)` uses an arithmetic right shift of four bits. `sectionRelative(int)` keeps the low four bits. `sectionToBlockCoord(int,int)` multiplies the section coordinate by 16 and adds the local index. `net.minecraft.world.level.ChunkPos.containing(BlockPos)` uses the same section conversion on X and Z for its horizontal chunk key.

**Proposed Cairloam contract.** Start with a 16-block section edge for the common benchmark. For each axis use `block = floor(position)`, `section = floor(block / 16)`, and `local = block − 16 × section`. Integer division in a candidate language may truncate toward zero. Test the mathematical result before optimizing. The same functions should serve collision, raycasting, generation, meshing and save keys.

| Position along one axis | Block | Section | Local index |
|---:|---:|---:|---:|
| −16.1 | −17 | −2 | 15 |
| −16 | −16 | −1 | 0 |
| −0.1 | −1 | −1 | 15 |
| 0 | 0 | 0 | 0 |
| 15.9 | 15 | 0 | 15 |
| 16 | 16 | 1 | 0 |

For every row check that `16 × section + local = block` and that the local index is between 0 and 15. Repeat on all axes. Place a block at X = −1 with its neighboring section unloaded, load X = 0, then approach from both sides. The edit must map to the same save key and the shared face must match occupancy.

## Research queue

The existing [gameplay traces](minecraft-gameplay.md) and [save inspection](minecraft-saves.md) establish starting evidence. Each open question below identifies what to inspect next and which design decision the answer informs.

| Priority and story | Minecraft question and evidence to seek | Application to Cairloam |
|---|---|---|
| Next · M1.2–3 | Follow one section from a border edit through dirty marking, section compilation and upload. Trace what happens if a newer edit arrives before compilation finishes. | Decide which neighbors to invalidate and how the render thread rejects obsolete geometry. Exercise it in the stack comparison. |
| Next · M1.3 | Trace one chunk's generation dependencies and inspect where seed, position and generator settings enter. Compare dependency ordering with the observed chunk statuses. | Decide what a worker needs as input and what must be versioned to reproduce a fresh chunk. Test reversed generation order. |
| Before M1.4 | Extend the existing mining trace through one denied action, one successful placement and the resulting client correction. | Specify the intent and result types. Verify that a rejected edit restores the visible block and leaves inventory unchanged. |
| Before M1.5 | Follow one crafting result from recipe match through ingredient consumption, remaining items and inventory-change criteria. | Decide who commits the slot changes and when progression receives the event. Test a full inventory and an insufficient stack. |
| Before M1.6 | Trace the player save and changed-chunk write paths separately, including backup selection on load. The presence of previous files alone does not prove atomicity across records. | Specify a recovery contract for world edits plus item changes. Exercise failure before and after commit on a disposable Cairloam save. |
| Before M2–5 | Investigate light propagation across an unloaded edge, activation ranges for creatures, then chunk tracking and reconnect behavior. | Give each later milestone a targeted investigation as it enters planning. Optimize against a measured player-visible problem. |

## Language and framework decision

**Decision to make in M1.2.** Choose a language, runtime and engine or framework together. Evaluate two credible options with the same workload. Before shortlisting, record target platforms and minimum hardware, the team's language experience and distribution constraints. Windows desktop is a provisional benchmark target because this is the available development environment.

**Shared workload.** Use a fixed seed, a recorded camera route across zero, the coordinate vectors above, and the same world dimensions, visibility radius, resolution and mesh strategy. Traverse the route while requesting chunks and editing border blocks. Save, reload and replay the inputs against a headless simulation. Keep candidate spikes disposable. Reuse the scenario and results even if the production code takes another form.

| Proposed weight | Question | Evidence to retain |
|---|---|---|
| 35% performance | Does continuous streaming or mesh upload interrupt play? | Release-build frame times at p50, p95 and p99, simulation tick time, peak memory and worst edit-to-visible latency. Record hardware, versions and settings. Warm up, run the same route three times, and report variability. |
| 25% simulation integration | Can one authority own state while workers build meshes and presentation consumes accepted results? | Headless replay gives the same logical world and inventory as the client run. A delayed mesh cannot overwrite a newer revision. Record thread and engine constraints. |
| 20% feature coverage | Which facilities are usable for this game? | Exercise mesh creation, background work, input, UI, audio, packaging and profiling. Identify networking and persistence support. Distinguish built-in, third-party and custom work with an example or official reference. |
| 10% development workflow | Can the team diagnose a dropped frame, add a block and ship a build without excessive friction? | Record edit-to-play time, debugger and profiler experience, build steps and team familiarity. |
| 10% distribution and upkeep | Can we distribute client and headless builds on the intended platforms and maintain dependencies? | Verify current official platform support, license terms, plugin dependencies and build reproducibility when comparing candidates. |

Agree on the reference hardware, performance budget and required platforms before benchmarking. Record each candidate's raw measurements and score each category from 1 to 5 with a reason. Calculate the weighted mean. A candidate must pass the coordinate checks, save round trip and authoritative replay, and support the required platforms. If the highest score changes when plausible weights change, document the deciding trade-off before adopting the stack.

**Decision record to complete after the spikes:** candidate versions, benchmark configuration, measurements, failed checks, integration effort, selected stack, reason for selection and the condition that would justify revisiting it. All weights, section size and benchmark platform above are provisional planning choices.
