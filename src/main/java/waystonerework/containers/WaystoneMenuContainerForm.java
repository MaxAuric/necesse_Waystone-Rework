package waystonerework.containers;

import necesse.engine.localization.Localization;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.gfx.GameBackground;
import necesse.gfx.forms.components.FormBreakLine;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

import java.awt.Rectangle;

/**
 * Compact vertical mini-menu for local Waystones:
 * - Top option: the settlement's Homestone (clean settlement name + hover tooltip)
 * - Below: scrollable list of other Waystones in the same settlement (Waystone <-> Waystone)
 */
public class WaystoneMenuContainerForm extends ContainerForm<WaystoneMenuContainer> {

    private static final int FORM_WIDTH = 360;
    private static final int FORM_HEIGHT = 330;

    public WaystoneMenuContainerForm(Client client, WaystoneMenuContainer container) {
        super(client, FORM_WIDTH, FORM_HEIGHT, container);

        // Title
        this.addComponent(new FormLabel(
                Localization.translate("ui", "waystonemenutitle"),
                new FontOptions(18),
                FormLabel.ALIGN_MID,
                FORM_WIDTH / 2,
                10,
                FORM_WIDTH - 24
        ));

        // 1. FIRST OPTION (always top): Homestone of the settlement (clean name only, tooltip explains action)
        String fullSettlementName = (container.settlementName != null && !container.settlementName.isEmpty())
                ? container.settlementName
                : Localization.translate("object", "homestone");
        String displaySettlementName = truncate(fullSettlementName, 28);

        FormTextButton homestoneBtn = this.addComponent(new FormTextButton(
                displaySettlementName,
                14,
                40,
                FORM_WIDTH - 28,
                FormInputSize.SIZE_32,
                ButtonColor.GREEN
        ));
        homestoneBtn.setActive(container.hasHomestone);
        if (container.hasHomestone) {
            homestoneBtn.setTooltip(Localization.translate("ui", "waystonehomestonetip", "name", fullSettlementName));
        } else {
            homestoneBtn.setTooltip(Localization.translate("ui", "waystonenohomestone"));
        }
        homestoneBtn.onClicked(e -> container.teleportToHomestone.runAndSend());

        // Divider
        this.addComponent(new FormBreakLine(FormBreakLine.ALIGN_BEGINNING, 14, 82, FORM_WIDTH - 28, true));

        // 2. BELOW: Other local Waystones
        this.addComponent(new FormLabel(
                Localization.translate("ui", "waystoneotherlocal"),
                new FontOptions(14),
                FormLabel.ALIGN_LEFT,
                14,
                92,
                FORM_WIDTH - 28
        ));

        FormContentBox listBox = this.addComponent(new FormContentBox(12, 112, FORM_WIDTH - 24, 206, GameBackground.form));
        int innerW = listBox.getWidth() - listBox.getScrollBarWidth() - 10;

        if (container.otherWaystones.isEmpty()) {
            listBox.addComponent(new FormLabel(
                    Localization.translate("ui", "nootherwaystones"),
                    new FontOptions(13),
                    FormLabel.ALIGN_MID,
                    innerW / 2,
                    82,
                    innerW - 16
            ));
            listBox.setContentBox(new Rectangle(0, 0, innerW, 180));
        } else {
            int y = 6;
            for (WaystoneMenuContainer.WaystoneEntry entry : container.otherWaystones) {
                final int idx = entry.index;
                String fullWsName = entry.name;
                String displayWsName = truncate(fullWsName, 28);
                FormTextButton wsBtn = listBox.addComponent(new FormTextButton(
                        displayWsName,
                        4,
                        y,
                        innerW - 8,
                        FormInputSize.SIZE_24,
                        ButtonColor.BASE
                ));
                if (!displayWsName.equals(fullWsName)) {
                    wsBtn.setTooltip(fullWsName);
                }
                wsBtn.onClicked(e -> container.teleportToWaystone.runAndSend(idx));
                y += 30;
            }
            listBox.setContentBox(new Rectangle(0, 0, innerW, Math.max(y + 6, 180)));
        }

        this.onWindowResized(WindowManager.getWindow());
    }

    public static String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, Math.max(1, maxChars - 3)).trim() + "...";
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        this.setPosMiddle(window.getHudWidth() / 2, window.getHudHeight() / 2);
    }

    @Override
    public boolean shouldOpenInventory() {
        return false;
    }

    @Override
    public boolean shouldShowToolbar() {
        return false;
    }
}
