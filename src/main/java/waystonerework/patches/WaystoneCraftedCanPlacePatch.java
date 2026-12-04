package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.WaystoneObjectItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

import java.awt.geom.Line2D;

/**
 * Allows crafted Waystones (which have no settlementUniqueID yet) to automatically
 * bind to the settlement where the player is placing them.
 */
@ModMethodPatch(
        target = WaystoneObjectItem.class,
        name = "canPlace",
        arguments = {Level.class, int.class, int.class, PlayerMob.class, Line2D.class, InventoryItem.class, GNDItemMap.class}
)
public class WaystoneCraftedCanPlacePatch {

    @Advice.OnMethodEnter
    static void onEnter(
            @Advice.Argument(0) Level level,
            @Advice.Argument(1) int x,
            @Advice.Argument(2) int y,
            @Advice.Argument(5) InventoryItem item
    ) {
        bindSettlementIfMissing(level, x / 32, y / 32, item);
    }

    public static void bindSettlementIfMissing(Level level, int tileX, int tileY, InventoryItem item) {
        if (level == null || item == null) {
            return;
        }
        GNDItemMap gnd = item.getGndData();
        if (gnd.getInt("settlementUniqueID") != 0) {
            return;
        }
        SettlementsWorldData data = SettlementsWorldData.getSettlementsData(level);
        if (data == null) {
            return;
        }
        int settlementID = data.getSettlementUniqueIDAtTile(level.getIdentifier(), tileX, tileY);
        if (settlementID > 0) {
            gnd.setInt("settlementUniqueID", settlementID);
        }
    }
}
