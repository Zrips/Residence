package com.bekvon.bukkit.residence.compat;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CMIChatColor {

    public static final String colorCodePrefix = "{#";
    public static final String colorCodeSuffix = "}";

    public static final CMIChatColor BLACK = new CMIChatColor('0', "BLACK");
    public static final CMIChatColor DARK_BLUE = new CMIChatColor('1', "DARK_BLUE");
    public static final CMIChatColor DARK_GREEN = new CMIChatColor('2', "DARK_GREEN");
    public static final CMIChatColor DARK_AQUA = new CMIChatColor('3', "DARK_AQUA");
    public static final CMIChatColor DARK_RED = new CMIChatColor('4', "DARK_RED");
    public static final CMIChatColor DARK_PURPLE = new CMIChatColor('5', "DARK_PURPLE");
    public static final CMIChatColor GOLD = new CMIChatColor('6', "GOLD");
    public static final CMIChatColor GRAY = new CMIChatColor('7', "GRAY");
    public static final CMIChatColor DARK_GRAY = new CMIChatColor('8', "DARK_GRAY");
    public static final CMIChatColor BLUE = new CMIChatColor('9', "BLUE");
    public static final CMIChatColor GREEN = new CMIChatColor('a', "GREEN");
    public static final CMIChatColor AQUA = new CMIChatColor('b', "AQUA");
    public static final CMIChatColor RED = new CMIChatColor('c', "RED");
    public static final CMIChatColor LIGHT_PURPLE = new CMIChatColor('d', "LIGHT_PURPLE");
    public static final CMIChatColor YELLOW = new CMIChatColor('e', "YELLOW");
    public static final CMIChatColor WHITE = new CMIChatColor('f', "WHITE");
    public static final CMIChatColor MAGIC = new CMIChatColor('k', "MAGIC");
    public static final CMIChatColor BOLD = new CMIChatColor('l', "BOLD");
    public static final CMIChatColor STRIKETHROUGH = new CMIChatColor('m', "STRIKETHROUGH");
    public static final CMIChatColor UNDERLINE = new CMIChatColor('n', "UNDERLINE");
    public static final CMIChatColor ITALIC = new CMIChatColor('o', "ITALIC");
    public static final CMIChatColor RESET = new CMIChatColor('r', "RESET");

    private static final Map<Character, CMIChatColor> BY_CHAR = new HashMap<>();
    private static final Map<String, CMIChatColor> BY_NAME = new HashMap<>();
    private static final Pattern HEX_BRACKET_PATTERN = Pattern.compile("\\{#([0-9a-fA-F]{6})\\}");
    private static final Pattern HEX_AMP_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern SECTION_HEX_PATTERN = Pattern.compile("§x((?:§[0-9a-fA-F]){6})");
    private static final Pattern STRIP_COLOR_PATTERN = Pattern.compile("(?i)§[0-9a-fk-orx]|\\{#([0-9a-fA-F]{6})\\}|&#([0-9a-fA-F]{6})");

    static {
        CMIChatColor[] all = {
                BLACK, DARK_BLUE, DARK_GREEN, DARK_AQUA, DARK_RED, DARK_PURPLE, GOLD, GRAY,
                DARK_GRAY, BLUE, GREEN, AQUA, RED, LIGHT_PURPLE, YELLOW, WHITE,
                MAGIC, BOLD, STRIKETHROUGH, UNDERLINE, ITALIC, RESET
        };
        for (CMIChatColor c : all) {
            BY_CHAR.put(Character.toLowerCase(c.code), c);
            BY_NAME.put(c.name.toLowerCase(), c);
        }
    }

    private static final Pattern HEX_VALUE_PATTERN = Pattern.compile("^[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$");

    private final char code;
    private final String name;
    private final String hex;
    private final int rgb;
    private final int alpha;

    private CMIChatColor(char code, String name) {
        this(code, name, defaultRgb(code));
    }

    private CMIChatColor(char code, String name, int rgb) {
        this.code = code;
        this.name = name;
        this.hex = null;
        this.rgb = rgb;
        this.alpha = 255;
    }

    private CMIChatColor(String hex) {
        this.code = 0;
        this.name = hex;
        this.hex = hex;
        this.rgb = Integer.parseInt(hex.substring(0, 6), 16);
        this.alpha = hex.length() == 8 ? Integer.parseInt(hex.substring(6, 8), 16) : 255;
    }

    private static int defaultRgb(char code) {
        switch (Character.toLowerCase(code)) {
        case '0': return 0x000000;
        case '1': return 0x0000AA;
        case '2': return 0x00AA00;
        case '3': return 0x00AAAA;
        case '4': return 0xAA0000;
        case '5': return 0xAA00AA;
        case '6': return 0xFFAA00;
        case '7': return 0xAAAAAA;
        case '8': return 0x555555;
        case '9': return 0x5555FF;
        case 'a': return 0x55FF55;
        case 'b': return 0x55FFFF;
        case 'c': return 0xFF5555;
        case 'd': return 0xFF55FF;
        case 'e': return 0xFFFF55;
        default: return 0xFFFFFF;
        }
    }

    public int getRed() {
        return (rgb >> 16) & 0xFF;
    }

    public int getGreen() {
        return (rgb >> 8) & 0xFF;
    }

    public int getBlue() {
        return rgb & 0xFF;
    }

    public int getAlpha() {
        return alpha;
    }

    public int getARGB() {
        return ((alpha & 0xFF) << 24) | (rgb & 0xFFFFFF);
    }

    public char getChar() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getHex() {
        return hex;
    }

    @Override
    public String toString() {
        if (hex != null) {
            return toSectionHex(hex);
        }
        return "§" + code;
    }

    private static String toSectionHex(String hex) {
        StringBuilder sb = new StringBuilder(14);
        sb.append("§x");
        for (int i = 0; i < 6; i++) {
            sb.append('§').append(Character.toLowerCase(hex.charAt(i)));
        }
        return sb.toString();
    }

    public static String translate(String text) {
        if (text == null || text.isEmpty())
            return text;

        String result = replaceHexPattern(text, HEX_BRACKET_PATTERN);
        result = replaceHexPattern(result, HEX_AMP_PATTERN);

        char[] b = result.toCharArray();
        for (int i = 0; i < b.length - 1; i++) {
            if (b[i] == '&' && "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx".indexOf(b[i + 1]) > -1) {
                b[i] = '§';
                b[i + 1] = Character.toLowerCase(b[i + 1]);
            }
        }
        return new String(b);
    }

    private static String replaceHexPattern(String input, Pattern pattern) {
        Matcher m = pattern.matcher(input);
        if (!m.find())
            return input;
        StringBuffer sb = new StringBuffer(input.length());
        do {
            m.appendReplacement(sb, Matcher.quoteReplacement(toSectionHex(m.group(1))));
        } while (m.find());
        m.appendTail(sb);
        return sb.toString();
    }

    public static String deColorize(String text) {
        if (text == null || text.isEmpty())
            return text;
        Matcher m = SECTION_HEX_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer(text.length());
        while (m.find()) {
            String raw = m.group(1).replace("§", "");
            m.appendReplacement(sb, Matcher.quoteReplacement(colorCodePrefix + raw + colorCodeSuffix));
        }
        m.appendTail(sb);
        return sb.toString().replace('§', '&');
    }

    public static String stripColor(String text) {
        if (text == null || text.isEmpty())
            return text;
        String translated = translate(text);
        translated = SECTION_HEX_PATTERN.matcher(translated).replaceAll("");
        return STRIP_COLOR_PATTERN.matcher(translated).replaceAll("");
    }

    public static CMIChatColor getColor(String text) {
        if (text == null || text.isEmpty())
            return null;
        String clean = text.trim();
        if (clean.startsWith("{#") && clean.endsWith("}") && (clean.length() == 9 || clean.length() == 11)) {
            String candidate = clean.substring(2, clean.length() - 1);
            if (HEX_VALUE_PATTERN.matcher(candidate).matches()) {
                return new CMIChatColor(candidate);
            }
            return WHITE;
        }
        if (clean.startsWith("#") && (clean.length() == 7 || clean.length() == 9)) {
            String candidate = clean.substring(1);
            if (HEX_VALUE_PATTERN.matcher(candidate).matches()) {
                return new CMIChatColor(candidate);
            }
            return WHITE;
        }
        if (HEX_VALUE_PATTERN.matcher(clean).matches()) {
            return new CMIChatColor(clean);
        }
        if (clean.length() == 2 && (clean.charAt(0) == '&' || clean.charAt(0) == '§')) {
            CMIChatColor c = BY_CHAR.get(Character.toLowerCase(clean.charAt(1)));
            return c != null ? c : WHITE;
        }
        CMIChatColor byName = BY_NAME.get(clean.toLowerCase());
        if (byName != null)
            return byName;
        return WHITE;
    }

    public static String getLastColors(String text) {
        if (text == null || text.isEmpty())
            return "";
        return org.bukkit.ChatColor.getLastColors(translate(text));
    }
}
