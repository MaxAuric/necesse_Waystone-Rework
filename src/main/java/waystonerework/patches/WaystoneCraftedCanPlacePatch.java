package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.util.GameMath;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.WaystoneObjectItem;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

import java.awt.geom.Line2D;

/**
 * Allows crafted Waystones (which have settlementUniqueID == 0) to be placed
 * in any settlement by dynamically resolving the settlement ID at the target tile.
 * Note: Necesse settlementUniqueIDs are random signed ints (can be negative!), so
 * we must check != 0 (never > 0). We also restore 0 on exit so stacked crafted
 * Waystones remain unbound until actually placed.
 */
@ModMethodPatch(
        target = WaystoneObjectItem.class,
        name = "canPlace",
        arguments = {Level.class, int.class, int.class, PlayerMob.class, Line2D.class, InventoryItem.class, GNDItemMap.class}
)
public class WaystoneCraftedCanPlacePatch {

    @Advice.OnMethodEnter
    static boolean onEnter(
            @Advice.Argument(0) Level level,
            @Advice.Argument(1) int x,
            @Advice.Argument(2) int y,
            @Advice.Argument(5) InventoryItem item
    ) {
        return temporarilyBindSettlement(level, GameMath.getTileCoordinate(x), GameMath.getTileCoordinate(y), item);
    }

    @Advice.OnMethodExit
    static void onExit(
            @Advice.Enter boolean wasUnbound,
            @Advice.Argument(5) InventoryItem item
    ) {
        if (wasUnbound) {
            restoreUnbound(item);
        }
    }

    public static boolean temporarilyBindSettlement(Level level, int tileX, int tileY, InventoryItem item) {
        if (level == null || item == null) {
            return false;
        }
        GNDItemMap gnd = item.getGndData();
        if (gnd.getInt("settlementUniqueID") != 0) {
            return false;
        }
        SettlementsWorldData data = SettlementsWorldData.getSettlementsData(level);
        if (data == null) {
            return false;
        }
        int settlementID = data.getSettlementUniqueIDAtTile(level.getIdentifier(), tileX, tileY);
        if (settlementID != 0) {
            gnd.setInt("settlementUniqueID", settlementID);
            return true;
        }
        return false;
    }

    public static void restoreUnbound(InventoryItem item) {
        if (item != null) {
            item.getGndData().setInt("settlementUniqueID", 0);
        }
    }
}
