# 0020 · Cave terrain and lava

On 2026-12-29 the owner approved a foundation at Y = −64 for new worlds and retention of existing terrain. The implementation below is proposed for [D1 through D5](../specs/42-deep-caves.md).

Changing the existing generator in place could move a returning player’s floor, veins and stored edits. Generator 25 builds one ramp and branches per eligible 128-block region, independently from the seed and region origin. A region without a suitable dry entrance skips the ramp. The generator stops cuts at −61, above two complete stone layers and the foundation. Placed structures and edits take precedence.

Lava springs belong to the generator. Derive their bounded flow from open cells after a terrain edit. Water contact produces a normal stone edit at the host, so existing history and recovery also cover cooling. This avoids an independent saved fluid clock and a second stream of transient cells. The tradeoff is immediate redistribution when a path opens. Mining through a cooled source can release lava again. Bucket target identities reserve eight bits of vertical space.

Desktop peers use protocol 39 for the new catalog, depth and creature types. Older saves retain their generator and recorded health. The new capacity permits recovery to six. Revisit regional ownership if pools can reach another region, the edit radius if lava travels farther, and the lighting representation if the combined code no longer fits an unsigned byte. Retest with a shared restart and reversed generation order after any change to these boundaries.
