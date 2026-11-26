# Migration Report

## Scope

Recipe Protector is a new MCreator 2026.3 Java plugin. It supports generated
Forge, NeoForge, and Fabric workspaces whose generator Minecraft version is 26.3
or newer. The plugin adds loader-specific "mod loaded" conditions to generated
recipe JSON files that reference an external namespace.

## Migration From Earlier Versions

There is no earlier distributed Recipe Protector release. The plugin does,
however, remove the legacy `recipe_protector_postprocess` entry from
`WorkspaceSettings.getMCreatorDependenciesRaw()` when it is found. This keeps
workspaces from retaining an old external API dependency while the managed
`build.gradle` block is used.

The plugin does not modify MCreator generator definitions, FreeMarker
templates, `src/`, `elements/`, or workspace data files. It appends a managed
block to the workspace `build.gradle` and writes its runtime files under
`.recipe_protector/`. The generated resources under `build/` are changed only
by the Gradle task.

## Configuration Contract

The Java plugin exports `.recipe_protector/config.json` with these fields:

- `modid`: the workspace mod ID.
- `flavor`: `FORGE`, `NEOFORGE`, or `FABRIC`.
- `minecraftVersion`: the generator Minecraft version.
- `processorRevision`: the post-processor revision.

The Gradle script reads only this exported configuration. A missing or
malformed file, an invalid mod ID, an unsupported flavor, or a version below
26.3 causes the script to return without registering the task. The workspace
build continues normally.

## Build Integration

The managed block applies `.recipe_protector/postprocess.gradle`. The script
registers `recipeProtector`, wires it after `processResources` and before `jar`,
and marks it incompatible with the Gradle configuration cache. It scans:

```text
build/resources/main/data/<modid>/recipe/**/*.json
```

The task is idempotent. Existing supported conditions are merged and each
external namespace is added once. Invalid JSON, unsupported Forge wrapper
shapes, and invalid existing condition arrays are logged and skipped without
failing the build.

## Verification Performed

- The plugin project builds successfully with Gradle 9.9.1 and Java 25.
- The final archive contains only the plugin classes, `plugin.json`, and
  `gradle/postprocess.gradle`.
- Main sources compile against the real MCreator 2026.3 API classes.
- Standalone NeoForge, Fabric, and Forge post-processing tests produce the
  expected condition structures.
- Repeated post-processing runs produce no additional changes.
- Missing, malformed, older-version, and unsupported-flavor configurations all
  leave the test build successful.

## Known Limitations

- Forge conditional recipes with more than one conditional entry are left
  unchanged and logged. The plugin only merges a single-entry wrapper.
- External references are detected in recipe JSON string values. Namespaces in
  map keys, comments, or non-recipe resource files are not scanned.
- The plugin adds conditions for every external namespace it finds. It does not
  verify that the referenced mod, item, tag, or recipe serializer exists.
- Loader namespaces `forge`, `neoforge`, `fabric`, and `c` are ignored during
  detection to avoid false positives. A real mod that uses one of those
  namespaces for an item would not be conditioned.
- Existing recipe condition arrays with unsupported shapes are preserved and
  skipped rather than reconstructed.
- Forge 26.3 support follows the documented Forge conditional recipe format.
  The currently installed test environment has NeoForge and Fabric 26.3
  generators, but no Forge 26.3 generator, so the Forge path has not been run
  against a generated Forge mod.
- Datapack and resource-pack generators are outside the supported scope.
- The managed block depends on a writable workspace `build.gradle`. If the file
  cannot be updated, the workspace is left unchanged and the condition is
  logged.
