package waystonerework.containers;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.Localization;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.GameBackground;
import necesse.gfx.fairType.FairType;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextBox;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;
import waystonerework.items.NotebookItem;
import waystonerework.ui.CounterTextInput;
import waystonerework.ui.NotebookRichText;

import java.awt.Color;
import java.awt.Rectangle;

/**
 * Editable Minecraft-style multipage Notebook UI:
 * - Editable title (max 20 chars, live X/20 counter)
 * - 10 editable pages (~600 chars/page, UTF-8) with high-contrast dark ink on parchment
 * - Live Valheim-style <color=...> + inline formatting tags (<b>, <i>, <u>, <s>, <h1>, <h2>, <big>, <small>)
 * - Help tooltip button (?) showing all available formatting codes
 */
public class NotebookContainerForm extends ContainerForm<NotebookContainer> {

    private static final int FORM_WIDTH = 490;
    private static final int FORM_HEIGHT = 468;

    private final CounterTextInput titleInput;
    private final FormContentBox pageBox;
    private final FormTextBox pageTextBox;
    private final FormLabel pageLabel;
    private final FormLabel charCountLabel;
    private final FormTextButton prevBtn;
    private final FormTextButton nextBtn;

    private final String[] draftPages = new String[NotebookItem.MAX_PAGES];
    private int currentPage = 0;

    public NotebookContainerForm(Client client, NotebookContainer container) {
        super(client, FORM_WIDTH, FORM_HEIGHT, container);

        for (int i = 0; i < NotebookItem.MAX_PAGES; i++) {
            this.draftPages[i] = container.pages[i] != null ? container.pages[i] : "";
        }

        // Header
        this.addComponent(new FormLabel(
                Localization.translate("item", NotebookItem.ITEM_ID),
                new FontOptions(18),
                FormLabel.ALIGN_MID,
                FORM_WIDTH / 2,
                10,
                FORM_WIDTH - 64
        ));

        // Help (?) button showing formatting tags cheat-sheet on hover
        FormTextButton helpBtn = this.addComponent(new FormTextButton(
                "?",
                FORM_WIDTH - 40,
                8,
                24,
                FormInputSize.SIZE_20,
                ButtonColor.BASE
        ));
        helpBtn.setTooltip(Localization.translate("ui", "notebookformathelp"));

        // Title input (max 20 chars with live X/20 counter)
        this.titleInput = this.addComponent(new CounterTextInput(
                16,
                38,
                FormInputSize.SIZE_20,
                FORM_WIDTH - 32,
                NotebookItem.MAX_TITLE_LENGTH
        ));
        this.titleInput.placeHolder = new LocalMessage("waystonerework", "titleplaceholder");
        this.titleInput.setText(container.title != null ? container.title : "");

        // Multiline page editor inside parchment box with high-contrast dark ink & live rich-text parsers
        this.pageBox = this.addComponent(new FormContentBox(16, 68, FORM_WIDTH - 32, 318, GameBackground.textBox));
        int editorW = this.pageBox.getWidth() - this.pageBox.getScrollBarWidth() - 16;
        this.pageTextBox = this.pageBox.addComponent(new FormTextBox(
                new FontOptions(15).color(NotebookRichText.DEFAULT_INK),
                FairType.TextAlign.LEFT,
                NotebookRichText.DEFAULT_INK,
                6,
                6,
                editorW,
                22,
                NotebookItem.MAX_PAGE_CHARS
        ));
        this.pageTextBox.setParsers(NotebookRichText.getParsers(15));
        this.pageTextBox.allowTyping = true;
        this.pageTextBox.setEmptyTextSpace(new Rectangle(0, 0, editorW, 294));
        this.pageTextBox.setText(this.draftPages[0]);
        this.pageTextBox.setTyping(true);
        this.pageBox.setContentBox(new Rectangle(0, 0, editorW + 8, 304));

        // High-contrast page char counter (bottom-right just below editor)
        this.charCountLabel = this.addComponent(new FormLabel(
                "0/" + NotebookItem.MAX_PAGE_CHARS,
                new FontOptions(14).color(new Color(38, 28, 20)),
                FormLabel.ALIGN_RIGHT,
                FORM_WIDTH - 18,
                394,
                120
        ));

        // Page navigation controls (bottom-left)
        this.prevBtn = this.addComponent(new FormTextButton("<", 16, 392, 34, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.prevBtn.onClicked(e -> switchPage(this.currentPage - 1));

        this.pageLabel = this.addComponent(new FormLabel(
                "",
                new FontOptions(14).color(new Color(38, 28, 20)),
                FormLabel.ALIGN_MID,
                114,
                396,
                124
        ));

        this.nextBtn = this.addComponent(new FormTextButton(">", 178, 392, 34, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.nextBtn.onClicked(e -> switchPage(this.currentPage + 1));

        // Save & Close buttons (bottom row)
        int btnW = (FORM_WIDTH - 40) / 2;
        FormTextButton saveBtn = this.addComponent(new FormTextButton(
                Localization.translate("waystonerework", "save"),
                16,
                426,
                btnW,
                FormInputSize.SIZE_32,
                ButtonColor.GREEN
        ));
        saveBtn.onClicked(e -> {
            saveCurrentPageToDraft();
            container.saveBook.runAndSend(this.titleInput.getText(), this.draftPages);
        });

        FormTextButton closeBtn = this.addComponent(new FormTextButton(
                Localization.translate("waystonerework", "close"),
                24 + btnW,
                426,
                btnW,
                FormInputSize.SIZE_32,
                ButtonColor.BASE
        ));
        closeBtn.onClicked(e -> client.closeContainer(true));

        updatePageControls();
        this.onWindowResized(WindowManager.getWindow());
    }

    private void saveCurrentPageToDraft() {
        String text = this.pageTextBox.getText();
        this.draftPages[this.currentPage] = NotebookItem.clamp(text, NotebookItem.MAX_PAGE_CHARS);
    }

    private void switchPage(int newPage) {
        if (newPage < 0 || newPage >= NotebookItem.MAX_PAGES || newPage == this.currentPage) {
            return;
        }
        saveCurrentPageToDraft();
        this.currentPage = newPage;
        this.pageTextBox.setText(this.draftPages[this.currentPage]);
        this.pageBox.setScrollY(0);
        updatePageControls();
    }

    private void updatePageControls() {
        this.prevBtn.setActive(this.currentPage > 0);
        this.nextBtn.setActive(this.currentPage < NotebookItem.MAX_PAGES - 1);
        this.pageLabel.setText(Localization.translate(
                "waystonerework",
                "page",
                "current",
                (this.currentPage + 1),
                "total",
                NotebookItem.MAX_PAGES
        ));
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        int len = this.pageTextBox.getTextLength();
        this.charCountLabel.setText(len + "/" + NotebookItem.MAX_PAGE_CHARS);
        super.draw(tickManager, perspective, renderBox);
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
