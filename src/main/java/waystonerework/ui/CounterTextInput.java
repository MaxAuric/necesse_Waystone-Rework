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
 * FormTextInput with a strict character limit (blocks typing/pasting past maxChars),
 * optional alphanumeric-only filter ([a-zA-Z0-9]), and a live "X/maxChars" counter
 * rendered inside the right edge of the black input box with zero text overlap.
 */
public class CounterTextInput extends FormTextInput {

    private static final int COUNTER_RESERVE_PX = 46;
    private final int maxChars;

    public CounterTextInput(int x, int y, FormInputSize size, int width, int maxChars) {
        this(x, y, size, width, maxChars, false);
    }

    public CounterTextInput(int x, int y, FormInputSize size, int width, int maxChars, boolean alphanumericOnly) {
        super(x, y, size, width, Math.max(40, width - COUNTER_RESERVE_PX), maxChars);
        this.maxChars = maxChars;
        this.setMaxLength(maxChars);
        if (alphanumericOnly) {
            this.setRegexMatchFull("[a-zA-Z0-9]*");
        }
    }

    @Override
    protected Rectangle getTextBoundingBox() {
        Rectangle box = super.getTextBoundingBox();
        return new Rectangle(box.x, box.y, Math.max(24, box.width - COUNTER_RESERVE_PX), box.height);
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        super.draw(tickManager, perspective, renderBox);
        drawCounter(this, this.maxChars);
    }

    public static void drawCounter(FormTextInput input, int maxChars) {
        int len = input.getTextLength();
        String counter = len + "/" + maxChars;
        Color col = (len >= maxChars) ? new Color(255, 118, 96) : new Color(175, 175, 175);
        FontOptions opts = new FontOptions(12).color(col);
        int textW = FontManager.bit.getWidthCeil(counter, opts);
        int drawX = input.getX() + input.width - textW - 6;
        int drawY = input.getY() + (input.size.height - 12) / 2;
        FontManager.bit.drawString(drawX, drawY, counter, opts);
    }
}
