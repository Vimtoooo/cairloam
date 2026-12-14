# Progressive mining

The owner chose hold-to-mine on 2026-12-13. Hold the left mouse button over a block. The crack grows from the crosshair. Soil and leaves take 300 ms, stone, shale and cobalt take 800 ms, and other blocks take 500 ms. Tool and inventory requirements still apply at completion.

- **DIG-AC1.** Start on soil, release or aim elsewhere before completion. The next target starts fresh. No edit or reward occurs for the unfinished hold.
- **DIG-AC2.** In two windows hold on the same block. The host validates the ray during each hold request and publishes one break and one award. Disconnecting, losing contact for over 300 ms or replacing the block resets progress.
- **DIG-AC3.** Reopen an interrupted hold. Progress is transient. Existing console and replay commands still exercise individual committed actions.

JDK 25 offline packaging, [timing checks](../../tests/MaterialAudioCheck.java) and `python prototypes/libgdx/check_shared.py --rendered` passed. The crack is a screen-space indicator on the aiming point. Visual feel still needs review.
