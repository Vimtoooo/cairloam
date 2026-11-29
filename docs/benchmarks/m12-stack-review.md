# M1.2 stack review, 2026-11-29

**Recommendation for owner review:** choose Java/libGDX for the Windows dedicated-GPU prototype. Both candidates met the first-trip correctness gates. Java had shorter stalls during traversal and editing. Godot used less resident memory, produced byte-identical clean packages and had the quicker edit-to-visible development loop in the single workflow trial.

## Acceptance results

The candidate sources were commit `423505c`. Two independent extractions of the same source archive per candidate were built on the same Windows host with Godot 4.5.1, libGDX 1.13.1, Maven 3.9.16 and JDK 25.0.5.1. All measured rendered processes identified the RTX 3050 Laptop GPU and driver 621.01. The owner reported no language preference or additional Windows distribution constraint. The dedicated-GPU scope is recorded in [ADR 0001](../adr/0001-stack.md).

| Shared criterion | Actual result |
|---|---|
| AC1 · Simulation parity | Both reached five stops, passed six coordinate vectors and eight inventory checkpoints, and restored both edits and player position. A diagnostic copy also recorded both edited cells, position, inventory, milestone and last intent at all eight checkpoints. All eight records matched exactly between headless and rendered execution within each candidate. Injecting a second ore award on the retried intent made the checker fail. |
| AC2 · Frame pacing | Three measured trips per candidate after a discarded warm-up. Godot exceeded 16.67 ms eight times in every run. Java exceeded it once, twice and once. Both exceeded the proposed budget during initial streaming. |
| AC3 · Peak process memory | Median of three trip peaks was 209.41 MiB for Godot and 250.79 MiB for Java. Each reopen ran in a fresh process. |
| AC4 · Movement tick | Godot took 627 ticks per trip and Java took 624. Per-run median wall time ranged from 104 to 106 µs for Godot and 3.6 to 4.1 µs for Java. The timer covers movement and collision before streaming. |
| AC5 · Edit visibility | All 18 measured edits changed the sampled terrain pixel. Worst acceptance-to-framebuffer-readback was 26.222 ms in Godot and 10.965 ms in Java. These timings include readback overhead. |
| AC6 · Clean build and cross-build saves | Both clients passed A → B and B → A restarts. Godot produced identical PCK bytes. Java produced different application JAR hashes. All 16 entry payloads and all 54 dependency JARs matched, and 15 ZIP timestamps differed. |
| Recovery and delayed mesh publication | Both recovered the committed baseline after process interruption before rename. Godot also passed its retry and subsequent restart. Both release clients rejected obsolete meshes after an edit and after unload/reload, then reopened the save with the other build. |

| Candidate and run | Frame p50 / p95 / p99 (ms) | Max frame (ms) | Trip peak (MiB) | Worst visible edit (ms) |
|---|---|---:|---:|---:|
| Godot 1 | 6.944 / 7.180 / 22.823 | 677.940 | 209.98 | 21.146 |
| Godot 2 | 6.942 / 7.138 / 21.860 | 627.664 | 209.41 | 26.222 |
| Godot 3 | 6.946 / 7.170 / 21.848 | 620.741 | 209.26 | 20.603 |
| Java 1 | 6.942 / 7.212 / 9.540 | 148.579 | 252.06 | 10.127 |
| Java 2 | 6.936 / 7.250 / 10.617 | 156.005 | 250.79 | 10.682 |
| Java 3 | 6.953 / 7.223 / 9.592 | 148.241 | 249.87 | 10.965 |

The [raw CSV archive](m12-423505c-samples.zip) contains ordered frame and movement samples, per-process memory peaks, and edit timings with the before/after RGB values. It includes the warm-ups and eight full checkpoint records per candidate. Across engines the logical fields matched and all position components agreed within 0.001 block. For reproduction use the [clean-copy procedure](first-trip-clean-builds.md#reproduction) at `423505c`, then the [frame, memory and edit procedures](first-trip-comparison.md) with `--memory` and `--profile` in separate captures. For cross-build checks run `mesh-order` on A and `reopen` on B, then `run` on B and `reopen` on A with fresh saves. Use each candidate's headless replay and recovery checker as the behavioral reference.

## Feature and workflow checks

- **Workers.** Each probe captured a 16 × 16 surface-height snapshot from the candidate world, started a worker, mined the boundary cell, then let a second worker generate the updated triangles. On the render thread, the existing publisher installed the new mesh before the first worker completed. Its sampled surface was at height 6, the delayed mesh's was at 7, and the publisher retained the newer model. This exercised two real workers and main-thread upload with a surface patch. The normal client still builds full columns synchronously. Run `python tests/spikes/m12/check_workers.py <godot-console> <jdk-home> <java-desktop-build-directory>`. [Probe runner](../../tests/spikes/m12/check_workers.py)
- **Audio, input and HUD.** The same probes advanced a silent WAV through Godot's WASAPI playback and libGDX desktop music playback. Speaker output was untested. Each candidate also rendered a new magenta block type in a disposable source copy. The test sampled its distinct color, simulated F5 through Godot's event queue or Java's input-polling interface, and verified the save and HUD confirmation. Physical keyboard and mouse usability still need playtesting.
- **Edit and debug workflow.** From writing the new block color to confirming its first rendered pixel took 3.65 s in Godot's editor launch and 5.28 s in Java's Maven package-and-launch path, one observation each. The two clean Godot import/export runs took 7.11 and 6.55 s. Java's offline package runs took 5.36 and 4.38 s. Both debuggers stopped in the save path. JDB displayed the call stack and resumed. The Godot console debugger repeatedly stopped at a persistent breakpoint under automation. A one-shot breakpoint in a disposable copy resumed and completed the save. Godot's script profiler identified terrain streaming, preparation and publication. A separate Java Flight Recorder run collected 29 execution samples and showed terrain code on sampled stacks. These diagnostic runs were excluded from performance scores.
- **Networking and persistence.** Godot provides scene-level multiplayer and transport APIs. libGDX provides HTTP and client/server sockets. Both spikes implement custom world state and file commits. Multiplayer gameplay remains outside M1. [Godot multiplayer](https://docs.godotengine.org/en/4.5/tutorials/networking/high_level_multiplayer.html) · [libGDX 1.13.1 network interface](https://raw.githubusercontent.com/libgdx/libgdx/1.13.1/gdx/src/com/badlogic/gdx/Net.java)
- **Distribution.** Godot has an official Windows export path and uses the MIT license, with engine and third-party notices to carry into distribution. libGDX supports Windows and uses Apache 2.0. The Java spike requires a runtime and native libraries. License and notice inventory for the final dependency bundle and installation on a clean player machine remain release work. [Godot Windows export](https://docs.godotengine.org/en/4.5/tutorials/export/exporting_for_windows.html) · [Godot license](https://godotengine.org/license/) · [libGDX platform and license](https://libgdx.com/)

## Weighted decision

These are reviewer judgments on the current prototypes using the [M1.2 weights](../milestone-one-research.md#language-and-framework-decision), on a scale from 1 (poor fit) to 5 (strong fit). Team familiarity received no adjustment.

| Category | Weight | Godot | Java | Reason |
|---|---:|---:|---:|---|
| Performance | 35% | 2 | 4 | Godot had recurring over-budget intervals and slower visible edits. Java also incurred an initial stall and used more memory. |
| Simulation integration | 25% | 4 | 4 | Both passed parity, recovery, stale completion and worker handoff. Full asynchronous streaming remains to be integrated. |
| Feature coverage | 20% | 5 | 4 | Both exercised the required local features. Godot also supplies integrated scene, collision and high-level multiplayer facilities. |
| Development workflow | 10% | 4 | 4 | Both supported the block change, debugging and profiling. Godot had the shorter iteration here. Java's debugger was easier to automate in this trial. |
| Distribution and upkeep | 10% | 4 | 3 | Both rebuilt and reopened saves. Godot produced identical packs with the same template. Java requires runtime packaging and timestamp normalization for identical JAR bytes. |
| **Weighted result** | **100%** | **3.50** | **3.90** | **Java leads under the proposed priorities.** |

Moving 15 percentage points from performance to feature coverage reverses the result to Godot 3.95 and Java 3.90. The deciding trade-off is measured responsiveness on the target machine versus integrated engine facilities. Revisit after full asynchronous meshing if representative streaming stalls converge, or if distribution or multiplayer priorities change. Owner ratification is the remaining M1.2 decision.
