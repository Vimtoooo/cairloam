# Current state

**Phase:** Milestone 1 started with owner approval, 2026-11-28.
**Method checked:** Three supplied reference documents. Fingerprints and English summaries are in the [method note](method.md).

- **Completed:** Established the single-agent workflow, product brief, decision record and documentation check. Existing M1.1 coordinate research is complete. The [roadmap](roadmap.md) is the story board.
- **M1.2:** The [Godot/GDScript prototype](../prototypes/godot/README.md) is on `main` ([PR #2](https://github.com/Vimtoooo/cairloam/pull/2)). Headless and RTX 3050 replays passed six coordinate cases and eight inventory checkpoints and restored the same block edits and player position after restart.
- **Java progress:** The [playable Java/libGDX candidate](../prototypes/libgdx/README.md) passed headless and RTX 3050 replays with identical coordinates, inventory checkpoints and final position. Restart restored both edits. A pre-commit process interruption recovered the baseline.
- **RTX comparison:** Both packaged candidates passed the trip and restart. Java had one interval over the frame budget per run, Godot had eight. Godot's median trip peak was 205.25 MiB and Java's was 247.02 MiB. See the [measurements and method](benchmarks/first-trip-comparison.md).
- **Scope:** The owner set aside integrated-graphics qualification on 2026-11-28. The [dedicated-GPU decision](adr/0001-stack.md) makes the RTX 3050 the current Windows test adapter.
- **Packaging:** [Clean builds and cross-build restarts](benchmarks/first-trip-clean-builds.md) passed for both candidates. The Godot packs were byte-identical. Java's application JAR had matching entry contents and differing timestamps.
- **Next:** Test background CPU mesh preparation from a stable world snapshot with final installation on the render thread. The [delayed-completion check](specs/01-first-trip.md#research-informing-the-rendering-test) passed in both packaged clients with controlled delivery order. The stack decision remains proposed.
- **Verification:** Both candidates passed the trip and interrupted-save recovery. The [RTX movement-tick and visible-edit comparison](benchmarks/first-trip-comparison.md#movement-ticks-and-visible-edits) passed three measured trips per candidate. An intentionally stale mesh failed the pixel check.
