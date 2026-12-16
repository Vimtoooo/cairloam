# Stage C world expansion

On 2026-12-14 the owner approved four cumulative draft PRs. Use generator 11 with matching clients. See the [state proposal](../adr/0008-world-expansion.md) and [executable checks](../../tests/StageCCheck.java).

## F5 water

- F5-AC1. Dig from a lake or river across a chunk edge. Water advances one cell every six ticks up to 16 horizontal cells. A drop consumes ticks without consuming horizontal range. A sealed bank stays dry.
- F5-AC2. Close a dam during flow and reopen the save. Both seats should see the same residual water drain and refill after removing the dam. Older worlds keep the [original flow](16-waterways.md).
- F5-AC3. Inspect a stream from above and underwater. Check translucent surfaces, ripples and spray at a landing. Swim, dive and climb ashore.

The offline desktop package and StageCCheck passed the solo waterfall, save, drain and refill scenario. Visual review remains open.
