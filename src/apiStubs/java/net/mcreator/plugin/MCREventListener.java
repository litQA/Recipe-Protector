package net.mcreator.plugin;

/**
 * Compile-time API stub for the MCreator plugin event listener contract.
 */
public interface MCREventListener<T extends MCREvent> {
    void eventTriggered(T event);
}
