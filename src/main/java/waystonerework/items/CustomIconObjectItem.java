package waystonerework.items;

import necesse.gfx.gameTexture.GameTexture;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.level.gameObject.GameObject;

/**
 * ObjectItem that loads a simplified 32x32 inventory icon from resources/items/<iconName>.png
 * while the placed world object renders its detailed multi-tile animated spritesheet.
 */
public class CustomIconObjectItem extends ObjectItem {

    private final String iconName;

    public CustomIconObjectItem(GameObject object, String iconName) {
        super(object);
        this.iconName = iconName;
    }

    @Override
    public void loadItemTextures() {
        this.itemTexture = GameTexture.fromFile("items/" + iconName);
    }
}
