package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.WaystoneObjectItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

/**
 * Dynamically binds crafted Waystones (settlementUniqueID == 0) to the settlement
 * at the placement tile on the server, then restores 0 on the remaining item stack.
 */
@ModMethodPatch(
        target = WaystoneObjectItem.class,
        name = "onPlaceObject",
        arguments = {GameObject.class, Level.class, int.class, int.class, int.class, int.class, ServerClient.class, InventoryItem.class}
)
public class WaystoneCraftedPlacePatch {

    @Advice.OnMethodEnter
    static boolean onEnter(
            @Advice.Argument(1) Level level,
            @Advice.Argument(3) int tileX,
            @Advice.Argument(4) int tileY,
            @Advice.Argument(7) InventoryItem item
    ) {
        return WaystoneCraftedCanPlacePatch.temporarilyBindSettlement(level, tileX, tileY, item);
    }

    @Advice.OnMethodExit
    static void onExit(
            @Advice.Enter boolean wasUnbound,
            @Advice.Argument(7) InventoryItem item
    ) {
        if (wasUnbound) {
            WaystoneCraftedCanPlacePatch.restoreUnbound(item);
        }
    }
}
