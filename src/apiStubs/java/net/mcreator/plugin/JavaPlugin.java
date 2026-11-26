package net.mcreator.plugin;

/**
 * Compile-time API stub for the MCreator Java plugin base class.
 */
public abstract class JavaPlugin implements Comparable<JavaPlugin> {

    protected final Plugin plugin;

    protected JavaPlugin(Plugin plugin) {
        this.plugin = plugin;
    }

    public Plugin getPlugin() {
        return plugin;
    }

    public <T extends MCREvent> void addListener(Class<T> eventType, MCREventListener<T> listener) {
        // The MCreator runtime provides the implementation.
    }

    @Override
    public int compareTo(JavaPlugin other) {
        return 0;
    }
}
