package waystonerework.containers;

import necesse.engine.localization.Localization;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;
import waystonerework.ui.CounterTextInput;
import waystonerework.world.WaystoneNetworkWorldData;

import java.awt.Color;

/**
 * Clean UI for Global Portals:
 * - Valheim Portal: minimal box with portal name input (live 0/20 counter), status line, and Save button.
 * - Globalstone: portal name input (live 0/20 counter), Save button, status line, and Teleport button below.
 */
public class PortalMenuContainerForm extends ContainerForm<PortalMenuContainer> {

    private static final int FORM_WIDTH = 480;

    public PortalMenuContainerForm(Client client, PortalMenuContainer container) {
        super(client, FORM_WIDTH, container.isGlobalstone ? 182 : 136, container);

        String title = Localization.translate("object", container.isGlobalstone ? "globalstone" : "valheimportal");
        this.addComponent(new FormLabel(title, new FontOptions(18), FormLabel.ALIGN_MID, FORM_WIDTH / 2, 10, FORM_WIDTH - 24));

        // Label above input
        this.addComponent(new FormLabel(
                Localization.translate("waystonerework", "portalname"),
                new FontOptions(13),
                FormLabel.ALIGN_LEFT,
                16,
                38,
                FORM_WIDTH - 32
        ));

        // Name input: strictly alphanumeric [A-Za-z0-9], case-sensitive, SIZE_20 + wide box so even 20 'm's never overlap 20/20
        int saveBtnW = 86;
        int inputW = FORM_WIDTH - 32 - saveBtnW - 8;
        CounterTextInput nameInput = this.addComponent(new CounterTextInput(
                16,
                58,
                FormInputSize.SIZE_20,
                inputW,
                WaystoneNetworkWorldData.MAX_PORTAL_NAME_LENGTH,
                true
        ));
        nameInput.setText(container.currentName != null ? container.currentName : "");
        nameInput.setTyping(true);
        nameInput.onSubmit(e -> container.renamePortal.runAndSend(nameInput.getText()));

        FormTextButton saveBtn = this.addComponent(new FormTextButton(
                Localization.translate("waystonerework", "save"),
                16 + inputW + 8,
                58,
                saveBtnW,
                FormInputSize.SIZE_20,
                ButtonColor.BASE
        ));
        saveBtn.onClicked(e -> container.renamePortal.runAndSend(nameInput.getText()));

        // Connection status line
        WaystoneNetworkWorldData.PortalLinkStatus status = container.getLinkStatus();
        String statusKey;
        Color statusColor;
        if (!container.canUse) {
            statusKey = "portalstatusnoperm";
            statusColor = new Color(255, 110, 95);
        } else {
            switch (status) {
                case LINKED:
                    statusKey = "portalstatuslinked";
                    statusColor = new Color(110, 235, 130);
                    break;
                case DUPLICATE_CONFLICT:
                    statusKey = "portalstatusduplicate";
                    statusColor = new Color(255, 175, 85);
                    break;
                case SAME_SETTLEMENT_BLOCKED:
                    statusKey = "portalstatussamesettlement";
                    statusColor = new Color(255, 130, 95);
                    break;
                case INCURSION_BLOCKED:
                    statusKey = "portalstatusincursion";
                    statusColor = new Color(255, 110, 95);
                    break;
                case UNNAMED:
                    statusKey = "portalstatusunnamed";
                    statusColor = new Color(190, 190, 190);
                    break;
                default:
                    statusKey = "portalstatusunpaired";
                    statusColor = new Color(210, 200, 150);
                    break;
            }
        }
        this.addComponent(new FormLabel(
                Localization.translate("ui", statusKey),
                new FontOptions(13).color(statusColor),
                FormLabel.ALIGN_MID,
                FORM_WIDTH / 2,
                104,
                FORM_WIDTH - 24
        ));

        // Globalstone-only Teleport button below
        if (container.isGlobalstone) {
            boolean canTeleport = (status == WaystoneNetworkWorldData.PortalLinkStatus.LINKED) && container.canUse;
            FormTextButton tpBtn = this.addComponent(new FormTextButton(
                    Localization.translate("waystonerework", "teleport"),
                    16,
                    138,
                    FORM_WIDTH - 32,
                    FormInputSize.SIZE_32,
                    canTeleport ? ButtonColor.GREEN : ButtonColor.BASE
            ));
            tpBtn.setActive(canTeleport);
            tpBtn.onClicked(e -> container.teleportAction.runAndSend());
        }

        this.onWindowResized(WindowManager.getWindow());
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
