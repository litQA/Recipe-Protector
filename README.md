# Recipe Protector

Recipe Protector is an MCreator 2026.3 Java plugin. For workspaces that use a
26.3 or newer Forge, NeoForge, or Fabric generator, it adds loader-specific
"mod loaded" conditions to generated recipes that reference another mod.

The plugin never rewrites `src/`, `elements/`, or the workspace data files. It
installs a managed Gradle hook that changes only the generated resources under
`build/` after `processResources` and before the mod JAR is assembled.

## Requirements

- MCreator 2026.3 EAP with Java plugins enabled.
- Java 25 for building the plugin.
- A workspace generator for Forge, NeoForge, or Fabric, Minecraft 26.3 or newer.
- The Gradle 9.9.1 distribution, either from the public Gradle URL or from the
  local fallback archive.

## Build

From `plugin-branch-2026.3/`:

```powershell
.\gradlew build
```

The wrapper uses the public Gradle 9.9.1 distribution URL by default. If that
URL is unreachable and `{workspace_root}/reference_resources/gradle-9.9.1-bin.zip`
exists, use the local fallback:

```powershell
.\gradlew-offline.ps1 build
```

The fallback helper resolves `{workspace_root}` from its own location, creates a
temporary wrapper configuration under `{workspace_root}/caches`, and derives the
local `file:///` distribution URL from the resolved archive path. It does not
change the checked-in public wrapper URL. Set `JAVA_HOME` to a JDK 25
installation before either command.

The plugin archive is written to:

```text
build/libs/recipe_protector-2026.3.zip
```

## Install

1. Close MCreator.
2. Copy `recipe_protector-2026.3.zip` into the MCreator `plugins` directory.
3. Start MCreator with Java plugins enabled.
4. Open a supported workspace and run a build or export.

The workspace is synchronized when it is opened, saved, when a build starts, and
after a Gradle task completes. The managed block is appended to the workspace
`build.gradle`; generated sources are not changed.

## Condition Formats

- Forge wraps the recipe in `forge:conditional` with `forge:mod_loaded`
  conditions.
- NeoForge adds a root `neoforge:conditions` array with `neoforge:mod_loaded`
  conditions.
- Fabric adds a root `fabric:load_conditions` array with an
  `fabric:all_mods_loaded` condition.

Each external namespace is added once. Existing supported conditions are kept
and merged. Already-processed files are idempotent.

## Safety Behavior

- Missing, malformed, or unsupported plugin configuration is logged and skipped.
- Invalid recipe JSON or unsupported Forge wrapper shapes are logged and left
  unchanged; the build continues.
- Generators below Minecraft 26.3, datapack generators, and resource-pack
  generators are outside the plugin scope.
- The Gradle task is marked incompatible with the configuration cache, and the
  plugin clears MCreator's Gradle configuration cache after changing the hook.

See `MIGRATION-REPORT.md` for the supported scope and known limitations, and
`CHANGELOG.md` for release notes.

## License

This project is licensed under the Creative Commons Attribution-NonCommercial
4.0 International License. See `LICENSE`.
