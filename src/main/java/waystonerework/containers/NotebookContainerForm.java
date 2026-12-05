package waystonerework.containers;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.localization.Localization;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.GameBackground;
import necesse.gfx.fairType.FairType;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormFairTypeLabel;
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
 * - Live open/close tags: <color=name>...</color>, <b>, <i>, <u>, <s>, <h1>, <h2>, <big>, <small>
 * - Auto-focuses the page editor when switching pages so the player never loses typing focus
 * - Clickable '?' button opens a modal formatting tutorial (closed via ESC, clicking outside, or Close button)
 */
public class NotebookContainerForm extends ContainerForm<NotebookContainer> {

    private static final int FORM_WIDTH = 490;
    private static final int FORM_HEIGHT = 468;

    private static final int MODAL_W = 428;
    private static final int MODAL_H = 374;
    private static final int MODAL_X = (FORM_WIDTH - MODAL_W) / 2;
    private static final int MODAL_Y = (FORM_HEIGHT - MODAL_H) / 2;

    private final CounterTextInput titleInput;
    private final FormContentBox pageBox;
    private final FormTextBox pageTextBox;
    private final FormLabel pageLabel;
    private final FormLabel charCountLabel;
    private final FormTextButton prevBtn;
    private final FormTextButton nextBtn;

    private final Form helpModal;
    private boolean helpModalOpen = false;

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

        // Clickable '?' button opens the modal formatting mini-tutorial
        FormTextButton helpBtn = this.addComponent(new FormTextButton(
                "?",
                FORM_WIDTH - 40,
                8,
                24,
                FormInputSize.SIZE_20,
                ButtonColor.BASE
        ));
        helpBtn.onClicked(e -> openHelpModal());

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

        // Build modal mini-tutorial window (hidden by default, high zIndex so it always draws on top)
        this.helpModal = buildHelpModal();
        this.helpModal.setHidden(true);
        this.addComponent(this.helpModal, 100);

        updatePageControls();
        this.onWindowResized(WindowManager.getWindow());
    }

    private Form buildHelpModal() {
        Form modal = new Form("notebookHelpModal", MODAL_W, MODAL_H);
        modal.setPosition(MODAL_X, MODAL_Y);

        modal.addComponent(new FormLabel(
                Localization.translate("ui", "notebookhelptitle"),
                new FontOptions(17),
                FormLabel.ALIGN_MID,
                MODAL_W / 2,
                10,
                MODAL_W - 48
        ));

        FormTextButton closeX = modal.addComponent(new FormTextButton(
                "X",
                MODAL_W - 32,
                8,
                24,
                FormInputSize.SIZE_20,
                ButtonColor.RED
        ));
        closeX.onClicked(e -> closeHelpModal());

        FormContentBox content = modal.addComponent(new FormContentBox(12, 36, MODAL_W - 24, MODAL_H - 80, GameBackground.textBox));
        int innerW = content.getWidth() - content.getScrollBarWidth() - 14;
        int y = 8;

        // Live examples table: code on the left, live rendered preview on the right
        String[][] rows = new String[][] {
                { "<color=red>Hola</color>", "<color=red>Hola</color>" },
                { "<b>Negrita</b>", "<b>Negrita</b>" },
                { "<i>Cursiva</i>", "<i>Cursiva</i>" },
                { "<u>Subrayado</u>", "<u>Subrayado</u>" },
                { "<s>Tachado</s>", "<s>Tachado</s>" },
                { "<h1>Titulo</h1>", "<h1>Titulo</h1>" },
                { "<h2>Subtitulo</h2>", "<h2>Subtitulo</h2>" },
                { "<big>Grande</big>", "<big>Grande</big>" },
                { "<small>Pequeno</small>", "<small>Pequeno</small>" }
        };

        for (String[] row : rows) {
            content.addComponent(new FormLabel(
                    row[0],
                    new FontOptions(13).color(NotebookRichText.DEFAULT_INK),
                    FormLabel.ALIGN_LEFT,
                    8,
                    y + 2,
                    210
            ));

            FormFairTypeLabel preview = content.addComponent(new FormFairTypeLabel(
                    new StaticMessage(row[1]),
                    new FontOptions(14).color(NotebookRichText.DEFAULT_INK),
                    FairType.TextAlign.LEFT,
                    224,
                    y
            ));
            preview.setParsers(NotebookRichText.getParsers(14));
            preview.setText(new StaticMessage(row[1]));

            y += row[0].startsWith("<h1>") ? 28 : 22;
        }

        // All 10 colors rendered live in their own ink colors
        y += 4;
        content.addComponent(new FormLabel(
                Localization.translate("ui", "notebookhelpcolors"),
                new FontOptions(13).color(NotebookRichText.DEFAULT_INK),
                FormLabel.ALIGN_LEFT,
                8,
                y,
                innerW - 12
        ));
        y += 18;

        String colorsLine1 = "<color=red>red</color>  <color=blue>blue</color>  <color=green>green</color>  <color=yellow>yellow</color>  <color=orange>orange</color>";
        FormFairTypeLabel c1 = content.addComponent(new FormFairTypeLabel(
                new StaticMessage(colorsLine1),
                new FontOptions(14).color(NotebookRichText.DEFAULT_INK),
                FairType.TextAlign.LEFT,
                8,
                y
        ));
        c1.setParsers(NotebookRichText.getParsers(14));
        c1.setText(new StaticMessage(colorsLine1));
        y += 20;

        String colorsLine2 = "<color=purple>purple</color>  <color=pink>pink</color>  <color=cyan>cyan</color>  <color=gray>gray</color>  <color=white>white</color>";
        FormFairTypeLabel c2 = content.addComponent(new FormFairTypeLabel(
                new StaticMessage(colorsLine2),
                new FontOptions(14).color(NotebookRichText.DEFAULT_INK),
                FairType.TextAlign.LEFT,
                8,
                y
        ));
        c2.setParsers(NotebookRichText.getParsers(14));
        c2.setText(new StaticMessage(colorsLine2));
        y += 24;

        content.setContentBox(new Rectangle(0, 0, innerW, y + 6));

        FormTextButton okBtn = modal.addComponent(new FormTextButton(
                Localization.translate("waystonerework", "close"),
                (MODAL_W - 120) / 2,
                MODAL_H - 36,
                120,
                FormInputSize.SIZE_24,
                ButtonColor.BASE
        ));
        okBtn.onClicked(e -> closeHelpModal());

        return modal;
    }

    private void openHelpModal() {
        this.helpModalOpen = true;
        this.helpModal.setHidden(false);
        this.pageTextBox.setTyping(false);
        this.titleInput.setTyping(false);
    }

    private void closeHelpModal() {
        this.helpModalOpen = false;
        this.helpModal.setHidden(true);
        // Restore typing focus straight back into the notebook page
        this.pageTextBox.setTyping(true);
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) {
        if (this.helpModalOpen) {
            // ESC closes only the modal (not the whole notebook)
            if (event.state && event.getID() == 256) {
                closeHelpModal();
                event.use();
                return;
            }
            // Clicking outside the modal closes it and returns focus to the book
            if (event.state && event.isMouseClickEvent()) {
                int relX = event.pos.hudX - this.getX();
                int relY = event.pos.hudY - this.getY();
                boolean insideModal = relX >= MODAL_X && relX <= MODAL_X + MODAL_W
                        && relY >= MODAL_Y && relY <= MODAL_Y + MODAL_H;
                if (!insideModal) {
                    closeHelpModal();
                    event.use();
                    return;
                }
            }
        }
        super.handleInputEvent(event, tickManager, perspective);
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
        // Automatically keep typing focus inside the book so the player never loses focus on page change
        this.pageTextBox.setTyping(true);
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
