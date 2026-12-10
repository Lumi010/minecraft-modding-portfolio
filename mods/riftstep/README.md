# Riftstep

Riftstep adds a reusable Rift Shard to Minecraft Java 1.21.11. Craft one from
an Echo Shard, an Ender Pearl and an Amethyst Shard. Right-click in open air
to blink up to eight blocks in the direction you're facing. A successful
blink starts a three-second cooldown.

## Install and build

Use Java 21, Fabric Loader 0.20.1 or later, and Fabric API for 1.21.11.
Install the release JAR in the profile's `mods` folder. Install it on both
the client and server for multiplayer. For development use `gradlew runClient`,
or generate a release JAR with `gradlew build`.

## Verify the mechanic

In a Creative world with commands enabled, run `/give @s riftstep:rift_shard`.

- **Open ground.** Right-click and check the destination, violet and blue
  particles, sound and hotbar cooldown.
- **Wall or low ceiling.** Blink toward it. Verify you remain on the near
  side. If there is under one block of usable space, you stay in place.
- **Ledge or liquid.** Face out over the edge. Verify the shard stops on solid
  ground or reports that there is no safe landing.
- **Cooldown.** Attempt a second blink immediately. It should succeed once
  the three-second cooldown expires.

## How it works

`RiftShardItem` handles activation, cooldown and feedback. `LandingSearch`
checks the player's standing collision box as it moves forward in
quarter-block steps. The server makes the final decision. The search stops
at an obstacle or unloaded terrain, and it only runs when a player uses
the shard. The first release supports same-height landings on full-height
blocks.

The Gradle setup is based on FabricMC's example mod. The Rift Shard uses an
original 16-by-16 texture.
