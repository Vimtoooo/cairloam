# 0008 World expansion state

Proposed 2026-12-14. The owner approved the gameplay scope. The storage design awaits review.

The [original waterways](../specs/16-waterways.md) derive water from edits alone. Gradual drainage means identical edits can now have different wet cells. Generator 11 keeps the old generator paths and appends transient world state after the meadow. The host advances it once and sends complete state to matching clients. This avoids replaying world history after reconnect. A full snapshot costs bandwidth proportional to active state. Revisit delta encoding if large channels or exploration records cause stalls. Preserve old saves separately before trying new builds. See [acceptance checks](../specs/22-world-expansion.md).
