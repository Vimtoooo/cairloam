# Current state

**Phase:** Milestone 1 started with owner approval, 2026-11-28.
**Method checked:** Three supplied reference documents. Fingerprints and English summaries are in the [method note](method.md).

- **Completed:** Established the single-agent workflow, product brief, decision record and documentation check. Existing M1.1 coordinate research is complete. The [roadmap](roadmap.md) is the story board.
- **M1.2:** The [Godot/GDScript prototype](../prototypes/godot/README.md) is on `main` ([PR #2](https://github.com/Vimtoooo/cairloam/pull/2)). Headless and RTX 3050 replays passed six coordinate cases and eight inventory checkpoints and restored the same block edits and player position after restart.
- **Java progress:** The [playable Java/libGDX candidate](../prototypes/libgdx/README.md) passed headless and RTX 3050 replays with identical coordinates, inventory checkpoints and final position. Restart restored both edits. A pre-commit process interruption recovered the baseline.
- **RTX comparison:** Both packaged candidates passed the trip and restart. Java had one interval over the frame budget per run, Godot had eight. Godot's median trip peak was 205.25 MiB and Java's was 247.02 MiB. See the [measurements and method](benchmarks/first-trip-comparison.md).
- **Next:** Capture the same trip on a verified Iris Xe rendering device. Windows routed both attempts here to NVIDIA. The [stack decision](adr/0001-stack.md) remains proposed.
- **Verification:** The Godot headless regression, both packaged trip checks and [Godot interrupted-save recovery and retry](../prototypes/godot/README.md#interrupted-save-recovery) passed. The [evaluation protocol](milestone-one-research.md#language-and-framework-decision) still requires simulation cost and edit-to-visible latency. Simulation tick cost on the shared route is the next independent measurement while Iris Xe qualification is pending.
