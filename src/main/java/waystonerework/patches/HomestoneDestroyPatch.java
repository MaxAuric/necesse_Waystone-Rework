package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.Attacker;
import necesse.entity.pickup.ItemPickupEntity;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;
import waystonerework.world.WaystoneNetworkWorldData;

import java.util.ArrayList;

/**
 * Removes a destroyed/mined Homestone from WaystoneNetworkWorldData immediately.
 */
@ModMethodPatch(
        target = HomestoneObject.class,
        name = "onDestroyed",
        arguments = {Level.class, int.class, int.class, int.class, Attacker.class, ServerClient.class, ArrayList.class}
)
public class HomestoneDestroyPatch {

    @Advice.OnMethodEnter
    static void onEnter(
            @Advice.Argument(0) Level level,
            @Advice.Argument(2) int tileX,
            @Advice.Argument(3) int tileY
    ) {
        unregisterDestroyedHomestone(level, tileX, tileY);
    }

    public static void unregisterDestroyedHomestone(Level level, int tileX, int tileY) {
        if (level == null || !level.isServer()) {
            return;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        if (settlementsData == null) {
            return;
        }
        ServerSettlementData settlement = settlementsData.getServerDataAtTile(level.getIdentifier(), tileX, tileY);
        if (settlement != null) {
            WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
            if (network != null) {
                network.unregisterHomestone(settlement.uniqueID);
            }
        }
    }
}
