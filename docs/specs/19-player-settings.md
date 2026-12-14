# F9 · Player settings and pause menus

The owner requested expanded settings on 2026-12-13 as the first Stage A feature. F2 audio belongs to this menu. Preferences stay on the local desktop in settings.properties. They never change a world file or the host protocol.

## Pause and navigation

- **F9-AC1.** Open Settings from the title, a paused solo world and a paused shared seat. Back or Esc returns one level at a time. Resume restores the same world and pointer capture. Esc closes an open pack first. Seeded and direct graphical joins use the same navigation.
- **F9-AC6.** Choose Restore defaults within a category. Cancel preserves all settings. Confirm resets only the open category.
- **F9-AC7.** Keep two seats connected while one opens Settings. The shared session continues with idle input. Only the local player's preferences change. The normal host-disconnect path still returns to title.
- **F9-AC8.** Save now from solo pause and remain paused. Block the temporary save path and retry. Show the failure and retain the world. Malformed settings recover independently under [HOME-AC10](10-home-screen.md#settings-recovery). A preference write failure keeps the session usable and reports the error.
- **F9-AC9.** Navigate the Controls guide and Settings by mouse, Tab, arrow keys, Enter and Esc. After adjusting a value retain focus on the same action.

Run the [desktop menu checks](../../prototypes/libgdx/check_home.py) after packaging. Use disposable preferences and worlds. A shared seat cannot save the host's world from this menu.

On JDK 25 the offline package, `python prototypes/libgdx/check_home.py` and `python scripts/check_docs.py` passed. The solo test checked time, identity and failed Save now. The guest remained connected while changing sensitivity.

## Camera and readability

- **F9-AC2.** In either mode change vertical field of view (50–110 degrees, default 70), sensitivity (50–200%, default 100%) and vertical inversion (default off). Resume and check projection and look direction. With hand bob on, reduced motion suppresses bob and softens swings while keeping mining progress visible. Reduced motion defaults off.
- **F9-AC4.** Toggle crosshair, coordinates, gameplay hints and control reminders separately. All default on. With all off, health, hunger, starvation and errors remain visible.
- **F9-AC5.** Exit and reopen with the same preferences directory. Check saved values and category reset isolation.

The packaged home checks passed with solo and guest camera changes, cancellation and confirmation of a category reset and restart. Visual comfort and HUD readability still need a player check.

## Audio and recovery

- **F9-AC3.** Master, effects and ambience start at 100% and move in ten percentage point steps between 0 and 100%. Multiply each channel by master. With ambience muted, nearby steps and material edits still play. Master mute silences both channels. Restore Audio defaults and check that muted footsteps never replay.
- **F9-AC8 continuation.** Load a nonfinite volume alongside a valid setting. Recover only the broken value. Block the settings destination with a directory, make a change and check the session value and warning. Restore the path and retry. The saved properties must match the active preferences.

The [material checks](../../tests/MaterialAudioCheck.java) exercise gain and sequence handling without a device. Ambient loops refresh even during solo pause. Short material effects sample gain on emission and stop on mute. Compare rain and nearby steps by ear in a separate player session.

## Integration evidence on 2026-12-13

On JDK 25, package with `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package`. Run these checks from the repository root. All passed with disposable fixtures.

- `python prototypes/libgdx/check_home.py` exercised direct seeded play and guest B via loopback with audio enabled, plus disabled-audio menu sessions, mouse adjustment, repeated Enter, Esc, restart, failed writes and recovery.
- `python prototypes/libgdx/check_shared.py --rendered` checked material gains and two-window reconnects.
- `python prototypes/libgdx/check_replay.py --mesh-order` checked restored edits and desktop agreement with headless play.
- `python scripts/check_docs.py` checked local links.

The rendered shared and replay runs preceded the startup constructor cleanup. The final home run covered both launch paths. Audible balance, physical mouse feel and readability remain player checks. Key remapping and advanced graphics remain outside this iteration.
