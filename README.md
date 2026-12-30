# Wayward Realms Entities

Recruit villagers to defend a 16-block radius on foot or horseback. Each guard
keeps its identity, home and inventory. No other Wayward Realms mod is required.

**Minecraft Java 26.2 · Java 25.** Install the same loader and matching mod
jar on both client and server. Use Fabric Loader 0.19.3 with Fabric API
0.156.0+26.2, or NeoForge 26.2.0.95.

## Try a guard

Find an awake, unemployed adult villager with no trading XP, job site,
equipment or mount. Nitwits and villagers currently trading are not eligible.

1. Right-click with a main-hand sword, axe, spear, mace, bow, crossbow or
   trident. The villager takes one item in survival and guards this spot.
2. Right-click with a replacement weapon or individual helmet, chestplate,
   leggings and boots. The old piece returns to your inventory or drops at
   your feet if full. Armor uses vanilla attributes and visible equipment layers.
3. Bring your own tamed, saddled adult horse within four blocks. Leave it
   unoccupied and unleashed. Right-click the **guard** with a stick to mount
   the nearest qualifying horse; use the stick again to dismount.
4. Sneak and right-click with an empty main hand to dismiss. The guard
   returns equipment and resumes normal villager AI. Dismiss before uninstalling.

**Any player can swap gear or dismiss a guard.** Guards attack visible,
non-allied enemies and return to their post. They need no arrow supply.
Modded gear using standard melee tags, weapon components, bow or crossbow
classes, or villager-compatible humanoid armor assets may work. Custom ammo,
special abilities and player-only moves such as Riptide are not guaranteed.

## Development

```sh
./gradlew --no-daemon clean :fabric:build :neoforge:build
./gradlew :fabric:runGametest :neoforge:runGametest :fabric:runClientGametest
```

Use the non-sources jar from `fabric/build/libs/` or `neoforge/build/libs/`.
The optional client GameTest needs a graphical session. The guard skin is
original; geometry and equipment layers come from the installed game.

## Releases

Branch pushes and pull requests run the read-only Java 25 build for Fabric and
NeoForge. Only a push to `main` after both builds pass can invoke the shared
ScryHat release and catalog workflow. Pull requests never publish.

Entities is unreleased. Merge the shared catalog entry before enabling this
workflow on `main`. Only a change to the root `release.json` requests a release.
For an intentional release, update `mod_version` in `gradle.properties` and
include exactly these three fields in `release.json`:

- `version`: must match the version in both built JAR descriptors exactly.
  The workflow does not inject a version.
- `channel`: `stable` for `x.y.z` or `beta` for `x.y.z-beta.N`.
- `changelog`: plain text describing the changes.
