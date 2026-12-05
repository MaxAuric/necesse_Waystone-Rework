package waystonerework.patches;

import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import net.bytebuddy.asm.Advice;

/**
 * Enforces a clean 20-character maximum on custom settlement names (StaticMessage)
 * so settlement names always fit cleanly inside Homestone and Waystone menus.
 */
@ModMethodPatch(
        target = NetworkSettlementData.class,
        name = "setName",
        arguments = {GameMessage.class}
)
public class SettlementNameLimitPatch {

    public static final int MAX_SETTLEMENT_NAME_LENGTH = 20;

    @Advice.OnMethodEnter
    static void onEnter(@Advice.Argument(value = 0, readOnly = false) GameMessage name) {
        name = clampSettlementName(name);
    }

    public static GameMessage clampSettlementName(GameMessage name) {
        if (name instanceof StaticMessage) {
            String text = ((StaticMessage) name).translate();
            if (text != null && text.length() > MAX_SETTLEMENT_NAME_LENGTH) {
                return new StaticMessage(text.substring(0, MAX_SETTLEMENT_NAME_LENGTH).trim());
            }
        }
        return name;
    }
}
