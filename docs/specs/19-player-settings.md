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
