# Flowing water and swimming

On 2026-12-13 the owner selected flowing water. Generator 9 adds a seeded river near Z 29 and a lake near X 16, Z -32. Sources fill to Y 6. River current moves east. Flow is recalculated immediately through excavated cells up to six horizontal or downward steps from a source. It does not simulate finite volumes or flood natural caves beyond the channel. The range fits the existing eight-block mesh refresh margin.

- **WTR-AC1.** With seed 41027 check both sides of X 16 at the lake. Open a bank and dig down. Water enters both cells. Plugging the inlet drains the lower cell. The same terrain and edits determine flow for both players.
- **WTR-AC2.** Enter the river and drift without footsteps. In the lake float, hold Shift to dive, then hold Space and move toward the bank. Release on land and settle on solid soil.
- **WTR-AC3.** Open a generator 8 world. No water appears. Existing saves retain their original generator. Use matching builds for new terrain.

The offline package and [shore and current tests](../../tests/MaterialAudioCheck.java) passed. `python prototypes/libgdx/check_replay.py --mesh-order` passed the generation, route, recovery and mesh checks. Human underwater visibility and current feel are open.

## Surface control

**WTR-AC4.** The baseline desktop profile reached feet Y 8.175 above a lake whose surface is Y 7. From the lake bed, hold Space in open water for 150 ticks. Stay wet with the camera above water. Dive, then hold Space and move into the bank. A low overhang prevents the climb. Remove it and reach solid ground. [The current and shore checks](../../tests/MaterialAudioCheck.java) passed both cases.
