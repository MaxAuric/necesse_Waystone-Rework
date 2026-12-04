package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;

/**
 * Guarantees at least 2 Waystone slots from the start so early crafted Waystones
 * can be used immediately, while still scaling natively up to 10 via boss progression.
 */
@ModMethodPatch(target = ServerSettlementData.class, name = "getMaxWaystones", arguments = {})
public class SettlementMinWaystonesPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.Return(readOnly = false) int maxWaystones) {
        if (maxWaystones < 2) {
            maxWaystones = 2;
        }
    }
}
