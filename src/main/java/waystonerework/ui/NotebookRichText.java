package waystonerework.ui;

import necesse.gfx.Renderer;
import necesse.gfx.fairType.FairCharacterGlyph;
import necesse.gfx.fairType.FairGlyph;
import necesse.gfx.fairType.TypeParsers;
import necesse.gfx.fairType.parsers.TypeParser;
import necesse.gfx.gameFont.FontOptions;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Live rich-text parsers for the Notebook FormTextBox:
 * - Open/close color tags: <color=red>text</color> (case-insensitive, flexible whitespace around '=',
 *   10 high-contrast ink colors on parchment).
 * - Inline style & size tags: <b>...</b>, <i>...</i>, <u>...</u>, <s>...</s>,
 *   <h1>...</h1>, <h2>...</h2>, <big>...</big>, <small>...</small>.
 */
public class NotebookRichText {

    public static final Color DEFAULT_INK = new Color(28, 22, 18);

    private static final Map<String, Color> COLOR_MAP = new HashMap<>();

    static {
        COLOR_MAP.put("red", new Color(178, 24, 32));
        COLOR_MAP.put("blue", new Color(24, 72, 196));
        COLOR_MAP.put("green", new Color(20, 122, 54));
        COLOR_MAP.put("yellow", new Color(168, 108, 0));
        COLOR_MAP.put("gold", new Color(168, 108, 0));
        COLOR_MAP.put("orange", new Color(198, 72, 16));
        COLOR_MAP.put("purple", new Color(116, 36, 178));
        COLOR_MAP.put("pink", new Color(186, 28, 108));
        COLOR_MAP.put("cyan", new Color(12, 118, 128));
        COLOR_MAP.put("teal", new Color(12, 118, 128));
        COLOR_MAP.put("gray", new Color(92, 88, 84));
        COLOR_MAP.put("grey", new Color(92, 88, 84));
        COLOR_MAP.put("white", new Color(252, 250, 245));
    }

    private static final Pattern COLOR_SPAN_PATTERN = Pattern.compile(
            "<\\s*color\\s*=\\s*([a-zA-Z]+)\\s*>([^<]+)</\\s*color\\s*>",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern H1_PATTERN = Pattern.compile("<h1>([^<]+)</h1>", Pattern.CASE_INSENSITIVE);
    private static final Pattern H2_PATTERN = Pattern.compile("<h2>([^<]+)</h2>", Pattern.CASE_INSENSITIVE);
    private static final Pattern BIG_PATTERN = Pattern.compile("<big>([^<]+)</big>", Pattern.CASE_INSENSITIVE);
    private static final Pattern SMALL_PATTERN = Pattern.compile("<small>([^<]+)</small>", Pattern.CASE_INSENSITIVE);
    private static final Pattern BOLD_PATTERN = Pattern.compile("<b>([^<]+)</b>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ITALIC_PATTERN = Pattern.compile("<i>([^<]+)</i>", Pattern.CASE_INSENSITIVE);
    private static final Pattern UNDERLINE_PATTERN = Pattern.compile("<u>([^<]+)</u>", Pattern.CASE_INSENSITIVE);
    private static final Pattern STRIKE_PATTERN = Pattern.compile("<s>([^<]+)</s>", Pattern.CASE_INSENSITIVE);

    /**
     * Custom character glyph that preserves the original tag wrapper on the first/last character
     * so saving and reloading the book keeps all formatting tags intact.
     */
    public static class StyledBookGlyph extends FairCharacterGlyph {
        private final int fontSize;
        private final Color explicitColor;
        private final boolean bold;
        private final boolean italic;
        private final boolean underline;
        private final boolean strike;
        private final String customParseString;

        public StyledBookGlyph(
                FontOptions fontOptions,
                int fontSize,
                Color explicitColor,
                char character,
                boolean bold,
                boolean italic,
                boolean underline,
                boolean strike,
                String customParseString
        ) {
            super(fontOptions, character);
            this.fontSize = fontSize;
            this.explicitColor = explicitColor;
            this.bold = bold;
            this.italic = italic;
            this.underline = underline;
            this.strike = strike;
            this.customParseString = customParseString;
        }

        @Override
        public void draw(float x, float y, Color defaultColor) {
            Color activeColor = this.explicitColor != null
                    ? this.explicitColor
                    : (defaultColor != null ? defaultColor : DEFAULT_INK);

            if (italic) {
                super.draw(x + 1, y, activeColor);
            } else {
                super.draw(x, y, activeColor);
            }
            if (bold) {
                super.draw(x + 1, y, activeColor);
            }
            int w = Math.max(1, (int) Math.ceil(this.getDimensions().width));
            if (underline) {
                // Snug right beneath the character baseline (avoids touching the next line)
                int underlineY = (int) y + Math.max(8, this.fontSize - 2);
                Renderer.initQuadDraw(w, 1).color(activeColor).draw((int) x, underlineY);
            }
            if (strike) {
                int strikeY = (int) y + (this.fontSize / 2);
                Renderer.initQuadDraw(w, 1).color(activeColor).draw((int) x, strikeY);
            }
        }

        @Override
        public String getParseString() {
            return customParseString != null ? customParseString : super.getParseString();
        }
    }

    private static FairGlyph[] buildStyledGlyphs(
            String openTag,
            String closeTag,
            String innerText,
            int fontSize,
            Color explicitColor,
            boolean outline,
            boolean bold,
            boolean italic,
            boolean underline,
            boolean strike
    ) {
        FontOptions opts = new FontOptions(fontSize);
        if (explicitColor != null) {
            opts = opts.color(explicitColor);
        }
        if (outline) {
            opts = opts.outline();
        }
        int len = innerText.length();
        FairGlyph[] glyphs = new FairGlyph[len];
        for (int i = 0; i < len; i++) {
            char c = innerText.charAt(i);
            String parseStr;
            if (len == 1) {
                parseStr = openTag + c + closeTag;
            } else if (i == 0) {
                parseStr = openTag + c;
            } else if (i == len - 1) {
                parseStr = c + closeTag;
            } else {
                parseStr = String.valueOf(c);
            }
            glyphs[i] = new StyledBookGlyph(opts, fontSize, explicitColor, c, bold, italic, underline, strike, parseStr);
        }
        return glyphs;
    }

    public static TypeParser<?>[] getParsers(int baseFontSize) {
        return new TypeParser<?>[] {
                // 1. Open/close <color=name>text</color> (case-insensitive, flexible whitespace around '=')
                TypeParsers.replaceParserRegex(COLOR_SPAN_PATTERN, result -> {
                    String colorName = result.matcher.group(1).toLowerCase();
                    Color col = COLOR_MAP.get(colorName);
                    if (col == null) {
                        return null;
                    }
                    String inner = result.matcher.group(2);
                    boolean needsOutline = "white".equals(colorName);
                    return buildStyledGlyphs(
                            "<color=" + colorName + ">",
                            "</color>",
                            inner,
                            baseFontSize,
                            col,
                            needsOutline,
                            false,
                            false,
                            false,
                            false
                    );
                }),
                // 2. Title <h1>...</h1>
                TypeParsers.replaceParserRegex(H1_PATTERN, r ->
                        buildStyledGlyphs("<h1>", "</h1>", r.matcher.group(1), 22, null, false, true, false, false, false)),
                // 3. Subtitle <h2>...</h2>
                TypeParsers.replaceParserRegex(H2_PATTERN, r ->
                        buildStyledGlyphs("<h2>", "</h2>", r.matcher.group(1), 18, null, false, true, false, false, false)),
                // 4. Bigger text <big>...</big>
                TypeParsers.replaceParserRegex(BIG_PATTERN, r ->
                        buildStyledGlyphs("<big>", "</big>", r.matcher.group(1), 19, null, false, false, false, false, false)),
                // 5. Smaller text <small>...</small>
                TypeParsers.replaceParserRegex(SMALL_PATTERN, r ->
                        buildStyledGlyphs("<small>", "</small>", r.matcher.group(1), 12, null, false, false, false, false, false)),
                // 6. Bold <b>...</b>
                TypeParsers.replaceParserRegex(BOLD_PATTERN, r ->
                        buildStyledGlyphs("<b>", "</b>", r.matcher.group(1), baseFontSize, null, false, true, false, false, false)),
                // 7. Italic <i>...</i>
                TypeParsers.replaceParserRegex(ITALIC_PATTERN, r ->
                        buildStyledGlyphs("<i>", "</i>", r.matcher.group(1), baseFontSize, null, false, false, true, false, false)),
                // 8. Underline <u>...</u>
                TypeParsers.replaceParserRegex(UNDERLINE_PATTERN, r ->
                        buildStyledGlyphs("<u>", "</u>", r.matcher.group(1), baseFontSize, null, false, false, false, true, false)),
                // 9. Strikethrough <s>...</s>
                TypeParsers.replaceParserRegex(STRIKE_PATTERN, r ->
                        buildStyledGlyphs("<s>", "</s>", r.matcher.group(1), baseFontSize, null, false, false, false, false, true))
        };
    }
}
