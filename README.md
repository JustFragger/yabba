# YABBA [![](http://cf.way2muchnoise.eu/yabba.svg) ![](https://cf.way2muchnoise.eu/packs/yabba.svg) ![](http://cf.way2muchnoise.eu/versions/yabba.svg)](https://www.curseforge.com/minecraft/mc-mods/yabba)

Unofficial Forge 1.20.1 port of YABBA by LatvianModder. It is being ported in parts from the finished [NeoForge 1.21.1 version](https://github.com/JustFragger/yabba/tree/neoforge-1.21.1). So far it has the Item Barrel with all its upgrades. The hammer, painter, wrench, barrel settings, Antibarrel and barrel connector are not in yet. This is an alpha version, so make a backup of your world first. Barrels from 1.12.2 worlds are not converted.

## Development

- `gradlew runClient` starts the game with the mod
- `gradlew runGameTestServer` runs the in-game tests
- `gradlew build` creates the jar in `build/libs`

Java 17 is downloaded automatically if it isn't installed. Gradle itself needs Java 17 or newer.
