# Material sounds

On 2026-12-13 the owner selected natural, understated sound and nearby footsteps. [Original synthesis](../../scripts/synthesize_materials.py) produces three mono variations per action and family. Planks share alder wood. Other materials remain silent.

- **AUD1-AC1.** Walk and sprint on soil, stone and alder. Each 1.8 grounded blocks produces a step on the current surface. Crouching softens it.
- **AUD1-AC2.** Mine and place those materials. Only changed cells sound. A miss, duplicate intent or blocked placement stays silent.
- **AUD1-AC3.** Race two clients for one soil block. Both hear one break. Joining with history produces none. Play continues without an audio device.
- **AUD1-AC4.** Walk past a partner. Their steps fade to silence at 16 blocks.
- **AUD1-AC5.** Push against a wall, jump and respawn. None creates a stride.
- **AUD1-AC6.** Return to title, reopen and check for lingering sounds or duplicate playback.
- **AUD1-AC7.** Reopen existing saves and repeat shared crafting and recovery with matching builds.

The optional 0x80 snapshot extension carries the latest stride per seat. Delayed polls skip intervening footsteps. No audio is saved. The original client layout remains available without the flag.

On JDK 25 the offline desktop package and `python prototypes/libgdx/check_shared.py --rendered` passed, including [headless event checks](../../tests/MaterialAudioCheck.java). Use the JDK bin directly on Windows so terminating a test process closes its host. Manual listening from Home, --seed and --join-world in disposable worlds remains open.

## Listening pass

**AUD1-AC8.** Repeat footsteps on soil, interleaving stone placements. Each action and material has independent variation history. Consecutive plays of the same cue must use different takes. [MaterialAudioCheck](../../tests/MaterialAudioCheck.java) passed 128 selections, plus a split-frame fade check. Enter cover, move past foliage and dive. Outdoor audio should fade smoothly and quiet underwater. Compare the mix on speakers and headphones after the discovery session. Listener feedback is pending.
