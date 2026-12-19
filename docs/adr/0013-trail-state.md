# 0013 Trail equipment and landmarks

Proposed 2026-12-19 for [trail and restoration](../specs/29-trail-and-restoration.md).

Keep the existing bounded material catalog and append IDs so old slots retain their meaning. Use matching desktop protocols and keep the compact fixture separate. Retain the previous readers when adding durable fields. Older builds may reject upgraded worlds. Keep backups before upgrading.

Resolve navigation against existing personal survey data. Duplicating coordinates in a shared target registry risks leaking discoveries and retaining stale targets. Session selections reset on reconnect. Revisit this if players need persistent itineraries or mixed client versions.

## Draft storage

Food-enabled worlds with rules use solo 22 and shared 0x434D3513 for shield condition, timing and heading. Solo 23 and shared 0x434D3514 append restored observatory identities. Earlier saves start without those additions. Desktop protocol 15 sends the local shield and only the restored sites the recipient has visited.

Keep restoration separate from terrain edits. Regenerating a landmark could replace player construction. The host validates proximity and materials, tries the exchange on a copy and publishes the shared repair and personal inventory in the same checkpoint. A failure before replacement leaves the previous checkpoint authoritative. Revisit the site key if generator changes can move a landmark in an existing world.
