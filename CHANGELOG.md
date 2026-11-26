# Changelog

## New Content
- Automatic recipe post-processing for Forge, NeoForge, and Fabric workspaces using MCreator 26.3 or newer generators.
- Loader-specific mod-loaded conditions for generated recipes that reference namespaces outside `minecraft` and the workspace mod ID.
- A managed Gradle hook that runs after resource generation and before JAR packaging, without rewriting workspace source files.

## Changes
- Workspace synchronization on load, save, build start, and successful Gradle task completion.
- Configuration is exported to `.recipe_protector/config.json`; the Gradle task reads only that exported file.
- The legacy `recipe_protector_postprocess` API dependency is removed when present, and MCreator's Gradle configuration cache is cleared after hook changes.
- The initial plugin package is versioned `1.0.0.3-beta`.

## Known Limitations
- Forge conditional recipes with more than one `recipes` entry are left unchanged and logged.
- External references are detected in generated recipe JSON string values only; other resource types and map keys are not scanned.
- Existing recipe condition structures with unsupported shapes are preserved and skipped, not repaired.
- Forge 26.3 support follows the documented conditional recipe format but was not exercised with an installed Forge 26.3 generator.
- Datapack and resource-pack generators are outside the supported scope.
