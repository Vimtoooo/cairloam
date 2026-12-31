# 0025 · Terrain and impact compatibility

Proposed 2026-12-30 for the [field corrections](../specs/47-corrections.md). The owner requested removal of the original hillside hollows, less frequent structures, cave water and persistent displacement on contact.

Keep terrain generation tied to the save. Generator 30 skips the earlier hollow and its surface lowering. This also moves some riverbanks and trees. Rebuilding terrain in place could bury existing players and edits. Keep the teaching mine in its region for progression. Elsewhere roll one chance in five for a structured cave. Natural galleries can run along either axis and have recessed water. Revisit if field routes make the seal encounter too hard to find or ponds too predictable.

Use the same host clock for discovery and both fluids. A region mask distinguishes an initial reservoir from one that has started spilling. A complemented arrival count precedes the new mask so older nonnegative records remain readable. A global time delay would let a pool finish spreading before anyone reached its region.

Use protocol 44 on both desktops and the host. Optional fields on wounded entities and hare positions preserve motion and fractional locations. Recomputing knockback in the renderer would leave the collision body behind. Matching versions avoid misreading extended records. Older games may reject saves written by the new build. Revisit if mixed versions become a requirement.
