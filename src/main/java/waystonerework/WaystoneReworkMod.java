package waystonerework;

import necesse.engine.modLoader.annotations.ModEntry;

@ModEntry
public class WaystoneReworkMod {

    public void init() {
        System.out.println("[Waystone Rework] Mod initialized for Necesse 1.4.0!");
    }

    public void initResources() {
        // Native resources and locale/*.lang files are loaded automatically by Necesse
    }

    public void postInit() {
        WaystoneReworkRecipes.registerRecipes();
    }
}
