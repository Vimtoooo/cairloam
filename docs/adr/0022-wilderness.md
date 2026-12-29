# 0022 · Wilderness generation

Proposed on 2026-12-29 for [LW1](../specs/44-living-wilderness.md). Saves store edits over a generated base. Reclassifying old columns could change the blocks under a build. Use generator 27 and desktop protocol 41 so earlier desktop peers cannot reconstruct a different surface. Keep the save layout and use the stored generator on reopen.

Derive cover from absolute coordinates after river carving. Reuse existing heights and tree plots to preserve cave ramps and avoid seams between chunks. An independent height field would require retesting drainage and moving entrances. Keep existing materials for now. Revisit when regional harvests require distinct drops or snow needs to melt.

Before implementation, generator 26 produced sample hashes -4569627080643938681 for 7 and 5709830172438650780 for 41027. Both disposable saves held a stone edit at (-1, 7, 0) and clear descents from the [recorded entrances](../specs/43-underground-expansion.md#play-route).
