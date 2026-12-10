# Echo Relay

A solo Minecraft puzzle about working with an echo of your own route. Record
a run to the blue plate, then use the playback to activate both plates at once.

## Play

Echo Relay targets Minecraft Java 1.21.11, with Java 21, Fabric Loader 0.20.1
or newer, and Fabric API for 1.21.11. Install the versioned JAR in the
profile's `mods` folder and launch Minecraft. For development, run the
Gradle `runClient` task with Java 21.

1. Craft an **Echo Vault Key** with a compass and an amethyst shard, then
   right-click with it in open air. The demo world has a key in a chest
   near spawn.
2. Right-click the **blue button** on the left console, or use
   `/echorelay record`. Run to the blue tile and stand on it until the
   eight-second recording finishes.
3. Right-click the **gold button** on the right console, or use
   `/echorelay play`. Run to the gold tile while your echo takes the blue route.
4. Hold gold while the echo holds blue. The glass gate opens. Step on the
   lit tile beyond the gate to return.

`/echorelay demo` is an alternate entry. `/echorelay reset` clears the attempt.
Using the key again inside the vault or running `/echorelay leave` leaves it
at any time. One player can occupy the vault at a time. A disconnect ends
the attempt. After reconnecting in the vault, you can start a new attempt
or leave for world spawn.

## Code and tests

`RelayTimeline` holds the recording, playback cursor and sync rule.
It has no Minecraft dependencies. `VaultRoom` handles the chamber blocks,
lamps, and particles. `EchoRelay` connects those classes to vanilla commands
and the server tick. Recording uses one sample per tick, capped at 160 samples.
Both plates must be held for eight consecutive ticks. The gate stays open
until the attempt is reset.

Run `gradlew check` for the timeline checks and `gradlew build` for the
distributable JAR. The checks cover recording limits, both one-plate failure
cases, interrupted overlap, the unlock threshold, and replay/reset behavior.
Run `gradlew runClientGameTest` to check the consoles, synchronized gate,
reset, and return travel in a disposable single-player world.

The build scaffold is based on FabricMC's example mod.
