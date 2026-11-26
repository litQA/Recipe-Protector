package net.mcreator.plugin.events.workspace;

import net.mcreator.plugin.MCREvent;
import net.mcreator.workspace.Workspace;

/**
 * Compile-time API stub for MCreator workspace save events.
 */
public class WorkspaceSavedEvent extends MCREvent {

    protected WorkspaceSavedEvent(Workspace workspace) {
    }

    public Workspace getWorkspace() {
        return null;
    }

    public static class AfterSaving extends WorkspaceSavedEvent {
        public AfterSaving(Workspace workspace) {
            super(workspace);
        }
    }
}
