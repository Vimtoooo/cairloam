# 0015 Settlement state

Proposed 2026-12-21 for [settlement production](../specs/31-settlement.md). The host and solo world run one simulation on active ticks. An empty host and solo pause stop progress. Wall time would charge idle worlds and loaded-only machines would stop while exploring.

Use generator 16 and append material IDs. Earlier worlds keep their material limits. The meadow snapshot carries animal identity and timers. Derive hopper locations from terrain edits in coordinate order. Transfer directly between existing storage runs and furnace slots to avoid a second inventory or partially published transfers. A hopper only writes the first cabinet page to avoid unbounded automatic expansion. Revisit if large factories stall simulation or players need configurable capacity. Keep backups and matching desktop builds.

G3 keeps machines and mill batches with the shared meadow. Rebuild the machine index from edits and persist only active batches. A mill reserves one stone when work starts. Each exposed drive powers horizontally adjacent mills without batteries or wiring. Output needs space for both sand in one stack on the first page. Blocking removal until delivery prevents duplication or lost input. Revisit if players need to cancel jobs.
