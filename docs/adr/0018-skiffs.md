# 0018 Shared hulls and pilot identity

Proposed for [F79](../specs/37-skiff.md) on 2026-12-28.

A moored hull can be seen and used by both players. Keeping a boat in a personal inventory while it is afloat would require reconciling two owners when its original player leaves. A placed block would tie movement to integer coordinates. Instead, store continuous hull positions and pilot seat numbers once in the meadow shared by both players. A boat item becomes a hull on a successful launch and returns to inventory on recovery.

The host serializes moves and checks the aimed hull ID, stance and held stack before acting. A disconnected pilot keeps the seat until they return. The meadow uses a presence bit for the hull list so older files without hulls remain readable. Desktop protocol 32 accounts for the larger item catalog. No generator change is needed.

The single pilot rule leaves a boat reserved while its pilot is away. Revisit before [passenger travel](../roadmap.md#river-expeditions-proposal), especially if control can pass to another rider. Watch snapshot size at the 64-hull cap, overlap near tight banks and behavior when a waterway drains.
