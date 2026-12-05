package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import net.bytebuddy.asm.Advice;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Keeps WaystoneNetworkWorldData's cached privacy flag in sync whenever a settlement
 * is toggled between Public and Private.
 */
@ModMethodPatch(
        target = NetworkSettlementData.class,
        name = "setPrivate",
        arguments = {boolean.class}
)
public class SettlementPrivacyPatch {

    @Advice.OnMethodExit
    static void onExit(
            @Advice.This NetworkSettlementData self,
            @Advice.Argument(0) boolean isPrivate
    ) {
        syncPrivacy(self, isPrivate);
    }

    public static void syncPrivacy(NetworkSettlementData self, boolean isPrivate) {
        if (self == null || self.level == null || !self.level.isServer()) {
            return;
        }
        WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(self.level);
        if (network != null) {
            network.updatePrivacy(self.uniqueID, isPrivate);
        }
    }
}
