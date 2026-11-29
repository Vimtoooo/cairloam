# Current state

**Phase:** Milestone 1, approved 2026-11-28. M1.1 research is complete. M1.2 is complete. M1.3 is complete. M1.4 is complete. M1.5 is ready to begin.

- **Scope:** Windows desktop on the dedicated RTX 3050 Laptop GPU. The owner set aside Iris Xe qualification and identified no language preference or additional Windows distribution requirement.
- **Evidence:** The [full M1.2 check](benchmarks/m12-stack-review.md) on 2026-11-29 covered AC1–AC6, interrupted-save recovery, delayed mesh completion, background snapshot processing, input and HUD feedback, audio, build and debugging workflow. Java had shorter stalls and edits. Godot used less memory and produced byte-identical packs. Java JAR timestamps still varied. The ordinary clients still build terrain synchronously.
- **Exploration:** The [M1.3 checks](specs/01-first-trip.md#m13-exploration-verification) passed in the Java world model and the rendered trip passed on the RTX 3050.
- **Boundary edits:** Both [M1.4 checks](specs/01-first-trip.md#m14-boundary-edit-verification) passed on the RTX 3050, including the neighboring face after a mine and collision after both columns reload.
- **Next step:** Verify M1.5 crafting from one and two ingredients, inventory consumption and the one-time milestone award. See the [roadmap](roadmap.md).
- **Reference:** The [method note](method.md) retains the workflow source summaries. Earlier candidate benchmarks and regression evidence are linked from the full review.
