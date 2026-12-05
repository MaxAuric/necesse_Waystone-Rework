package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModConstructorPatch;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.Client;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementContainerForm;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementSettingsForm;
import necesse.inventory.container.settlement.SettlementContainer;
import net.bytebuddy.asm.Advice;

import java.lang.reflect.Field;

/**
 * Enforces a hard 20-character typing limit on Necesse's settlement rename FormTextInput
 * both right on construction and on update(), enabling FormTextInputCounterPatch to render "X/20".
 */
public class SettlementSettingsInputPatch {

    private static Field nameInputField;

    @ModConstructorPatch(
            target = SettlementSettingsForm.class,
            arguments = {Client.class, SettlementContainer.class, SettlementContainerForm.class}
    )
    public static class ConstructorPatch {
        @Advice.OnMethodExit
        static void onExit(@Advice.This SettlementSettingsForm self) {
            applyMaxLength(self);
        }
    }

    @ModMethodPatch(
            target = SettlementSettingsForm.class,
            name = "update",
            arguments = {}
    )
    public static class UpdatePatch {
        @Advice.OnMethodExit
        static void onExit(@Advice.This SettlementSettingsForm self) {
            applyMaxLength(self);
        }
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
