# ProjectEF Neo — Developer Guide

[← Back to README](README.md)

This guide covers building and running ProjectEF Neo from source. For gameplay features, installation, and optional integrations, see the [README](README.md).

## Project References

* [Documentation index](docs/README.md) — architecture, examples, and historical material.
* [Architecture](docs/architecture.md) — current module responsibilities and compatibility boundaries.
* [Porting notes](#porting-notes) — the current branch's migration and validation status.
* [Gradle properties](gradle.properties) — configured project and dependency versions.
* [Build configuration](build.gradle) — Fabric Loom setup, dependencies, and source sets.

## Source Sets and Validation

| Location | Current status |
|---|---|
| `src/api/java` | Compiled public API; included in the main JAR and also published as an API JAR |
| `src/main/java` and `src/main/resources` | Compiled Mod code and runtime resources |
| `src/datagen/generated` | Tracked resources included in the main JAR; do not delete them |
| `src/datagen/java` | Retained for migration, but not compiled; no `runData` run is currently configured |
| `src/test/java` | Retained for migration, but the test source directories are currently disabled |

A successful build or test task does not mean the retained tests ran. Restoring tests and data generation is separate work tracked in the Fabric port status. Client, dedicated-server, and multiplayer checks must be recorded separately from compilation or documentation checks.

## Local Workspace

The Gradle wrapper defaults `GRADLE_USER_HOME` to the repository's `.gradle-home/`. Keep it in place; deleting it is not necessary for directory cleanup. IDE Gradle integrations may need this path configured separately.

The `.gradle/`, `.gradle-home/`, `build/`, and `run/` directories are local build or runtime state, not source material. Exclude them from IDE indexing where appropriate. Back up test worlds before removing anything under `run/`.

Shared documentation, examples, and scripts belong in `docs/`, `examples/`, and `scripts/`. Use `docs/local/` or `scripts/local/` for private notes and experiments. Existing local plans, legacy check scripts, logs, and extracted dependencies remain ignored; review them individually before adding them to Git.

## Building from Source

The `mc26.1` branch targets Minecraft 26.1 and requires Java 25 for both the Gradle JVM and the compilation toolchain. Use the Gradle wrapper included in this repository (Gradle 9.4.0) and set `JAVA_HOME` / your IDE's Gradle JVM to JDK 25. Compilation uses JetBrains Runtime 25; the toolchain may be provisioned automatically if it is not installed.

**Port status:** the 26.1 build configuration has been initialized, but the inherited 1.21.1 source and generated resources still require migration. These commands are validation entry points, not evidence that a runnable 26.1 build is available. See [Porting notes](#porting-notes) for actual results.

Clone the repository:

```bash
git clone https://github.com/wchiway/ProjectEF.git
cd ProjectEF
```

Build the project on Linux / macOS:

```bash
./gradlew build
```

Windows (PowerShell):

```powershell
.\gradlew.bat build
```

Build output is written to `build/libs/`.

## Running the Development Client

Linux / macOS:

```bash
./gradlew runClient
```

Windows (PowerShell):

```powershell
.\gradlew.bat runClient
```

### Selecting a Recipe Viewer

The development recipe viewer defaults to JEI. On `mc26.1`, `recipe_viewer` accepts `jei`, `rei`, or `none`. EMI and Trinkets adapters are retained but excluded from compilation and loading pending compatible upstream releases. `emi` and `hybrid` fail with an explicit configuration error rather than loading incompatible 1.21.1 dependencies.

To select REI or disable the development viewer for a single run:

```bash
./gradlew runClient -Precipe_viewer=rei
./gradlew runClient -Precipe_viewer=none
```

On Windows (PowerShell):

```powershell
.\gradlew.bat runClient -Precipe_viewer=rei
.\gradlew.bat runClient -Precipe_viewer=none
```

## Porting Notes

The `mc26.1` branch is a work in progress. Gradle configuration, resource processing, public API compilation, and `validateAccessWidener` have passed with Java 25. A focused local API fixture also verified inventory NBT round trips, patch-only component lookup, and state-sensitive world transmutation. This fixture does not load a world or replace a client/server check.

The main Mod sources still fail compilation; no runnable Minecraft 26.1 JAR has been validated. Main code, client rendering, recipe integrations, generated resource formats, Mixin targets, and multiplayer synchronization remain under migration. Legacy automated tests and datagen sources are still disabled.

Detailed working notes may be kept locally in `FABRIC_PORT_PLAN.md`; this file is deliberately untracked and ignored. Earlier historical migration records are linked from the [documentation index](docs/README.md).

The mod identifier remains `projecte`, but NeoForge add-ons are not binary-compatible with the Fabric API changes and need to be ported separately.
