# Rescue Beacon

A Fabric mod targeting Minecraft Java Edition 1.21.11. Sneak and right-click
a beacon with a compass to bind it. Step away, aim into open air, then sneak
and right-click with the compass again. Recall begins after a three-second
warmup. Damage interrupts it, and each successful recall starts a ten-second
cooldown.

The mod stores each player's binding in the world's rescue-beacon.json file.
Recall works within the bound dimension and requires two clear blocks above
the beacon. A powered beacon pyramid is optional.

## Local development

For development, run `gradlew runClient` with Java 21 or use `gradlew build`
to create a JAR in `build/libs`. For a normal Minecraft installation,
install Fabric Loader and Fabric API for Minecraft 1.21.11 and place the
release JAR in the profile's `mods` folder.

In a Creative test world, place a beacon, equip a compass, and test binding,
recall, the cooldown, and rejection after breaking or obstructing the beacon.
Use Survival to test interruption from damage. Reopen the world to check
that your binding persists.

## Source

The Gradle scaffold comes from FabricMC's fabric-example-mod template.
