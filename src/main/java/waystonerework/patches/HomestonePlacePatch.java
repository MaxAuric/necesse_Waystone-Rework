package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Registers a placed Homestone in WaystoneNetworkWorldData so other settlements can travel to it.
 */
@ModMethodPatch(
        target = HomestoneObject.class,
        name = "placeObject",
        arguments = {Level.class, int.class, int.class, int.class, int.class, boolean.class}
)
public class HomestonePlacePatch {

    @Advice.OnMethodExit
    static void onExit(
            @Advice.Argument(0) Level level,
            @Advice.Argument(2) int tileX,
            @Advice.Argument(3) int tileY
    ) {
        registerPlacedHomestone(level, tileX, tileY);
    }

    public static void registerPlacedHomestone(Level level, int tileX, int tileY) {
        if (level == null || !level.isServer()) {
            return;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        if (settlementsData == null) {
            return;
        }
        ServerSettlementData settlement = settlementsData.getServerDataAtTile(level.getIdentifier(), tileX, tileY);
        if (settlement != null) {
            NetworkSettlementData netData = settlementsData.getNetworkData(settlement.uniqueID);
            boolean isPrivate = netData != null ? netData.isPrivate() : true;
            WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
            if (network != null) {
                network.registerHomestone(settlement.uniqueID, level.getIdentifier(), tileX, tileY, isPrivate);
            }
        }
    }
}
