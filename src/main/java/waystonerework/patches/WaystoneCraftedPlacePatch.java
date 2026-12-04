package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.WaystoneObjectItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

/**
 * Ensures crafted Waystones bind to the current settlement on the server right before placement.
 */
@ModMethodPatch(
        target = WaystoneObjectItem.class,
        name = "onPlaceObject",
        arguments = {GameObject.class, Level.class, int.class, int.class, int.class, int.class, ServerClient.class, InventoryItem.class}
)
public class WaystoneCraftedPlacePatch {

    @Advice.OnMethodEnter
    static void onEnter(
            @Advice.Argument(1) Level level,
            @Advice.Argument(3) int tileX,
            @Advice.Argument(4) int tileY,
            @Advice.Argument(7) InventoryItem item
    ) {
        WaystoneCraftedCanPlacePatch.bindSettlementIfMissing(level, tileX, tileY, item);
    }
}
