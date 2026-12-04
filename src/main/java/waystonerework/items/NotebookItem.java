package waystonerework.items;

import necesse.inventory.item.Item;

/**
 * Editable Minecraft-style Notebook item crafted from 1 base Book.
 * Phase 2 registers the item, icon, and recipe; Phase 5 wires up the multipage UI & GNDData storage.
 */
public class NotebookItem extends Item {

    public static final String ITEM_ID = "waystonenotebook";

    public NotebookItem() {
        super(1);
        this.rarity = Rarity.COMMON;
    }
}
