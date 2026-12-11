# Signal Sprint

**Paper · Minecraft Java 1.21.11 · Minigame**

Turn a server's existing paths into a time trial. Players cross checkpoints in order, hear a split cue, and can try to beat their personal best for the current server session. Each player runs their own timer.

![Course diagram showing the start, ordered checkpoints and finish](media/course-diagram.svg)

Install the JAR in the server's `plugins` folder and restart. An operator builds a course in one world:

1. Stand on the start block and run `/sprint setstart`.
2. Stand on each checkpoint block in order and run `/sprint add`.
3. Stand on the finish block and run `/sprint setfinish`.
4. Use `/sprint join`, then step onto the start, checkpoints, and finish in order. Use `/sprint status` for the next point or latest personal best. Mark blocks with signs or distinct materials to make the route clear.

The route survives a restart. Active runs and best times are session-scoped. Setup commands use the `signalsprint.setup` permission. `/sprint clear` removes the route. Teleporting to another block ends an active run.

Build with Java 21 and `gradlew build`. Tests cover checkpoint order, duplicate arrivals, timing, player isolation, setup commands and movement through a course.
