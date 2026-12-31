# Builder's Expansion

The owner requested B1 through B7 together with Dynamic World after approving [PR #167](https://github.com/Vimtoooo/cairloam/pull/167). Use a disposable generator 30 expedition and protocol 45 on both desktops. The hammer is a built-in tool. See the [proposed save and simulation decision](../adr/0026-builders.md).

Press F7, hold a building material and aim at a surface. Left and right select a form. Enter builds it in the adjacent empty cell. F8 uses the piece under the crosshair even when the hammer is closed.

## Follow-up checks

- **B3-AC2.** Stack double doors with different materials or orientations. F8 must operate only the targeted section. With matching sections, a second player in either opening prevents both from closing.
- **B6-AC2.** Copy a furnished table and a lamp. With no torches the hammer should identify the shortage before printing. Supply the missing torch and print once. The copied table is empty and the original retains its item.
- **B7-AC2.** Edit an existing label. Escape restores the prior text. Space during entry must not jump. Shape and style keys stay in the hammer. Backspace outside the editor must not salvage a piece.

On 2026-12-31 [BuilderCheck](../../tests/BuilderCheck.java) reproduced unintended salvage on Backspace and a mismatched door toggling its neighbor. The packaged rerun passed after limiting salvage to Delete and pairing by material and facing. It also checked all four rotations, walking away from a chair, refunding the torch from an unlit fixture, preventing closure on a second player and reading a sign without replacing its text with a generic success notice.

The F7 panel reports the first missing ingredient, including torches. “Supplies ready” covers inventory only. Insert still checks the entire destination before charging. Escape cancels a label edit before the desktop pause menu handles the key.

## Original checks

- **B1-AC1.** Build stairs, slabs, fences, walls, pillars and arches. Test different materials and all sides. The same rotated boxes drive display, aim and collision. Leave room below an arch.
- **B2-AC1.** Use a chair to sit and walk away to leave. Deposit a single item into a table, bookcase, wardrobe or weapon rack. Use it again to recover the item after a restart. The rack refuses nonweapons. Occupied furniture resists dismantling.
- **B3-AC1.** Stack two matching double-door sections and open both together. Toggle a trapdoor, shutter or gate to admit water. Neither player can be crushed by closing a section they occupy. A transparent pane remains solid.
- **B4-AC1.** A hanging lantern, candle, chandelier or colored lamp consumes an additional torch. Toggle the light and compare the neighboring light level. Up selects a color. The fixture carries the color and the existing light grid carries brightness.
- **B5-AC1.** Page Up rotates. Page Down reshapes within the same lighting class. Delete salvages the original material once. Check refusal with a full pack.
- **B6-AC1.** Home and End select opposite corners of a design up to eight blocks per axis and 64 pieces. Insert builds from the minimum corner. The shared design persists and excludes contents. Only placed building materials and hammer pieces are captured. An obstruction or missing ingredient cancels the entire placement.
- **B7-AC1.** F6 starts a label of up to 24 letters, digits and spaces. Enter finishes it. Up changes color, Down changes stripes and F9 applies the style. Aim at a sign or banner to read it. Check a second seat before and after restarting the host.

[BuilderCheck](../../tests/BuilderCheck.java) runs through `python check_shared.py --rendered` from `prototypes/libgdx`. It also drives the F7 menu through label entry, placement and salvage selection. [PixelCheck](../../tests/PixelCheck.java) renders a row of fixtures with the menu open, checks the color strip and captures the hammer scene in its disposable output directory.
