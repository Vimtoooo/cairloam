# 0006 · Pick condition follows the player

**Proposed on 2026-12-14.** F1 keeps permanent upgrades while making maintenance useful. Terrain history cannot recover a player's wear because either seat can win a harvest and sharpening consumes inventory.

## Decision

Store successful uses since sharpening as one unsigned byte. Zero means sharp. Reject wear above the owned tier's capacity. [Mining](../specs/20-mining-depth.md) charges only after inventory accepts the harvest. Solo format 13 appends wear to the previous generator-specific payload. Shared format 0x434D350A stores it after each seat's pick flags. Older files start sharp. Atomic publication keeps condition, terrain and pack together.

The previous handshake used all six capability bits. A graphical client now sends the unused seat-three combination 0xff, version 1 and the usual request. Only this version receives personal wear after the pick flags. Older requests keep their frame layout. Use matching builds for the condition display. Old hosts cannot admit the new handshake, and older builds cannot reopen upgraded saves.

## Alternatives and review

Breaking picks risks exhausting early flint. Per-item condition would require changing the stack model. Revisit when tools can be traded or when supporting mixed-version desktop sessions. Test [contested stone](../../tests/FoodCheck.java) and [reverse-order reconnects](../../tests/SharedDesktopCheck.java) whenever the host or snapshot layout changes.
