# A feasible first version of Cairloam

Build the first release around one repeatable player story. The player creates a seeded world, walks across a chunk boundary, mines a resource, crafts an item, places a block, quits and returns to find the same world and inventory. That sequence exercises generation, collision, rendering, authority, item ownership and persistence. It gives the project a stronger test of its architecture than a large catalogue of decorative blocks.

These are independent design proposals informed by [the inspected build](minecraft-java-26.3.md). They do not require Minecraft's assets, binary formats, services or protocol.

## Decisions with the highest payoff

| Decision | Why it matters in Cairloam | How to verify it |
|---|---|---|
| Give one simulation owner the right to change the world. Feed it player intents through an in-process interface first. | Local play and later multiplayer can share placement, mining, drops and inventory rules. | Replay the same ordered intents against two fresh worlds with the same seed and generation version. Compare logical state for the same tick. |
| Store block states in chunk sections. Keep generated terrain and player edits distinguishable, and version the generator. | The world can grow as the player explores. Changes to generation otherwise risk seams or lost constructions. | Edit the edge of a chunk, unload it, approach from the other side and reload the save. Verify both the block and the adjacent face. |
| Derive section meshes from world data. Build visible faces first, then budget rebuilds and uploads across frames. | A single placement near a border can change the visible geometry of two sections. Long rebuilds feel like input lag. | Measure frame-time percentiles while crossing a boundary and placing or removing blocks. Check stale background jobs cannot overwrite a newer mesh. |
| Separate stable content identifiers from runtime numeric indices. Define items, recipes, loot and milestones as records. | Adding a material or reordering a registry must preserve old inventories. One event can drive several systems. | Add a material to an ingredient group, craft with it, then reload an older save after changing registration order. |
| Save world metadata, changed chunks, player state and milestones with explicit schema versions. | A successful save must preserve both sides of an action such as removing a block and awarding its item. | Interrupt a save between writes. Recovery should select a consistent generation and neither duplicate the item nor lose both block and item. |

## The first five systems

1. **World model and terrain.** Define integer block coordinates, including negative coordinates, chunk addressing and a stable seed-to-terrain function. Start with a small original block catalogue and a single landscape. Keep a border strip from each neighbor available to the mesher.
2. **Movement and interaction.** Implement fixed-step movement, gravity, collision shapes and a camera raycast. Let the simulation check the intended target, reach, tool and player occupancy before changing a block. Have it issue a single result that inventory, audio, particles and rendering can consume.
3. **Streaming and presentation.** Track visible and actively simulated chunks independently. Prioritize chunks near the player. Make rebuild work cancellable or discard obsolete results by revision. Add an original sound and a visual response to a strike so feedback remains clear at low frame rates.
4. **Items and progression.** Implement a stack, inventory slots, one tagged recipe, one drop rule and one event-driven milestone. Treat moving or crafting items as a complete inventory operation. A milestone records its criteria once even if the same resulting event is delivered twice.
5. **Persistence.** Include world and generator versions, the seed, dimension identity, changed chunks and a stable player identifier. A small first implementation can commit these records in a single transactional store. Test create, save, load, interrupted write and schema upgrade before introducing separate region files or a hosting service.

## Multiplayer and scope

After the local loop is dependable, move the simulation owner into a second process. Begin with two clients observing the same block. Give each action a sequence, send authoritative block and slot changes, and limit chunk traffic to each player's neighborhood. The decisive test is two clients mining the same block at once. Both must converge on the same world, with exactly one eligible drop.

Fluid propagation, redstone-like circuits, mob AI, automation and cross-dimension travel each introduce different scheduling or persistence problems. Pick one only after the first loop works. For example, start fluids with a queued neighbor update and a fixed amount of work per tick. A future creature can use a few goals and short-lived memories. Reproducing the original's complete behavior, network compatibility or hosting ecosystem is a separate project whose effort this inspection cannot quantify.
