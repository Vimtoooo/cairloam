# 0021 · Underground sites and persistent rewards

Proposed on 2026-12-29 for the [approved Underground Expansion](../specs/43-underground-expansion.md).

The [cave generator](0020-deep-caves.md) owns the path, its branches and the protected floor. Moving a site could bury a returning player or regenerate loot. Freeze generator 25, derive the new sites from the same anchors in generator 26 and apply player edits last. A second independent tunnel generator could cut the ramp. Save individual block removals for seals and caches so partially completed puzzles resume from the terrain both players see.

The first approach installs up to six working rails into the existing freight system. A 64-bit discovery mask keeps removed tracks from regenerating. Its presence uses the high bit of the rail count. Eagerly populating every region would add hundreds of tracks to every initial snapshot. The existing 512-track limit still applies. Revisit when increasing world size or rail capacity.

Reserve one combat identity per region from 9,000,000 through 9,000,063. Persist guardian wounds while the actor is out of range. A cleared guardian remains defeated. Store Heartcoal in the sealed cache so a full inventory or a disconnect does not lose the reward. Local threats off permits the puzzle alone to unlock it. The owner approved the seven player outcomes. This peaceful route and the combat timings are implementation choices.

The armor byte keeps −1 for missing and 0 through 8 for legacy copper. Each new tier uses a band of 25 values, including broken condition. A separate array in the save would need a migration. Revisit before adding another tier or exceeding 24 uses. Protocol 40 keeps clients with earlier item, armor and encounter rules out of the session. Verify both seats with [UnderCheck](../../tests/UnderCheck.java) before future format changes.
