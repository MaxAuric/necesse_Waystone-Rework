package waystonerework.containers;

import necesse.engine.localization.Localization;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.gfx.GameBackground;
import necesse.gfx.forms.components.FormBreakLine;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;
import necesse.inventory.container.object.HomestoneUpdateEvent;
import necesse.level.maps.levelData.settlementData.Waystone;
import waystonerework.ui.CounterTextInput;
import waystonerework.world.WaystoneNetworkWorldData;

import java.awt.Rectangle;

/**
 * Vertically split Homestone UI:
 * - Top half: Local settlement Waystones (teleport, rename, reorder, slot counter)
 * - Bottom half: Other accessible settlements' Homestones (same player / PlayerTeam)
 */
public class ReworkedHomestoneContainerForm extends ContainerForm<ReworkedHomestoneContainer> {

    private static final int FORM_WIDTH = 500;
    private static final int FORM_HEIGHT = 486;

    private final FormLabel waystonesHeader;
    private final FormContentBox waystonesBox;
    private final FormContentBox homestonesBox;
    private int renamingIndex = -1;

    public ReworkedHomestoneContainerForm(Client client, ReworkedHomestoneContainer container) {
        super(client, FORM_WIDTH, FORM_HEIGHT, container);

        // Main title (current settlement name or fallback)
        String titleText = (container.currentSettlementName != null && !container.currentSettlementName.isEmpty())
                ? WaystoneMenuContainerForm.truncate(container.currentSettlementName, 34)
                : Localization.translate("object", "homestone");
        this.addComponent(new FormLabel(titleText, new FontOptions(20), FormLabel.ALIGN_MID, FORM_WIDTH / 2, 10, FORM_WIDTH - 24));

        // --- TOP HALF: Local Waystones ---
        this.waystonesHeader = this.addComponent(new FormLabel("", new FontOptions(15), FormLabel.ALIGN_LEFT, 12, 38, FORM_WIDTH - 24));
        this.waystonesBox = this.addComponent(new FormContentBox(10, 58, FORM_WIDTH - 20, 178, GameBackground.form));

        // Divider between top and bottom halves
        this.addComponent(new FormBreakLine(FormBreakLine.ALIGN_BEGINNING, 12, 246, FORM_WIDTH - 24, true));

        // --- BOTTOM HALF: Other Settlements' Homestones ---
        String otherTitle = Localization.translate("ui", "homestoneotherbases");
        this.addComponent(new FormLabel(otherTitle, new FontOptions(15), FormLabel.ALIGN_LEFT, 12, 256, FORM_WIDTH - 24));
        this.homestonesBox = this.addComponent(new FormContentBox(10, 276, FORM_WIDTH - 20, 198, GameBackground.form));

        this.updateWaystones();
        this.updateOtherHomestones();

        // Refresh top half live whenever a Waystone is renamed/reordered/added
        container.onEvent(HomestoneUpdateEvent.class, e -> {
            this.renamingIndex = -1;
            this.updateWaystones();
        });

        this.onWindowResized(WindowManager.getWindow());
    }

    public void updateWaystones() {
        int count = this.container.waystones != null ? this.container.waystones.size() : 0;
        int max = this.container.maxWaystones;
        this.waystonesHeader.setText(Localization.translate("ui", "homestonewaystonesheader", "count", count, "max", max));

        this.waystonesBox.clearComponents();
        int boxInnerW = this.waystonesBox.getWidth() - this.waystonesBox.getScrollBarWidth() - 10;

        if (count == 0) {
            this.waystonesBox.addComponent(new FormLabel(
                    Localization.translate("ui", "homestonenowaystones"),
                    new FontOptions(14),
                    FormLabel.ALIGN_MID,
                    boxInnerW / 2,
                    72,
                    boxInnerW - 16
            ));
            this.waystonesBox.setContentBox(new Rectangle(0, 0, boxInnerW, 150));
            return;
        }

        int y = 6;
        for (int i = 0; i < count; i++) {
            final int index = i;
            Waystone ws = this.container.waystones.get(i);
            String wsName = (ws.name != null && !ws.name.isEmpty())
                    ? ws.name
                    : Localization.translate("object", "waystone") + " #" + (i + 1);

            if (this.renamingIndex == index) {
                int inputW = boxInnerW - 76;
                CounterTextInput nameInput = this.waystonesBox.addComponent(
                        new CounterTextInput(4, y + 2, FormInputSize.SIZE_20, inputW, 20)
                );
                nameInput.setText(wsName.length() > 20 ? wsName.substring(0, 20) : wsName);
                nameInput.setTyping(true);
                nameInput.onSubmit(e -> {
                    String newName = nameInput.getText().trim();
                    if (newName.length() > 20) {
                        newName = newName.substring(0, 20).trim();
                    }
                    if (!newName.isEmpty()) {
                        this.container.renameWaystone.runAndSend(index, newName);
                    }
                    this.renamingIndex = -1;
                    this.updateWaystones();
                });

                FormTextButton okBtn = this.waystonesBox.addComponent(
                        new FormTextButton("OK", 8 + inputW, y, 32, FormInputSize.SIZE_24, ButtonColor.GREEN)
                );
                okBtn.onClicked(e -> {
                    String newName = nameInput.getText().trim();
                    if (newName.length() > 20) {
                        newName = newName.substring(0, 20).trim();
                    }
                    if (!newName.isEmpty()) {
                        this.container.renameWaystone.runAndSend(index, newName);
                    }
                    this.renamingIndex = -1;
                    this.updateWaystones();
                });

                FormTextButton cancelBtn = this.waystonesBox.addComponent(
                        new FormTextButton("X", 44 + inputW, y, 28, FormInputSize.SIZE_24, ButtonColor.RED)
                );
                cancelBtn.onClicked(e -> {
                    this.renamingIndex = -1;
                    this.updateWaystones();
                });
            } else {
                int actionBtnW = 26;
                int mainBtnW = boxInnerW - (actionBtnW * 3 + 16);

                String displayWsName = WaystoneMenuContainerForm.truncate(wsName, 26);
                FormTextButton tpBtn = this.waystonesBox.addComponent(
                        new FormTextButton(displayWsName, 4, y, mainBtnW, FormInputSize.SIZE_24, ButtonColor.BASE)
                );
                if (!displayWsName.equals(wsName)) {
                    tpBtn.setTooltip(wsName);
                }
                tpBtn.onClicked(e -> this.container.useWaystone.runAndSend(index));

                // Move up
                FormTextButton upBtn = this.waystonesBox.addComponent(
                        new FormTextButton("^", 8 + mainBtnW, y, actionBtnW, FormInputSize.SIZE_24, ButtonColor.BASE)
                );
                upBtn.setActive(index > 0);
                upBtn.onClicked(e -> this.container.moveWaystoneUp.runAndSend(index, false));

                // Move down
                FormTextButton downBtn = this.waystonesBox.addComponent(
                        new FormTextButton("v", 12 + mainBtnW + actionBtnW, y, actionBtnW, FormInputSize.SIZE_24, ButtonColor.BASE)
                );
                downBtn.setActive(index < count - 1);
                downBtn.onClicked(e -> this.container.moveWaystoneDown.runAndSend(index, false));

                // Rename button
                FormTextButton renameBtn = this.waystonesBox.addComponent(
                        new FormTextButton("...", 16 + mainBtnW + actionBtnW * 2, y, actionBtnW, FormInputSize.SIZE_24, ButtonColor.BASE)
                );
                renameBtn.onClicked(e -> {
                    this.renamingIndex = index;
                    this.updateWaystones();
                });
            }
            y += 30;
        }
        this.waystonesBox.setContentBox(new Rectangle(0, 0, boxInnerW, Math.max(y + 6, 150)));
    }

    public void updateOtherHomestones() {
        this.homestonesBox.clearComponents();
        int boxInnerW = this.homestonesBox.getWidth() - this.homestonesBox.getScrollBarWidth() - 10;

        int count = this.container.otherHomestones != null ? this.container.otherHomestones.size() : 0;
        if (count == 0) {
            this.homestonesBox.addComponent(new FormLabel(
                    Localization.translate("ui", "nootherhomestones"),
                    new FontOptions(14),
                    FormLabel.ALIGN_MID,
                    boxInnerW / 2,
                    78,
                    boxInnerW - 16
            ));
            this.homestonesBox.setContentBox(new Rectangle(0, 0, boxInnerW, 170));
            return;
        }

        int y = 6;
        for (WaystoneNetworkWorldData.HomestoneDestination dest : this.container.otherHomestones) {
            final int targetID = dest.settlementUniqueID;
            String displayName = WaystoneMenuContainerForm.truncate(dest.settlementName, 34);
            FormTextButton btn = this.homestonesBox.addComponent(
                    new FormTextButton(displayName, 4, y, boxInnerW - 8, FormInputSize.SIZE_32, ButtonColor.BASE)
            );
            if (!displayName.equals(dest.settlementName)) {
                btn.setTooltip(dest.settlementName);
            }
            btn.onClicked(e -> this.container.teleportToHomestone.runAndSend(targetID));
            y += 38;
        }
        this.homestonesBox.setContentBox(new Rectangle(0, 0, boxInnerW, Math.max(y + 6, 170)));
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
