# Minecraft Java Edition 26.3 on this computer

**Finding.** Cairloam can reproduce the core experience with an independently implemented simulation. The clearest evidence is what happens when a player mines a block. The client predicts an action, the server decides whether the block breaks and qualifies for drops, and the client receives authoritative updates. The same division of work is useful even if the first release only supports one player.

Read the [gameplay traces](minecraft-gameplay.md), the [guide to worlds and player progression](minecraft-saves.md), and the [Cairloam design notes](cairloam-design.md) for the details behind that conclusion.

## Build examined

The Java Edition game directory is `%APPDATA%\.minecraft`. It contains 39 version manifests and 12 client JARs. A version directory alone does not establish that its executable is installed. I selected `versions/26.3/26.3.jar`, the most recently modified local client JAR. Its SHA-1 matched the expected client download digest in the adjacent launcher manifest. This identifies the analyzed build. The last version actually played was not established.

| Property | Local evidence |
|---|---|
| Client | Stable 26.3, 41,483,720 bytes, 11,383 class files |
| Runtime | Java 25, launcher component `java-runtime-epsilon` |
| Entry point | `net.minecraft.client.main.Main` |
| Compatibility | World data version 5023, network protocol 777, resource pack 97.1, data pack 121.0 |
| Dependencies | 114 launcher library records, including platform-specific entries |
| Assets | Index 34 maps 5,147 logical asset names. The game directory also contains the object store. The JAR itself contains bundled resources. |

The launcher manifest supplies the entry point, libraries, JVM and game argument templates. The JAR's own `version.json` supplies the protocol, pack and save versions. These version numbers can change independently. A matching game title alone is insufficient for save, pack or network compatibility.

## From Play to a rendered frame

1. The launcher selects a version and resolves the Java runtime, classpath, platform libraries, game directory and asset index. The version manifest declares argument slots for the profile, identity, authentication and optional launch features. This is a reconstruction from configuration, not a capture of a running launch command.
2. Bytecode in `client.main.Main.main` calls the native-library bootstrap, initializes shared and client-specific registries, validates bootstrap state, and assembles user, display, folder, game and quick-play configuration. It constructs `Minecraft` and calls `run`.
3. `Minecraft.run` repeatedly calls `runTick`. Inside that method the client advances its timing accumulator, processes queued packets and tasks, conditionally ticks the game, updates the sound listener, consumes accumulated mouse input and reaches `renderFrame`. A frame and a simulation step are separate scheduling decisions.
4. For a local world, the client package contains `IntegratedServer`, and even the client's pause logic checks whether that server is published. The dedicated deployment has its own entry point and `DedicatedServer` class. A remote client receives authoritative state from the machine hosting the world.
5. The server has its own progression of work. `MinecraftServer.tickServer` contains calls to the tick-rate manager, child ticks and autosave. Across `tickChildren` and its paths, the server ticks levels, handles connections and sends pending chunks. Each level handles work such as weather, time, scheduled updates, chunk activity and block entities.

The existing latest log contained resource-manager reload and OpenAL initialization markers. It contained no integrated-server startup or chunk-save marker. These observations support client resource and audio initialization only. All gameplay traces in these notes are static inspections.

## Servers, network boundaries and tools

| Surface | Evidence and significance |
|---|---|
| Single-player and LAN | The client includes an integrated server and checks its publication state when deciding whether the local game can pause. Local play still needs an owner for world state. |
| Dedicated multiplayer | The JAR contains `net.minecraft.server.Main`, `DedicatedServer` and the server game-packet listener. These identify server-side code. A dedicated server installation or running service on this PC was not verified. |
| Network protocol | Packages distinguish handshake, status, ping, login, configuration, common and game traffic. In-game packets cover chunk batches, block changes, entity creation, inventory slots, stats and acknowledgements. Netty is a declared dependency. These are versioned game messages. |
| Hosted and account services | The installation contains a Realms client and local Realms persistence metadata. The launch manifest includes Mojang Authlib and identity-related argument slots. Their presence establishes integration points only. No accounts, server addresses, subscriptions or remote endpoints were queried. |
| Content interfaces | Data packs describe gameplay content. Resource packs supply presentation assets. The JAR includes pack metadata, file- and directory-backed pack resources, pack selection and feature flags. These interfaces are a practical model for extensibility in Cairloam. |
| Authoring and diagnostics | Brigadier is present in the manifest, the server ticks its function manager, and the JAR includes data-generation and GameTest entry points. GameTest contains batch runners, sequence and assertion classes. Tracy instrumentation, crash reports and debug subscribers appear in inspected call paths. |

## Evidence and limits

Inspection used ZIP directory and JSON reads, Java 25 `javap -p -c` on selected classes, read-only NBT decoding, and local log marker counts. REA identified a ZIP container. Its managed-artifact inspector accepts PE targets, so the JVM call traces came from the JDK disassembler. The installation, existing saves and launcher profiles were left untouched.

This is a subsystem map and a set of traced examples. It does not establish every branch of the 11,383 classes, server-side service internals, third-party server behavior, frame times, or gameplay parity. No game or server was launched and no multiplayer traffic was captured.
