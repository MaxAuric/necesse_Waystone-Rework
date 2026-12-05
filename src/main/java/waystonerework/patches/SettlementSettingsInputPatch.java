package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModConstructorPatch;
import necesse.engine.network.client.Client;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementContainerForm;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementSettingsForm;
import necesse.inventory.container.settlement.SettlementContainer;
import net.bytebuddy.asm.Advice;

import java.lang.reflect.Field;

/**
 * Top-level constructor patch on SettlementSettingsForm that enforces a hard 20-char
 * typing limit on nameInput immediately on construction so FormTextInputCounterPatch
 * draws the live "X/20" counter inside the settlement rename box.
 */
@ModConstructorPatch(
        target = SettlementSettingsForm.class,
        arguments = {Client.class, SettlementContainer.class, SettlementContainerForm.class}
)
public class SettlementSettingsInputPatch {

    private static Field nameInputField;

    @Advice.OnMethodExit
    static void onExit(@Advice.This SettlementSettingsForm self) {
        applyMaxLength(self);
    }

    public static void applyMaxLength(SettlementSettingsForm self) {
        if (self == null) {
            return;
        }
        try {
            if (nameInputField == null) {
                nameInputField = SettlementSettingsForm.class.getDeclaredField("nameInput");
                nameInputField.setAccessible(true);
            }
            Object val = nameInputField.get(self);
            if (val instanceof FormTextInput) {
                FormTextInput input = (FormTextInput) val;
                input.setMaxLength(SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH);
                String text = input.getText();
                if (text != null && text.length() > SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH) {
                    input.setText(text.substring(0, SettlementNameLimitPatch.MAX_SETTLEMENT_NAME_LENGTH));
                }
            }
        } catch (Exception ignored) {
            // Never crash UI if field layout changes
        }
    }
}
