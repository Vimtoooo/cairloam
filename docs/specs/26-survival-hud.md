# Survival HUD and quick crafting

Requested 2026-12-19 following [Stage E](25-stage-e.md). A player should recognize danger at a glance and craft several stacks without repeated pointer trips.

- **HUD1.** In a fresh expedition the top-left text starts hidden. Press F3 twice to show and hide it. Crosshair, disconnect messages, recovery and the hotbar remain independent. Three original red hearts and six golden orchard fruit show actual health and food, with outlined empty units. A pre-food world shows no food meter.
- **HUD2.** Press J during play to read all personal path entries, then J to close. The existing pause journal offers details. Interface settings and the controls guide explain both keys. Ignore gameplay shortcuts while typing or using a pack or map.
- **MOVE1.** With an empty pointer, Shift-left-click a player stack in the pack, workbench or chest. Merge into matching stacks in the opposite section, then use empty slots from the top left. Leave any overflow in place. Ctrl+Shift-left-click sends a player stack to the open storage box. Shift-left-click a stored stack to retrieve it.
- **CRAFT1.** Shift-left-click a result. Repeat the same recipe until an ingredient runs out or a complete yield no longer fits. With real staged items, debit only the grid. With a recipe preview, debit the pack. Keep the pointer empty and prefer reserve space. Equipment is a single action. Normal clicks retain manual pickup.
- **CRAFT2.** The host validates the requested pattern, station and source and executes the batch once per intent. A changed grid, wrong station, held stack or full destination must never silently consume ingredients.

The [inventory reference](https://minecraft.wiki/w/Inventory) describes chest transfers and the [crafting table reference](https://minecraft.wiki/w/Crafting_Table) describes crafting the maximum possible amount. Cairloam uses a separate storage modifier to keep the requested player-row transfer available in a chest. These are original visuals and existing Cairloam recipes and quantities.

## Verification on 2026-12-19

Used JDK 25 with the [offline package and disposable desktop suites](25-stage-e.md#verification-and-handoff). The offline package, StageECheck, rendered replay, rendered shared clients, home, playtest and local Markdown checks passed. The first home run still sampled the tool warning at its former position. The revised [pixel check](../../tests/PixelCheck.java) verifies the new warning position and all nine meter centers for full, partial and empty states at 768 by 576.

- [Rendered inventory replay](../../tests/PackDesktopCheck.java) exercised the F3 and J toggles, a five-result staged craft with two surplus ingredients, and both directions of transfer with a chest open. The focused replay also verified Ctrl+Shift deposit and Shift retrieval at 1280 by 720.
- [Capacity checks](../../tests/StageECheck.java) verified no debit for the wrong station, a changed input source, an occupied pointer and a two-item yield with just one free space. A partially filled grid never silently consumes reserve materials.
- [Shared bench](../../tests/HomeDesktopCheck.java) verified 20 logs produce stacks of 32 and eight planks on the host with an empty pointer. The following sharpening and ordinary cooking actions still work. Desktop protocol 10 carries the source and batch flags in a craft request. Use matching desktop clients and hosts. The compact legacy test protocol and on-disk formats are unchanged.

Self-check only. Have a new player identify both meters without opening F3 and find the storage modifier without coaching. The quick journal leaves play live. Use Pause for the detailed path view.
