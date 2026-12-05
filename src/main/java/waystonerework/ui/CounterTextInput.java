package waystonerework.ui;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.gameFont.FontManager;
import necesse.gfx.gameFont.FontOptions;

import java.awt.Color;
import java.awt.Rectangle;

/**
 * FormTextInput with a strict character limit (blocks typing/pasting past maxLen)
 * and a live "X/maxLen" counter rendered inside the right edge of the black input box.
 */
public class CounterTextInput extends FormTextInput {

    private final int maxChars;

    public CounterTextInput(int x, int y, FormInputSize size, int width, int maxChars) {
        // Reserve ~38px on the right for the "20/20" counter inside the black box
        super(x, y, size, width, Math.max(40, width - 42), maxChars);
        this.maxChars = maxChars;
        this.setMaxLength(maxChars);
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        super.draw(tickManager, perspective, renderBox);
        int len = this.getTextLength();
        String counter = len + "/" + this.maxChars;
        Color col = (len >= this.maxChars) ? new Color(255, 118, 96) : new Color(175, 175, 175);
        FontOptions opts = new FontOptions(12).color(col);
        int textW = FontManager.bit.getWidthCeil(counter, opts);
        int drawX = this.getX() + this.width - textW - 6;
        int drawY = this.getY() + (this.size.height - 12) / 2;
        FontManager.bit.drawString(drawX, drawY, counter, opts);
    }
}
