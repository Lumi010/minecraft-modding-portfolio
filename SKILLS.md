# Minecraft Developer skills

## Demonstrated in this portfolio

| Skills | Project evidence |
| --- | --- |
| Java 21, Fabric, Paper, Gradle, Git | Three Fabric projects and a Paper plugin with repeatable builds. |
| Server-side mechanics and events | Echo Relay ticks a recording and playback session. Rescue Beacon reacts to item use and damage. |
| Items, recipes, and data-pack resources | Riftstep adds a custom shard. Echo Relay includes a craftable key and a separate vault dimension. |
| Collision and runtime cost | Riftstep bounds its landing search to 32 samples per activation and skips unloaded chunks. |
| Persistence and failure handling | Rescue Beacon stores bindings by player and world. Echo Relay handles an expired echo, an interrupted overlap, and resets. |
| Debugging and testing | Echo Relay has six rules checks and a Fabric client game test. Each mod has a manual test checklist. |

## Interview prep

- **Explain Echo Relay's state transitions.** Walk through recording, playback, and the consecutive-tick overlap needed to open the gate. Show what happens if either plate is released early.
- **Explain Riftstep's collision checks.** Show why the search checks the player's standing box as it moves, and where it stops. Be precise about its same-height landing requirement.
- **Explain Rescue Beacon's persistence.** Describe how the mod saves a binding and rechecks the beacon and overhead clearance before moving the player.
- **Explain the Paper port.** Show how it handles compass interactions, schedules the three-second recall, and cancels a pending recall on damage.
- **For performance work, practice profiling.** Capture a baseline on a local server, reproduce a problem, then compare before and after results with a tool such as spark or Java Flight Recorder. The portfolio demonstrates practical limits on work per use, but it does not include a benchmark.
