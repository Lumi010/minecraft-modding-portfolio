# Muhammad Momin | Minecraft Modding Portfolio

Three Fabric mods and a Paper plugin for Minecraft 1.21.11. **Echo Relay** is a solo puzzle where a recording of your own route becomes your partner.

![A cyan echo holds the blue tile during playback inside the Echo Relay vault.](docs/assets/echo-relay-replay.png)

[Portfolio](https://lumi010.github.io/minecraft-modding-portfolio/) · [Download the release](https://github.com/Lumi010/minecraft-modding-portfolio/releases/tag/v0.1.0)

| Project | Gameplay | Engineering |
| --- | --- | --- |
| [Echo Relay](mods/echo-relay) | Record a route, replay an echo, and hold both vault tiles at once to open a gate. | Server-tick recording, a testable state machine, a custom dimension, and Java checks plus an integrated Minecraft test. |
| [Riftstep](mods/riftstep) | Craft a shard and blink forward with a particle trail and a cooldown. | A bounded collision and landing search, custom item and recipe, and server-side activation. |
| [Rescue Beacon](mods/rescue-beacon) | Bind a compass to a beacon and recall after a short countdown. | Per-player saved bindings, recall interruption, and checks for missing or obstructed beacons. |
| [Rescue Beacon for Paper](plugins/rescue-beacon-paper) | Use the same compass mechanic on a Paper server. | Paper event listeners, scheduled recall, permissions, and saved bindings with MockBukkit tests. |

## Play

1. Open a Minecraft **Java Edition 1.21.11** Fabric profile with **Fabric Loader 0.20.1+**, **Fabric API for 1.21.11**, and Java 21.
2. Download the desired release JAR and place it in the profile's `mods` folder. Open Minecraft through the launcher.
3. For Echo Relay, extract the optional demo world into the profile's `saves` folder. Open **Echo Relay Demo** and take the key from the chest near spawn. In another world, craft the key with a compass and an amethyst shard. Right-click the key in open air to enter or leave the vault.

The player downloads are the versioned JARs. The Gradle projects below are available for development and review.

For **Paper 1.21.11**, copy the [Rescue Beacon Paper JAR](https://github.com/Lumi010/minecraft-modding-portfolio/releases/download/rescue-beacon-paper-v0.1.0/rescue-beacon-paper-0.1.0.jar) into the server's `plugins` folder and restart.

## Build and verify

Each directory under [mods](mods) or [plugins](plugins) is an independent Gradle project. Use Java 21 and run `./gradlew build` or `gradlew.bat build` from that project's folder. The JAR is created under `build/libs`. Each project's README covers gameplay and verification.

- **Echo Relay:** `check` runs six timing checks. `runClientGameTest` creates a disposable world and tests key entry, button interactions, a failed attempt, a successful gate unlock, reset, and return travel.
- **Riftstep:** release build and client startup verified. The project README includes a checklist for walls, ledges, and cooldowns.
- **Rescue Beacon:** release build, client startup, and the main bind-and-recall flow verified in a local world.
- **Rescue Beacon for Paper:** three MockBukkit tests verify delayed recall, obstruction during the countdown, and bindings surviving a reload.

[Skills and interview notes](SKILLS.md)
