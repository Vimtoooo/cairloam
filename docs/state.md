# Current state

**Phase:** Milestone 1 started with owner approval, 2026-11-28.
**Method checked:** Three supplied reference documents. Fingerprints and English summaries are in the [method note](method.md).

- **Completed:** Established the single-agent workflow, product brief, decision record and documentation check. Existing M1.1 coordinate research is complete. The [roadmap](roadmap.md) is the story board.
- **M1.2:** The [Godot/GDScript prototype](../prototypes/godot/README.md) is on `main` ([PR #2](https://github.com/Vimtoooo/cairloam/pull/2)). Headless and RTX 3050 replays passed six coordinate cases and eight inventory checkpoints and restored the same block edits and player position after restart.
- **Java progress:** The [playable Java/libGDX candidate](../prototypes/libgdx/README.md) passed headless and RTX 3050 replays with identical coordinates, inventory checkpoints and final position. Restart restored both edits. A pre-commit process interruption recovered the baseline.
- **RTX comparison:** Both packaged candidates passed the trip and restart. Java had one interval over the frame budget per run, Godot had eight. Godot's median trip peak was 205.25 MiB and Java's was 247.02 MiB. See the [measurements and method](benchmarks/first-trip-comparison.md).
- **Next:** Capture the same trip on a verified Iris Xe rendering device. Both clients again reported NVIDIA with the per-app power-saving preference. Use an Iris-driven display configuration or an Iris Xe machine. The [stack decision](adr/0001-stack.md) remains proposed.
- **Verification:** The Godot headless regression, both packaged trip checks and [Godot interrupted-save recovery and retry](../prototypes/godot/README.md#interrupted-save-recovery) passed. The [RTX movement-tick and visible-edit comparison](benchmarks/first-trip-comparison.md#movement-ticks-and-visible-edits) passed three measured trips per candidate. An intentionally stale mesh failed the pixel check. Minimum-hardware qualification is the remaining performance check.
