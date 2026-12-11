# Cave Thread

**Fabric · Minecraft Java 1.21.11 · Adventure and Utility**

A craftable Thread Lantern leaves personal breadcrumbs you can reveal when you need to find your way out of a cave. Craft it from a lantern, string, and an amethyst shard. Right-click in open air to mark your position. Sneak and right-click to reveal nearby marks. The oldest visible point glows amber and newer marks glow teal.

![Minecraft screenshot of the Thread Lantern revealing two breadcrumbs](media/lantern-pulse.png)

Marks are at least four blocks apart. Each trail keeps its latest twelve points and reveals marks within 32 blocks. The pulse sends particles only to the player who used the lantern. Trails last for the current session and switching dimensions to begin a new trail replaces the previous one.

Install the release JAR and Fabric API in a Fabric 1.21.11 profile. For a quick Creative check use `/give @s cavethread:thread_lantern`. Place marks at two corners, walk back between them, then pulse.

Run `gradlew build` with Java 21. That runs the breadcrumb checks for spacing, capacity, eviction and pulse range.

Run gradlew runClientGameTest (or gradlew.bat on Windows) to check marking, duplicate rejection and pulsing in a local Minecraft world.
