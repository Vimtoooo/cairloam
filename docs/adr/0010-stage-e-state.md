# 0010 Stage E world and player state

Proposed on 2026-12-16. The owner approved [gameplay scope](../specs/25-stage-e.md). The storage and simulation design remains a proposal.

## Context

[Stage D](0009-inventory-storage.md) stores the pointer, grid and locks by seat. [Stage C](0008-world-expansion.md) separates persistent world simulation from private surveys. Stage E adds multi-cell furniture, a shared clock jump, timed jobs, equipment, creatures and personal achievements. The starting versions are solo 18, shared 0x434D350F, desktop protocol 8 and terrain generator 11.

## Proposed decision

- Keep generator identity distinct from save layout and feature support. Preserve all existing IDs and generator paths. Introduce a versioned Stage E section in solo 19 and shared 0x434D3510. Use tagged, length-bounded records with per-record revisions. Reject duplicate, unknown required, invalid or truncated records before publishing. Add records only when used. Refuse saves containing unsupported gameplay state. Keep backups and publish atomically. No downgrade guarantee.
- Begin the desktop handshake at 9 with a required feature revision. Advance the revision on changes to the wire or content catalog. Reject mismatches before acquiring a seat. Leave compact protocol 2 for compatible legacy fixtures. Never allow a legacy mutation to bypass new rules.
- Start fresh Stage E worlds with the new feature set. Retain older worlds and inventory layouts through the existing readers. Keep pre-E gameplay and generation in legacy worlds. Offer an explicit new expedition for all features. Never inject terrain into an existing save. Use new generation revisions for F31 biome changes and F32 site placement, each preserving earlier seeds. Derive site keys from generator, seed, type and anchor. Emit the same footprint regardless of chunk order. Preserve edits and emptied-site records above generated defaults.
- Keep stable numeric material IDs below the existing terrain sentinel. Audit catalog limits, icon arrays, model and sound mappings, recipe keys, stack codecs, chest totals and world validation before enabling each material. Preserve existing pins. Use explicit stable IDs for new content and station-specific recipes. Reject ambiguous station patterns, unknown items and impossible progression chains. Keep equipment ownership and wear separate from stackable items.
- World records hold the difficulty and resolved rules, bed and furnace identities, single-batch furnace jobs, cabinet labels, looted sites, crops, active creatures and recovery caches. Seat records hold the bound bed identity and location, tools, armor, guard and journal. Keep pending sleep votes ephemeral. Store device preferences separately. Add F36 journal event hooks alongside the actions they observe. Do not award achievements before F36.
- Route each command through one host or solo validation path. Check seat, intent, reach, target identity, expected slot tokens and capacity. Commit all inventory, world and progress changes together before acknowledging. Resend authoritative state on rejection. Keep creature simulation, world clocks and furnace jobs on the authority. Send only changed public entities near the client and the recipient's own private state. Rebuild from a fresh snapshot on reconnect.
- Separate daylight from elapsed simulation ticks. At unanimous sleep, set daylight to dawn once, refresh lighting, weather and patrol schedules, and leave elapsed timers unchanged. Do not replay thousands of physics steps. Never process elapsed wall-clock time while the world is closed.

## Draft implementation

On 2026-12-19 the draft stack uses solo format 19, shared format 0x434D3510 and desktop protocol 9. The architecture remains proposed. Use a fresh generator 14 world for all ten features. Managed earlier worlds start with Standard and retain their generator. Only features available in the original terrain apply. A custom preset never injects missing terrain or wildlife into older worlds. The test fixtures for standalone legacy protocols retain their earlier behavior.

The prototype writes ordered sections with validated counts and values. The header stores the rules for menu display. Shared snapshots carry the land section and the receiving seat's individual section. The host validates revisions for rule changes and restores the old values on save failure. This reuses existing checkpoint and snapshot code. It increases traffic as the world fills up. The proposed tagged sections, separate preset-definition version, negotiated feature revisions, spatial filtering and delta snapshots remain open. Review these before changing preset values, expanding the world or promising compatibility across Stage E builds. Use disposable data across intermediate drafts because they share format numbers while their layouts change.

## F33 world rules amendment

Proposed 2026-12-16 following the owner's request for presets and individual controls. Store a stable preset ID, preset definition version, six resolved values and a monotonic rules revision in each world. Derive the Custom badge by comparing resolved values with the saved preset version. Retain old preset definitions for display. Only an explicit reset or preset choice adopts newer tuning. A missing record on an older save loads Standard with original generation constraints. Reject invalid enums or unsupported revisions before applying any values.

Allow only the local solo owner or hosting process to submit a complete replacement with the expected revision. Seat order does not convey authority. Validate and checkpoint the replacement and its immediate effects atomically. Process the change between simulation actions so one death resolves under one revision. Deliver the effective rules and revision on join, reconnect and successful change. Ignore duplicate requests and refresh stale editors. The shared clock continues during edits. Persist hunger progress against the active interval, including the paused fraction with hunger disabled. Keep caches readable with either death rule.

A preset ID alone would change old saves when tuning evolves. Device preferences would let players disagree about shared threats. Revisit the host control path before supporting remote administration.

## Alternatives and consequences

Reconstructing every change from seed and terrain edits cannot reproduce a half-finished furnace, a depleted cache or equipment wear. Simulating independently per client risks duplicate processing. Rewriting legacy terrain risks player buildings. Versioned records preserve earlier rules at the cost of migration fixtures and a larger validation surface.

Revisit the format before exhausting material IDs or expanding the player count. Compare snapshot size, tick cost and memory against the [existing benchmark](../benchmarks/expedition-stability.md). Reconsider region streaming if tracking distant sites or active machinery produces sustained stalls. Test recovery after interrupted publication and after a lost acknowledgement.
