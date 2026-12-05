package waystonerework.patches;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormTextInput;
import net.bytebuddy.asm.Advice;
import waystonerework.ui.CounterTextInput;

import java.awt.Rectangle;

/**
 * Automatically enforces the hard 20-character limit and draws the live "X/20" counter
 * inside Necesse's native settlement name inputs (both SettlementSettingsForm and
 * SettlementNameContainerForm, identified reliably by their settlement.defname placeholder).
 */
@ModMethodPatch(
        target = FormTextInput.class,
        name = "draw",
        arguments = {TickManager.class, PlayerMob.class, Rectangle.class}
)
public class FormTextInputCounterPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.This FormTextInput self) {
        handleSettlementNameInput(self);
    }

    public static void handleSettlementNameInput(FormTextInput self) {
        if (self == null || self instanceof CounterTextInput) {
            return;
        }
        if (isSettlementNameInput(self)) {
            int limit = SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH;
            if (self.getMaxLength() != limit) {
                self.setMaxLength(limit);
                String text = self.getText();
                if (text != null && text.length() > limit) {
                    self.setText(text.substring(0, limit));
                }
            }
            CounterTextInput.drawCounter(self, limit);
        }
    }

    private static boolean isSettlementNameInput(FormTextInput input) {
        if (input.placeHolder instanceof LocalMessage) {
            LocalMessage lm = (LocalMessage) input.placeHolder;
            return "settlement".equals(lm.category) && "defname".equals(lm.key);
        }
        return false;
    }
}
