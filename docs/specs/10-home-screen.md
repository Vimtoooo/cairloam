# Home screen and world selection

Launch `prototypes\libgdx\play.cmd` from the repository root to open Cairloam's meadow title screen. Navigate by mouse or use Up, Down and Tab to move focus, Enter to activate and Esc to go back.

**HOME-AC1.** Open with an empty disposable player directory. Render the meadow, reach the four title actions, return from a submenu and quit. Opening the title creates no world. Package the desktop client and run `python prototypes/libgdx/check_home.py` for the rendered fixture.

**HOME-AC2.** Create a named world with an optional seed. Mine, save and return to title, then Continue. Its edited cell and pack return. A second world with the same name and seed has independent progress. Existing first-trip and ridge files open in place. Esc closes an open pack before opening the pause menu.

**HOME-AC4, solo.** With a world locked, opening it leaves the picker available. Interrupt a menu save and the miner remains in the paused world. Fix the write failure and retry the same save.

**HOME-AC3.** Use Multiplayer to create or reopen a named meadow and choose seat A or B. Open another copy of the game, choose Join local host and select the other seat. Esc and Leave session release only the active seat. The owning title screen shows Rejoin and Stop hosting. After a confirmed stop both clients can reopen the same meadow in reverse seat order and recover the M5 state.

**HOME-AC4, multiplayer.** A failed connection, occupied seat or busy host port returns to the multiplayer picker with a retry path. Cancel Stop hosting and the other miner keeps playing. Confirm it and the other client returns to the title with an explanation. Closing the owning window requests confirmation.

**HOME-AC5.** Choose Settings to change look sensitivity or switch between windowed and fullscreen display. Preferences apply to solo and shared play launched through the menu. Relaunch the application and verify both settings in a fresh process. Settings live separately from world saves.

## World seeds

- **HOME-AC6.** Open either creation menu. Leave the seed untouched, name the world and create it. Draw one signed 32-bit seed on submission. Show the chosen value in the pause menu and saved world list. Continue solo in a fresh process or restart hosting with B first. Both players see the same saved seed and edits. Opening or canceling a form never draws a seed.
- **HOME-AC7.** An explicit seed, including zero or a negative integer, bypasses the random draw. Surrounding spaces are ignored. Reject an invalid number, an out-of-range integer or a missing name before creating a library entry. A corrected submission still works.

On 2026-12-12, `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` and `python prototypes/libgdx/check_home.py` passed with cached dependencies. The [solo fixture](../../tests/HomeDesktopCheck.java) observed the actual random draw and compared it with the pause screen, library and a fresh JVM after mining one amber. It also checked cancellation, missing names, numeric overflow, a padded integer and zero. The [two-window fixture](../../tests/HomeSharedCheck.java) ran once with -9123 and once with the seed untouched. Both seats showed the host seed on pause and recovered the edit with B joining first. The check compares each saved world with its own draw, so coincidentally equal random numbers are valid.

Only the named creation menus changed. Existing generator versions, save formats and command-line defaults are unchanged.

## World picker recovery

- **HOME-AC8.** With a healthy save and unreadable world metadata in the same group, open the solo or host picker. Show the healthy entry, a count of unavailable worlds and the creation action. Reopen the healthy world with its original seed and edits. Preserve unreadable files. After metadata is restored, reopening the picker lists the recovered entry again.
- **HOME-AC9.** With a broken Continue reference, open Singleplayer. Offer the named worlds and Create world without guessing a replacement for Continue. Opening a healthy world by name restores the shortcut when the reference is writable. If updating the shortcut fails, show a warning and let the player continue in the selected world.

**Verification on 2026-12-12.** Before the fix, giving Slate an invalid seed removed the Continue action for Fern in the packaged game. With JDK 25, run `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` then `python -u prototypes/libgdx/check_home.py`. Both passed using disposable worlds. Fern retained its edit, Slate returned after restoring its metadata, and opening Fern by name recovered from a malformed shortcut. A directory occupying the shortcut path triggered a warning while Fern remained playable. Copper reopened with player B first beside a missing-seed entry for both typed and random seeds. These checks cover menu metadata only. They do not establish recovery of corrupted simulation data.

## Settings recovery

**HOME-AC10.** Launch with an invalid sensitivity and a valid fullscreen request, then repeat with valid sensitivity and an invalid display flag. Apply the valid preference. Use 100% sensitivity for malformed or nonfinite numbers and windowed mode for an unknown display flag. Keep the existing 50% to 200% bounds for finite numbers. Show the affected preference in Settings. Reading preferences leaves the file intact. Changing a setting successfully saves both effective values and clears the warning.

**Verification on 2026-12-13.** Before the fix, the packaged client launched windowed with `lookScale=invalid` and `fullscreen=true`. With JDK 25, `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` followed by `python -u prototypes/libgdx/check_home.py` passed after the fix. The [desktop check](../../tests/HomeDesktopCheck.java) launched fresh processes with disposable settings. Fullscreen survived invalid sensitivity, NaN produced a warning and an invalid display flag preserved 150% sensitivity. Each case checked file contents before and after increasing sensitivity and verified that the warning cleared. A file that cannot be parsed as properties still uses the existing file-level error path.

## Windows verification, 2026-12-06

From the repository root, package with `mvn -q -ntp -f prototypes/libgdx/pom.xml package`. The following checks passed on JDK 25 with the RTX 3050 laptop GPU.

- `python prototypes/libgdx/check_home.py` exercised mouse and keyboard selection, independent same-name and same-seed saves, legacy ridge progress, a locked file and a failed save followed by a successful retry. A fresh JVM restored fullscreen and mouse sensitivity. Two graphical JVMs exercised unavailable and occupied seats, a busy port, continued guest mining after the hosting player left, and a B-first restart.
- `python prototypes/libgdx/check_shared.py --rendered` passed the M5 mining race, retries, atomic recovery and two-window rejoin.
- `python prototypes/libgdx/check_replay.py --mesh-order` passed model, inventory, rendered boundary and interrupted-save regressions.
- `python scripts/check_docs.py` verified repository documentation links.

All saves were disposable. The rendered tests used scripted input. Human inventory usability and ridgeglass discovery remain separate playtests.
