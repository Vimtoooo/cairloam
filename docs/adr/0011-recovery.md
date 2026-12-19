# 0011 · Recovery and hit feedback

Proposed 2026-12-19 for [Stage F](../specs/27-survival-accessibility.md).

The host calls playerStep once for each connected seat. Count recovery there so elapsed wall time, clock jumps and absent seats cannot earn health. Reusing the hunger counter would couple eating and Slow mode to healing. Persist one unsigned short per food-enabled player after food, validated below 1,200. Solo formats 20 and 21 and shared 0x434D3511 and 0x434D3512 distinguish ordinary and rules-bearing layouts respectively. Pre-food worlds retain their layouts. Older saves start at zero and older builds cannot reopen upgraded saves.

Health deltas alone miss armor and respawn. Propose transient sequenced source and outcome data in desktop protocol 11. Keep the compact protocol and saves independent. Revisit if simultaneous hits or delayed snapshots require a queue. Test reverse joins, stale events and interrupted saves before release.
