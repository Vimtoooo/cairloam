# 0019 Shared travel and landing state

Proposed on 2026-12-28 for [F80 through F84](../specs/38-river-expeditions.md). The owner approved the feature scope. The [single-seat design](0018-skiffs.md) reserved an absent pilot's hull. This would strand a passenger.

Keep both rider identities with the hull. The host accepts the invitation, promotes a passenger on pilot departure and moves both riders with the hull. A freight box uses the rear seat exclusively. A transfer changes the hull and the cart in one host action. Independent player copies could duplicate freight or allow two pilots.

Store the last pier and mooring state with the hull and symmetric destinations and arrival ticks with the rails. A save while moored must keep its arrival state. An audio listener starts at the current tick so restoring a save does not replay old bells. Casts belong to the active session and clear on disconnect. Persist fish in inventory only.

Generator 24 derives wrecks from the existing river geometry before applying edits. Keep the wreck and chest visuals outside the terrain so they cannot dam a channel. Save the six possible claim bits in the unused upper bits of the meadow patch count, which is bounded at 256. Freeze site ordering for this generator. Old generators create no wrecks. The shared desktop protocol is 37 at the top of the stack.

Revisit if the patch limit exceeds 511, if more than six wrecks are needed, if the terrain rules change or if dynamic cargo needs more than one stack. Recheck cold reconnects and atomic saves before changing seat ownership or arrival detection.
