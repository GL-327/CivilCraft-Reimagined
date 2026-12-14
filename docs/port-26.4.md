# Port CivilCraft Reimagined from Minecraft 26.3 to 26.4

This is a brief for the agent doing the port. Read all of it before you change a file.

## Context

- Repo: this folder. A Fabric mod written in Java 25 with Mojang mappings. `build.gradle` has no Yarn mappings block, so no mapping migration is needed.
- Current pins in `gradle.properties`: Minecraft 26.3, loader 0.20.1, Loom 1.19-SNAPSHOT, fabric-api 0.169.0+26.3, polymer 0.18.8+26.3, sgui 2.2.1+26.3, fantasy 0.8.4+26.3.
- Target: Minecraft 26.4, released 8 December 2026. Fabric's release post is https://fabricmc.net/2026/12/08/264.html. It names Loader 0.20.1, Loom 1.19 and Gradle 9.8.0 for 26.4.
- About 48 mixin classes live under `src/main/java/com/civilcraft/mixin`, including accessors.

## Rules

1. Work on a new branch `port/26.4` made from `main`. Do not commit, push or open a pull request. The user commits by hand, with no AI attribution in the message.
2. Change nothing outside this repo.
3. Keep the diff small. No refactors, renames, balance changes or lore changes.
4. Do not pin a version you have not confirmed exists. If a Maven artifact has no 26.4 build, stop that item and report it.
5. Do not call the port done until the smoke test in step 6 passes. Unit tests miss startup crashes.
6. Do not open a visible game window unless the user asks. Use the hidden client, and pass `-Pvisible` only on request.

## Step 1: Bump the pins

Edit `gradle.properties`:

- `minecraft_version=26.4`
- `loader_version`: confirm the current loader on https://fabricmc.net/develop. 0.20.1 is the version Fabric names for 26.4.
- `loom_version`: use the Loom release Fabric lists for 26.4 (1.19 at the time of the release post).
- `fabric_api_version`: take the newest `+26.4` build from https://fabricmc.net/develop.
- `polymer_version`, `sgui_version`, `fantasy_version`: check the Nucleoid Maven repo for `+26.4` builds at https://maven.nucleoid.xyz/eu/pb4/ and https://maven.nucleoid.xyz/xyz/nucleoid/. If a build is missing, report it and do not guess.
- Gradle wrapper: set it to 9.8.0 if the build asks for it.

## Step 2: Compile and collect errors

Run `gradlew.bat compileJava compileTestJava`. Fix errors in this order:

1. Removed or renamed APIs (step 3). These stop the build.
2. Mixin targets and signatures (step 4).
3. Runtime behaviour (steps 5 and 6).

## Step 3: Known breakage from Fabric's 26.4 post

These are the changes Fabric lists for 26.4. The scan on 26.3 found the hits noted below. Run the grep again after your edits to confirm.

a. **Removed APIs:** `PoiHelper`, `BlockEntityRendererRegistry`, `EntityRendererRegistry`, `ArgumentTypeRegistry`. Each has a vanilla replacement named in the 26.4 post. The scan found one file, `src/main/java/com/civilcraft/skills/GatherPerks.java`. Check it first.

b. **Brigadier argument types:** a wrong argument type now crashes the world on load. The command files use vanilla types only (`StringArgumentType`, `IntegerArgumentType`, `EntityArgument`). Confirm no custom `ArgumentTypeInfo` is registered.

c. **`requires(...)`:** the post says `requires` needs a `PermissionProviderCheck`. Grep `\.requires\(` under `src/main`. Known files: `assistant/AiCommand.java`, `assistant/AiAdmin.java`, `assistant/Jailbreak.java`, `assistant/Rest.java`, `assistant/Tutorial.java`. `core/Perms.java` supplies the admin check, so fix it first and the call sites follow.

d. **Fluids were reworked:** the highest risk is `src/main/java/com/civilcraft/mixin/world/FlowingFluidMixin.java`, which has five hits. Also check `src/gametest/java/com/civilcraft/test/ServerTests.java` lines 166 to 169 and `SurvivalCombatTest.java` line 461, which call `getFluidState`.

e. **Client registries:** some calls need casts now. Grep `Registries` and `registry` under `vfx`, `minimap` and any client-only class.

f. **GUI render methods** lost their mouse and delta parameters. Grep `GuiGraphics` and `render(` in classes that extend `Screen` or `AbstractContainerScreen`. Check `vfx/Scene.java`, `vfx/Clickable.java`, `minimap/Minimap.java` and `politics/ImpeachMenu.java` first.

g. **`SoundType` was replaced by `BlockSoundSets`.** Grep `SoundType`.

h. **Module and dependency IDs:** the 26.1 guide removed `fabric-convention-tags-v1` and `fabric-loot-api-v2`, and the old `fabric` mod ID no longer exists. Grep the imports and `src/main/resources/fabric.mod.json`. Confirm these still apply to 26.4.

i. **Yarn names in compile errors** mean a rename. Use the Mojang name.

## Step 4: Mixins

Each `@Mixin` target and each `@Shadow` or `@Accessor` member must exist in 26.4 with the same signature. Have Loom generate the decompiled sources (`gradlew.bat genSources`) and check every target. Start with `FlowingFluidMixin`, `LevelChunkMixin`, `ChunkPacketDataMixin`, `ServerExplosionMixin`, `ServerPlayerGameModeMixin`, `EffectsMixin` and `NaturalSpawnerMixin`. A bad mixin fails at startup, so the smoke test in step 6 catches it.

## Step 5: Tests

- Unit tests: `gradlew.bat test`
- Game tests: the task names come from the `fabricApi.configureTests` block in `build.gradle`. List them with `gradlew.bat tasks` before running them.
- Client game tests: `gradlew.bat runClientGameTest`. Add `-Ptests=vfx,gui` to pick tests by name.

## Step 6: Smoke test before you report done

1. Start the dedicated server from the `run/server` directory.
2. Wait for it to finish loading. Grep the log for `Mixin apply failed`, `Crash`, `Exception` and `Failed to`.
3. Join with the hidden client if the environment allows it.
4. If either check fails, fix it or stop and report the exact error.

## Step 7: Report

Reply with:

- The pins you changed, old value to new value.
- Each file you changed and why, in one line.
- What still fails, with the exact error.
- What you could not verify, for example a missing Nucleoid build.

Keep the report short. Do not restate this brief.

## Notes

- Fabric's 26.4 porting page at https://docs.fabricmc.net/develop/porting/next returned a 404 when it was checked on 13 December 2026. The 26.2 porting page at https://docs.fabricmc.net/26.2/develop/porting/ is useful for general steps only.
- The version pages at https://fabricmc.net/develop are the source of truth for pins.
