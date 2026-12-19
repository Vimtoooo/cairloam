# 0012 · Personal expedition aids and cabinet lookup

Proposed 2026-12-19 for [F40 through F42](../specs/28-expedition-planning.md).

Journal progress belongs to the player. Store the active hint, shopping target and last-seen stock in the desktop pack for that session. Persisting them would require world and seat identity across reconnects. Querying live stock from the pause menu would expose changes at a distance. A session cache avoids both risks but forgets the plan on exit.

The existing chest response includes aggregate counts and only one ordered page. Remember a copy of totals and the label after a successful visit. Guessing page numbers from totals fails after manual moves. On physical reopening, use the existing signed page field with a negative material ID and the last seen container identity. A matching host finds the first occupied run for that material after its ordinary reach and terrain checks. Positive pages and page zero keep their existing behavior. Negative lookups cannot apply a move. Mismatched identity, missing stock or invalid lookup falls back to the first page. Protocol 11 packet sizes are unchanged. Older hosts clamp negative values to page zero.

The two-client check verifies hidden unopened stock, a page-two result, stale counts and a withdrawal by a teammate. Revisit if players need durable plans, if scanning fragmented storage causes stalls or if protocol negotiation changes.
