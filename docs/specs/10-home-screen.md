# Home screen and world selection

Launch `prototypes\libgdx\play.cmd` from the repository root to open Cairloam's meadow title screen. Navigate by mouse or use Up, Down and Tab to move focus, Enter to activate and Esc to go back.

**HOME-AC1.** Open with an empty disposable player directory. Render the meadow, reach the four title actions, return from a submenu and quit. Opening the title creates no world. Package the desktop client and run `python prototypes/libgdx/check_home.py` for the rendered fixture.

**HOME-AC2.** Create a named world with an optional seed. Mine, save and return to title, then Continue. Its edited cell and pack return. A second world with the same name and seed has independent progress. Existing first-trip and ridge files open in place. Esc closes an open pack before opening the pause menu.

**HOME-AC4, solo.** With a world locked, opening it leaves the picker available. Interrupt a menu save and the miner remains in the paused world. Fix the write failure and retry the same save.
