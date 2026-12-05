package waystonerework.patches;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormTextInput;
import net.bytebuddy.asm.Advice;
import waystonerework.ui.CounterTextInput;

import java.awt.Rectangle;

/**
 * Draws the live "X/20" counter inside the right edge of vanilla FormTextInputs
 * that we limited to 20 characters (specifically SettlementSettingsForm.nameInput).
 */
@ModMethodPatch(
        target = FormTextInput.class,
        name = "draw",
        arguments = {TickManager.class, PlayerMob.class, Rectangle.class}
)
public class FormTextInputCounterPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.This FormTextInput self) {
        drawIfLimited(self);
    }

    public static void drawIfLimited(FormTextInput self) {
        if (self != null && !(self instanceof CounterTextInput)
                && self.getMaxLength() == SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH) {
            CounterTextInput.drawCounter(self, SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH);
        }
    }
}
