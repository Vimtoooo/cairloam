# Where Minecraft keeps a player's progress

For a recent Java Edition world on this PC, start at `%APPDATA%\.minecraft\saves\<world>\players\`. **A player's progress spans three records** tied to the same UUID. The world itself stores the consequences of play, including placed blocks and chests. Restoring an inventory file alone cannot restore a base.

| Question | Newer layout, relative to the world | Earlier layout found locally |
|---|---|---|
| Where did I log out? What was I carrying? | `players/data/<uuid>.dat` | `playerdata/<uuid>.dat`. Older local-world metadata can also contain an embedded `Data.Player` record. |
| Which advancement criteria have I earned? | `players/advancements/<uuid>.json` | `advancements/<uuid>.json` |
| How much have I mined, used or crafted? | `players/stats/<uuid>.json` | `stats/<uuid>.json` |
| Where is the terrain? | `dimensions/minecraft/<dimension>/region/*.mca` | Overworld `region/`, Nether `DIM-1/region/`, End `DIM1/region/` |
| Where are other entities and village points of interest? | Dimension-local `entities/` and `poi/` region files where populated | Equivalent directories under the earlier dimension roots, depending on the world's version |
| Where is shared world state? | `level.dat` and shared records under `data/`. Newer layouts namespace the shared records. | `level.dat` and `data/`, with a different division of world and dimension state |

## What the local files establish

* Read-only decoding of gzip-compressed Named Binary Tag (NBT) records identified `Inventory`, `EnderItems`, `SelectedItemSlot`, `Pos`, `Dimension`, `Health`, `foodLevel`, `XpLevel`, `XpP`, `XpTotal`, `abilities`, `recipeBook` and `DataVersion` across player records. A loader should read the data version before making assumptions about field names or optional fields.
* Advancement JSON samples from both layouts included criterion records and a completion flag. Stats samples contained categorized counters, including used, mined, crafted, picked up and killed across the samples. Both JSON formats had a data version. These answer different questions from the NBT snapshot.
* Seven readable current `level.dat` records identified last-saved versions 1.21.9, 1.21.10, 26.1.1, 26.1.2 or 26w14a. The three older-format records in that set contained embedded player data. The four newer-format records did not. None of those seven was labeled 26.3, so they are evidence of actual earlier saves alongside the 26.3 executable.
* World folders contained `level.dat_old` and some player directories had a previous `.dat_old` record. `PlayerDataStorage` exposes save, backup and load operations. A previous metadata file is useful for recovery, but it represents only part of the world. A coherent backup must include the world directory at a consistent point in time.
* World folders also contained `session.lock`. In ordinary use, let the owning game or server close the world before copying it for restoration. The analysis read existing records without opening a world in Minecraft.

The observed layout change agrees with Mojang's 26.1 release notes, which document the move into `players/` and the dimension-specific folders. A tool that always looks for top-level `playerdata/` will miss modern saves. [Mojang's Java Edition 26.1 release notes](https://www.minecraft.net/de-de/article/minecraft-java-edition-26-1)

## Which machine owns the data?

In local single-player, the integrated server owns the world under the selected game directory. In remote multiplayer, the authoritative world and player records belong to the host. A client's `servers.dat` is a server-list artifact, and the presence of `realms_persistence.json` indicates local Realms-related metadata. Neither is a substitute for a hosted world's save. This inspection recorded no player names, UUIDs, inventory contents, coordinates, server addresses or account credentials in the notes.
