# Rescue Beacon for Paper

A server-side plugin for **Paper 1.21.11** and **Java 21**. Copy the release JAR into the server's `plugins` folder and restart. Players join with a regular Minecraft Java client.

1. Hold a compass in your main hand. Sneak and right-click a beacon to bind it.
2. Walk away, aim into open air, then sneak and right-click with the compass.
3. After three seconds, you return to the beacon. Damage cancels recall and a successful recall starts a ten-second cooldown.

Recall stays within the bound world and requires two clear blocks above the beacon. The server checks the destination again when the countdown finishes. Players can use the plugin by default through the `rescuebeacon.use` permission. Bindings are stored in `plugins/RescueBeacon/bindings.yml`.

## Build and test

Use Java 21 and run `./gradlew build` or `gradlew.bat build` from this directory. The JAR is built in `build/libs`. Tests cover the event-driven recall, an obstruction placed during the countdown, and persistence across store reloads.
