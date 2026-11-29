# Current state

**Phase:** Milestone 1, approved 2026-11-28. M1.1 research is complete. M1.2 is in owner review.

- **Scope:** Windows desktop on the dedicated RTX 3050 Laptop GPU. The owner set aside Iris Xe qualification and identified no language preference or additional Windows distribution requirement.
- **Evidence:** The [full M1.2 check](benchmarks/m12-stack-review.md) on 2026-11-29 covered AC1–AC6, interrupted-save recovery, delayed mesh completion, background snapshot processing, input and HUD feedback, audio, build and debugging workflow. Java had shorter stalls and edits. Godot used less memory and produced byte-identical packs. Java JAR timestamps still varied. The ordinary clients still build terrain synchronously.
- **Decision requested:** Ratify or revise the proposed [Java/libGDX selection](adr/0001-stack.md). The weighted results are Java 3.90 and Godot 3.50. After ratification, record the owner's answer and begin M1.3 on the [roadmap](roadmap.md).
- **Reference:** The [method note](method.md) retains the workflow source summaries. Earlier candidate benchmarks and regression evidence are linked from the full review.
