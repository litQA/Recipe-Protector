package com.litqa.recipeprotector;

import net.mcreator.plugin.JavaPlugin;
import net.mcreator.plugin.Plugin;
import net.mcreator.plugin.events.workspace.MCreatorLoadedEvent;
import net.mcreator.plugin.events.workspace.WorkspaceBuildStartedEvent;
import net.mcreator.plugin.events.workspace.WorkspaceSavedEvent;
import net.mcreator.plugin.events.workspace.WorkspaceTaskFinishedEvent;

/**
 * MCreator entry point. The plugin keeps a managed Gradle block in each supported
 * workspace so that generated recipe resources are post-processed before packaging.
 */
public final class RecipeProtectorPlugin extends JavaPlugin {

    public RecipeProtectorPlugin(Plugin plugin) {
        super(plugin);

        addListener(MCreatorLoadedEvent.class, event -> RecipeProtectorSync.sync(event.getMCreator()));
        addListener(WorkspaceSavedEvent.AfterSaving.class, event -> RecipeProtectorSync.sync(event.getWorkspace()));
        addListener(WorkspaceBuildStartedEvent.class, event -> RecipeProtectorSync.sync(event.getMCreator()));
        addListener(WorkspaceTaskFinishedEvent.TaskSuccessful.class,
                event -> RecipeProtectorSync.sync(event.getMCreator()));

        System.out.println("[Recipe Protector] Plugin initialized.");
    }
}
