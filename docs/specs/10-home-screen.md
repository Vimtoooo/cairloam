# Home screen and world selection

Launch `prototypes\libgdx\play.cmd` from the repository root to open Cairloam's meadow title screen. Navigate by mouse or use Up, Down and Tab to move focus, Enter to activate and Esc to go back.

**HOME-AC1.** Open with an empty disposable player directory. Render the meadow, reach the four title actions, return from a submenu and quit. Opening the title creates no world. Package the desktop client and run `python prototypes/libgdx/check_home.py` for the rendered fixture.

**HOME-AC2.** Create a named world with an optional seed. Mine, save and return to title, then Continue. Its edited cell and pack return. A second world with the same name and seed has independent progress. Existing first-trip and ridge files open in place. Esc closes an open pack before opening the pause menu.

**HOME-AC4, solo.** With a world locked, opening it leaves the picker available. Interrupt a menu save and the miner remains in the paused world. Fix the write failure and retry the same save.

**HOME-AC3.** Use Multiplayer to create or reopen a named meadow and choose seat A or B. Open another copy of the game, choose Join local host and select the other seat. Esc and Leave session release only the active seat. The owning title screen shows Rejoin and Stop hosting. After a confirmed stop both clients can reopen the same meadow in reverse seat order and recover the M5 state.

**HOME-AC4, multiplayer.** A failed connection, occupied seat or busy host port returns to the multiplayer picker with a retry path. Cancel Stop hosting and the other miner keeps playing. Confirm it and the other client returns to the title with an explanation. Closing the owning window requests confirmation.

**HOME-AC5.** Choose Settings to change look sensitivity or switch between windowed and fullscreen display. Preferences apply to solo and shared play launched through the menu. Relaunch the application and verify both settings in a fresh process. Settings live separately from world saves.

## Windows verification, 2026-12-06

From the repository root, package with `mvn -q -ntp -f prototypes/libgdx/pom.xml package`. The following checks passed on JDK 25 with the RTX 3050 laptop GPU.

- `python prototypes/libgdx/check_home.py` exercised mouse and keyboard selection, independent same-name and same-seed saves, legacy ridge progress, a locked file and a failed save followed by a successful retry. A fresh JVM restored fullscreen and mouse sensitivity. Two graphical JVMs exercised unavailable and occupied seats, a busy port, continued guest mining after the hosting player left, and a B-first restart.
- `python prototypes/libgdx/check_shared.py --rendered` passed the M5 mining race, retries, atomic recovery and two-window rejoin.
- `python prototypes/libgdx/check_replay.py --mesh-order` passed model, inventory, rendered boundary and interrupted-save regressions.
- `python scripts/check_docs.py` verified repository documentation links.

All saves were disposable. The rendered tests used scripted input. Human inventory usability and ridgeglass discovery remain separate playtests.
