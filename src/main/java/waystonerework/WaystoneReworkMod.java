package waystonerework;

import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.ItemRegistry;
import waystonerework.items.NotebookItem;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.objects.ValheimPortalObject;

@ModEntry
public class WaystoneReworkMod {

    public void init() {
        System.out.println("[Waystone Rework] Mod initialized for Necesse 1.4.0!");
        ValheimPortalObject.registerPortal();
        GlobalstoneObject.registerGlobalstone();
        ItemRegistry.registerItem(NotebookItem.ITEM_ID, new NotebookItem(), 10f, true);
    }

    public void initResources() {
        // Textures under resources/objects/, resources/items/ and locale/*.lang are loaded automatically
    }

    public void postInit() {
        WaystoneReworkRecipes.registerRecipes();
    }
}
