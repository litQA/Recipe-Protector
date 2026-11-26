package net.mcreator.workspace;

import java.io.Closeable;

import net.mcreator.generator.GeneratorConfiguration;
import net.mcreator.workspace.settings.WorkspaceSettings;

/**
 * Compile-time API stub for the MCreator workspace. The real class inherits
 * getWorkspaceFolder() and getGeneratorConfiguration() from provider interfaces;
 * declaring them here preserves the same JVM method descriptors.
 */
public class Workspace implements Closeable {

    public java.io.File getWorkspaceFolder() {
        return null;
    }

    public WorkspaceSettings getWorkspaceSettings() {
        return null;
    }

    public GeneratorConfiguration getGeneratorConfiguration() {
        return null;
    }

    public void markDirty() {
    }

    @Override
    public void close() {
    }
}
