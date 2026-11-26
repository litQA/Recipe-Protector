package com.litqa.recipeprotector;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.mcreator.generator.GeneratorConfiguration;
import net.mcreator.gradle.GradleUtils;
import net.mcreator.ui.MCreator;
import net.mcreator.workspace.Workspace;
import net.mcreator.workspace.settings.WorkspaceSettings;

/**
 * Synchronizes the workspace-side Gradle hook and its JSON configuration.
 *
 * <p>The synchronization is deliberately best-effort. A malformed workspace or
 * an unexpected generator configuration must never make an MCreator build fail.</p>
 */
final class RecipeProtectorSync {

    private static final String MANAGED_START = "// >>> recipe_protector managed block >>>";
    private static final String MANAGED_END = "// <<< recipe_protector managed block <<<";
    private static final Pattern MANAGED_BLOCK = Pattern.compile(
            "(?s)" + Pattern.quote(MANAGED_START) + ".*?" + Pattern.quote(MANAGED_END));

    private static final String DATA_DIRECTORY = ".recipe_protector";
    private static final String SCRIPT_NAME = "postprocess.gradle";
    private static final String CONFIG_NAME = "config.json";
    private static final String SCRIPT_RESOURCE = "/gradle/postprocess.gradle";
    private static final String LEGACY_API_ID = "recipe_protector_postprocess";
    private static final int PROCESSOR_REVISION = 2;

    private static final Pattern MOD_ID_PATTERN = Pattern.compile("[a-z][a-z0-9_]*(?:\\.[a-z][a-z0-9_]*)*");
    private static final Set<String> SUPPORTED_FLAVORS = Set.of("FORGE", "NEOFORGE", "FABRIC");

    private RecipeProtectorSync() {
    }

    static void sync(MCreator mcreator) {
        if (mcreator == null) {
            return;
        }

        try {
            sync(mcreator.getWorkspace());
        } catch (Exception | LinkageError exception) {
            warn("Could not synchronize the MCreator workspace", exception);
        }
    }

    static void sync(Workspace workspace) {
        if (workspace == null) {
            return;
        }

        synchronized (RecipeProtectorSync.class) {
            try {
                synchronizeWorkspace(workspace);
            } catch (Exception | LinkageError exception) {
                warn("Could not synchronize the MCreator workspace", exception);
            }
        }
    }

    private static void synchronizeWorkspace(Workspace workspace) throws IOException {
        File workspaceFolder = workspace.getWorkspaceFolder();
        if (workspaceFolder == null) {
            warn("The workspace folder is not available", null);
            return;
        }

        WorkspaceSettings settings = workspace.getWorkspaceSettings();
        boolean legacyApiRemoved = removeLegacyApiDependency(workspace, settings);

        GeneratorConfiguration generatorConfiguration = workspace.getGeneratorConfiguration();
        String modId = settings == null ? null : settings.getModID();
        String flavor = generatorConfiguration == null || generatorConfiguration.getGeneratorFlavor() == null
                ? null
                : generatorConfiguration.getGeneratorFlavor().name();
        String minecraftVersion = generatorConfiguration == null
                ? null
                : generatorConfiguration.getGeneratorMinecraftVersion();

        File buildGradle = new File(workspaceFolder, "build.gradle");
        if (!isTargetConfiguration(modId, flavor, minecraftVersion)) {
            boolean changed = removeManagedBlock(buildGradle);
            if (changed || legacyApiRemoved) {
                clearGradleCache(workspace);
            }
            return;
        }

        if (!buildGradle.isFile()) {
            if (legacyApiRemoved) {
                clearGradleCache(workspace);
            }
            warn("build.gradle is not available; the workspace is not ready for synchronization", null);
            return;
        }

        String script = readResource(SCRIPT_RESOURCE);
        if (script == null) {
            if (legacyApiRemoved) {
                clearGradleCache(workspace);
            }
            warn("Bundled Gradle post-processor resource is missing", null);
            return;
        }

        File dataDirectory = new File(workspaceFolder, DATA_DIRECTORY);
        boolean changed = writeIfChanged(new File(dataDirectory, SCRIPT_NAME), script);
        changed |= writeIfChanged(new File(dataDirectory, CONFIG_NAME),
                createConfigJson(modId, flavor, minecraftVersion));

        String originalBuildGradle = Files.readString(buildGradle.toPath(), StandardCharsets.UTF_8);
        String newline = originalBuildGradle.contains("\r\n") ? "\r\n" : "\n";
        String updatedBuildGradle = replaceOrAppendManagedBlock(originalBuildGradle, newline);
        if (!updatedBuildGradle.equals(originalBuildGradle)) {
            Files.writeString(buildGradle.toPath(), updatedBuildGradle, StandardCharsets.UTF_8);
            changed = true;
        }

        if (changed) {
            clearGradleCache(workspace);
            log("Synchronized recipe post-processing for " + modId + " (" + flavor + ", MC " + minecraftVersion + ").");
        } else if (legacyApiRemoved) {
            clearGradleCache(workspace);
        }
    }

    private static boolean isTargetConfiguration(String modId, String flavor, String minecraftVersion) {
        if (modId == null || !MOD_ID_PATTERN.matcher(modId).matches()) {
            return false;
        }
        if (flavor == null || !SUPPORTED_FLAVORS.contains(flavor)) {
            return false;
        }
        return isAtLeast26_3(minecraftVersion);
    }

    private static boolean isAtLeast26_3(String version) {
        if (version == null) {
            return false;
        }

        String[] parts = version.split("\\.");
        if (parts.length < 2) {
            return false;
        }

        try {
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            return major > 26 || (major == 26 && minor >= 3);
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private static String replaceOrAppendManagedBlock(String content, String newline) {
        String block = createManagedBlock(newline);
        Matcher matcher = MANAGED_BLOCK.matcher(content);
        if (matcher.find()) {
            return matcher.replaceFirst(Matcher.quoteReplacement(block));
        }

        String trimmed = content.stripTrailing();
        if (trimmed.isEmpty()) {
            return block + newline;
        }
        return trimmed + newline + newline + block + newline;
    }

    private static String createManagedBlock(String newline) {
        return MANAGED_START + newline
                + "// Managed by Recipe Protector. This block is overwritten during workspace synchronization." + newline
                + "if (file('.recipe_protector/postprocess.gradle').exists()) {" + newline
                + "    apply from: '.recipe_protector/postprocess.gradle'" + newline
                + "}" + newline
                + MANAGED_END;
    }

    private static boolean removeManagedBlock(File buildGradle) throws IOException {
        if (!buildGradle.isFile()) {
            return false;
        }

        String content = Files.readString(buildGradle.toPath(), StandardCharsets.UTF_8);
        Matcher matcher = MANAGED_BLOCK.matcher(content);
        if (!matcher.find()) {
            return false;
        }

        String newline = content.contains("\r\n") ? "\r\n" : "\n";
        String updated = matcher.replaceFirst("").stripTrailing() + newline;
        Files.writeString(buildGradle.toPath(), updated, StandardCharsets.UTF_8);
        return true;
    }

    private static boolean removeLegacyApiDependency(Workspace workspace, WorkspaceSettings settings) {
        if (settings == null) {
            return false;
        }

        Set<String> rawDependencies = settings.getMCreatorDependenciesRaw();
        if (rawDependencies == null || !rawDependencies.contains(LEGACY_API_ID)) {
            return false;
        }

        Set<String> updated = new LinkedHashSet<>(rawDependencies);
        updated.remove(LEGACY_API_ID);
        settings.setMCreatorDependencies(updated);
        workspace.markDirty();
        log("Removed legacy API dependency " + LEGACY_API_ID + ".");
        return true;
    }

    private static String createConfigJson(String modId, String flavor, String minecraftVersion) {
        return "{\n"
                + "  \"modid\": " + quote(modId) + ",\n"
                + "  \"flavor\": " + quote(flavor) + ",\n"
                + "  \"minecraftVersion\": " + quote(minecraftVersion) + ",\n"
                + "  \"processorRevision\": " + PROCESSOR_REVISION + "\n"
                + "}\n";
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder(value.length() + 2);
        result.append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (character < 0x20) {
                        result.append(String.format("\\u%04x", (int) character));
                    } else {
                        result.append(character);
                    }
                }
            }
        }
        return result.append('"').toString();
    }

    private static String readResource(String resourceName) {
        try (InputStream stream = RecipeProtectorSync.class.getResourceAsStream(resourceName)) {
            if (stream == null) {
                return null;
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            warn("Could not read " + resourceName, exception);
            return null;
        }
    }

    private static boolean writeIfChanged(File file, String content) throws IOException {
        if (file.isFile()) {
            String existing = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            if (existing.equals(content)) {
                return false;
            }
        }

        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Could not create directory " + parent.getName());
        }
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
        return true;
    }

    private static void clearGradleCache(Workspace workspace) {
        try {
            GradleUtils.clearGradleConfigurationCache(workspace);
        } catch (Exception | LinkageError exception) {
            warn("Could not clear the Gradle configuration cache", exception);
        }
    }

    private static void log(String message) {
        System.out.println("[Recipe Protector] " + message);
    }

    private static void warn(String message, Throwable throwable) {
        System.err.println("[Recipe Protector] " + message);
        if (throwable != null) {
            throwable.printStackTrace(System.err);
        }
    }
}
