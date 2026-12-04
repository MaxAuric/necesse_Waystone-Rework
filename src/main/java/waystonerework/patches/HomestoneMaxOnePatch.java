package waystonerework.patches;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.HomestoneObjectItem;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.gameObject.ObjectPlaceOption;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;

import java.awt.Point;
import java.awt.geom.Line2D;

/**
 * Enforces the max-1 Homestone per settlement rule cleanly without consuming the item.
 */
public class HomestoneMaxOnePatch {

    public static final String ALREADY_HAS_HOMESTONE = "alreadyhashomestone";

    @ModMethodPatch(
            target = HomestoneObjectItem.class,
            name = "canPlace",
            arguments = {Level.class, ObjectPlaceOption.class, PlayerMob.class, Line2D.class, InventoryItem.class, GNDItemMap.class}
    )
    public static class CanPlacePatch {
        @Advice.OnMethodExit
        static void onExit(
                @Advice.Argument(0) Level level,
                @Advice.Argument(1) ObjectPlaceOption placeOption,
                @Advice.Return(readOnly = false) String result
        ) {
            if (result == null) {
                result = checkAlreadyHasHomestone(level, placeOption);
            }
        }
    }

    @ModMethodPatch(
            target = HomestoneObjectItem.class,
            name = "onAttemptPlace",
            arguments = {Level.class, int.class, int.class, PlayerMob.class, InventoryItem.class, GNDItemMap.class, String.class}
    )
    public static class AttemptPlacePatch {
        @Advice.OnMethodEnter
        static void onEnter(
                @Advice.Argument(0) Level level,
                @Advice.Argument(3) PlayerMob player,
                @Advice.Argument(6) String error
        ) {
            notifyIfAlreadyHasHomestone(level, player, error);
        }
    }

    public static String checkAlreadyHasHomestone(Level level, ObjectPlaceOption placeOption) {
        if (level == null || !level.isServer() || placeOption == null) {
            return null;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        if (settlementsData == null) {
            return null;
        }
        ServerSettlementData settlement = settlementsData.getServerDataAtTile(
                level.getIdentifier(), placeOption.tileX, placeOption.tileY);
        if (settlement == null) {
            return null;
        }
        Point existing = settlement.getHomestoneTile();
        if (existing != null) {
            if (level.getObject(existing.x, existing.y) instanceof HomestoneObject) {
                return ALREADY_HAS_HOMESTONE;
            } else {
                // Clean up stale reference if the old Homestone is no longer there
                settlement.setHomestoneTile(null);
            }
        }
        return null;
    }

    public static void notifyIfAlreadyHasHomestone(Level level, PlayerMob player, String error) {
        if (level != null && level.isServer() && player != null && player.isServerClient()
                && ALREADY_HAS_HOMESTONE.equals(error)) {
            player.getServerClient().sendChatMessage(new LocalMessage("misc", "alreadyhashomestone"));
            player.endAttackHandler(false);
        }
    }
}
