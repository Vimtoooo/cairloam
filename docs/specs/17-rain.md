# Rain and shelter

The owner requested gameplay effects on 2026-12-13. In generator 9, the world seed offsets two showers per day. Each lasts one simulation minute including five-second fades. The shared clock and saved seed determine the intensity. Outdoor sprint speed drops from 7.5 to 6 blocks per second at full rain. Walking and swimming keep their dry speeds.

- **RAIN-AC1.** In two matching worlds or on a late join, compare the same seed and tick at sunrise, full rain and after clearing. Both agree.
- **RAIN-AC2.** Sprint on level ground for 60 ticks in full rain, then under a roof. Cover restores 1.5 blocks of travel, muffles rain and suppresses visible drops. Leaves and torches do not count as roofs.
- **RAIN-AC3.** Dive and return to the title. Underwater tint replaces falling rain while submerged. Leaving the session releases the loop.

Offline JDK 25 packaging and the [clock, exposure and speed checks](../../tests/MaterialAudioCheck.java) passed. Screen-space rain and shelter transitions still need visual and listening review.
