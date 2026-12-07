# M6 ridgeglass trail marker

The owner approved this single-player recipe slice on 2026-12-06. Build a recognizable landmark at camp from the mineral brought back from the ridge.

- **M6.1-AC1.** At a workbench, choose the trail marker pattern. Place one ridgeglass above one masonry. Taking the result spends both units once. Trying it by hand, omitting an ingredient or repeating the same intent produces no additional marker.
- **M6.1-AC2.** Place the cairn beside the bench. Its blue cap and stepped stone silhouette are visible across the meadow. Return to title and Continue. The marker remains in place and the ingredients remain spent. A carried, dropped or boxed marker also survives saving.
- **M6.1-AC3.** Change the workbench recipe data and reload the game. The displayed stencil, matcher, costs and result must agree with the new pattern.

Format 7 adds the marker to the material counts in solo packs, boxes and loose piles. The loader uses the previous storage widths for earlier formats. In the world the three courses of the cairn occupy one building cell.

## Author a workbench recipe

Edit the [workbench recipe catalog](../../prototypes/libgdx/content/workbench-recipes.json). Each row of the rectangular pattern runs from left to right. Use a material's in-game name for one unit and JSON `null` for an empty cell. Use up to three rows and three columns. Choose a distinct pattern and an existing material as the output. The bench shows the title, purpose, ingredient totals and stencil. Taking a matching pattern makes one output. Launch with `play.cmd` to repackage the edited catalog.

The shipped recipe stacks ridgeglass directly over masonry. Both fit in a translated pattern anywhere on the bench. The [rendered expedition](../../tests/TrailMarkerDesktopCheck.java) also runs with the same packaged Java code and a replacement recipe that requires soil, masonry and ridgeglass in a horizontal row.
