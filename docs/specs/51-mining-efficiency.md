# Mining efficiency

The owner approved work on [ME1](../roadmap.md#mining-efficiency-follow-up) on 2027-01-01. Initial durations are playtest values. Keep earlier generator timing and existing resource gates.

## Contact

**ME1-AC2.** Hold on stone, change from copper to iron or cobalt to starsteel after 200 ms, and keep holding. The next valid contact starts fresh. The old time cannot complete a break. Check a second slot with the same tool too. Losing the target, releasing the button and missing contact for over 300 ms keep the [original reset rule](20-mining-depth.md). Shared progress comes from the host.

## Hardness and tool choice

Base durations in milliseconds include sand 450, soil 600, clay 800, willow 1000, ordinary wood 1200 and pine 1400. A standard matching axe or spade takes a third of the base time, with a 100 ms minimum. Stone starts at 2200 before a required pick scales it to 50%, 36%, 30%, 23%, 17% or 12% in ascending tier order. Swift uses 18% and braced uses 36%. See [TripWorld](../../prototypes/libgdx/TripWorld.java) for the full material list.

**ME1-AC1.** In a generator 30 world, time a continuous hold on sand, soil, clay, each wood species and stone. The selected material determines the base time. An unsuitable tool ties bare hands and incurs no wear. Compare the first drop and remaining uses after an accepted break, a repeated request and a rejected harvest. Check cracks before completion and an empty target afterward.

**ME1-AC3.** Match axes to timber, wooden fittings and foliage, spades to sand, soil and clay, and picks to masonry, rock and ore. Keep the chisel requirement for veinstone. Use a shaped piece's actual material and the harvested species of a natural log. Keep player-built pieces removable. Bare hands cannot bypass tool requirements on natural deposits.

**ME1-AC4.** Compare flint, copper, iron, cobalt, ruby and starsteel picks on the same stone. Each successive tier breaks it faster. Keep the smith's choice between swift speed and braced durability. Higher efficiency cannot open a deposit locked behind a stronger pick. Check both a solo world and a hosted world after reconnecting.
