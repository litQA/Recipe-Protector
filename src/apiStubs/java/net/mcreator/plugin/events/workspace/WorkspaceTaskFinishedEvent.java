package net.mcreator.plugin.events.workspace;

import net.mcreator.plugin.MCREvent;
import net.mcreator.ui.MCreator;

/**
 * Compile-time API stub for MCreator Gradle task completion events.
 */
public class WorkspaceTaskFinishedEvent extends MCREvent {

    public WorkspaceTaskFinishedEvent(MCreator mcreator) {
    }

    public MCreator getMCreator() {
        return null;
    }

    public static class TaskSuccessful extends WorkspaceTaskFinishedEvent {
        public TaskSuccessful(MCreator mcreator) {
            super(mcreator);
        }
    }
}
