package com.lemonhud.plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextFormatter {

    private static final Pattern GRADIENT_PATTERN =
            Pattern.compile("<gradient:(#[0-9a-fA-F]{6}):(#[0-9a-fA-F]{6})>(.*?)</gradient>", Pattern.DOTALL);
    private static final Pattern SMALL_CAPS_TAG_PATTERN =
            Pattern.compile("<sc>(.*?)</sc>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern AMP_HEX_PATTERN =
            Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern ANGLE_HEX_PATTERN =
            Pattern.compile("<#([0-9a-fA-F]{6})>");

    private TextFormatter() {
    }

    public static String toSmallCaps(String input) {
        if (input == null || input.isEmpty()) return input;
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            out.append(mapSmallCap(input.charAt(i)));
        }
        return out.toString();
    }

    private static char mapSmallCap(char c) {
        return switch (Character.toLowerCase(c)) {
            case 'a' -> 'ᴀ';
            case 'b' -> 'ʙ';
            case 'c' -> 'ᴄ';
            case 'd' -> 'ᴅ';
            case 'e' -> 'ᴇ';
            case 'f' -> 'ꜰ';
            case 'g' -> 'ɢ';
            case 'h' -> 'ʜ';
            case 'i' -> 'ɪ';
            case 'j' -> 'ᴊ';
            case 'k' -> 'ᴋ';
            case 'l' -> 'ʟ';
            case 'm' -> 'ᴍ';
            case 'n' -> 'ɴ';
            case 'o' -> 'ᴏ';
            case 'p' -> 'ᴘ';
            case 'q' -> 'ꞯ';
            case 'r' -> 'ʀ';
            case 's' -> 'ꜱ';
            case 't' -> 'ᴛ';
            case 'u' -> 'ᴜ';
            case 'v' -> 'ᴠ';
            case 'w' -> 'ᴡ';
            case 'x' -> 'x';
            case 'y' -> 'ʏ';
            case 'z' -> 'ᴢ';
            default -> c;
        };
    }

    public static String applySmallCaps(String text, boolean autoSmallCaps) {
        if (text == null) return "";
        Matcher scMatcher = SMALL_CAPS_TAG_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (scMatcher.find()) {
            scMatcher.appendReplacement(sb, Matcher.quoteReplacement(toSmallCaps(scMatcher.group(1))));
        }
        scMatcher.appendTail(sb);
        String res = sb.toString();

        if (autoSmallCaps) {
            StringBuilder out = new StringBuilder(res.length());
            boolean inTag = false;
            for (int i = 0; i < res.length(); i++) {
                char c = res.charAt(i);
                if (c == '<') { inTag = true; out.append(c); continue; }
                if (inTag) { out.append(c); if (c == '>') inTag = false; continue; }
                if (c == '&' && i + 7 < res.length() && res.charAt(i + 1) == '#') {
                    String hex = res.substring(i + 2, i + 8);
                    if (hex.matches("[0-9a-fA-F]{6}")) {
                        out.append(res, i, i + 8);
                        i += 7;
                        continue;
                    }
                }
                if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
                    out.append(mapSmallCap(c));
                } else {
                    out.append(c);
                }
            }
            res = out.toString();
        }
        return res;
    }

    public static String createRgbGradientLegacy(String startHex, String endHex, String text) {
        if (text == null || text.isEmpty()) return "";
        int s = Integer.parseInt(startHex.replace("#", ""), 16);
        int e = Integer.parseInt(endHex.replace("#", ""), 16);
        int r1 = (s >> 16) & 0xFF, g1 = (s >> 8) & 0xFF, b1 = s & 0xFF;
        int r2 = (e >> 16) & 0xFF, g2 = (e >> 8) & 0xFF, b2 = e & 0xFF;

        int len = text.length();
        StringBuilder sb = new StringBuilder(len * 15);
        for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) { sb.append(ch); continue; }
            double ratio = (len == 1) ? 0.0 : (double) i / (double) (len - 1);
            int r = (int) Math.round(r1 + (r2 - r1) * ratio);
            int g = (int) Math.round(g1 + (g2 - g1) * ratio);
            int b = (int) Math.round(b1 + (b2 - b1) * ratio);
            sb.append(toLegacyHex(r, g, b)).append(ch);
        }
        return sb.toString();
    }

    public static Component formatComponent(String raw, boolean autoSmallCaps) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        String s = applySmallCaps(raw, autoSmallCaps);

        Matcher gm = GRADIENT_PATTERN.matcher(s);
        StringBuffer gsb = new StringBuffer();
        while (gm.find()) {
            gm.appendReplacement(gsb, Matcher.quoteReplacement(
                    createRgbGradientLegacy(gm.group(1), gm.group(2), gm.group(3))
            ));
        }
        gm.appendTail(gsb);
        String out = gsb.toString();

        Matcher am = AMP_HEX_PATTERN.matcher(out);
        StringBuffer asb = new StringBuffer();
        while (am.find()) {
            int rgb = Integer.parseInt(am.group(1), 16);
            am.appendReplacement(asb, Matcher.quoteReplacement(
                    toLegacyHex((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF)
            ));
        }
        am.appendTail(asb);

        Matcher ang = ANGLE_HEX_PATTERN.matcher(asb.toString());
        StringBuffer nsb = new StringBuffer();
        while (ang.find()) {
            int rgb = Integer.parseInt(ang.group(1), 16);
            ang.appendReplacement(nsb, Matcher.quoteReplacement(
                    toLegacyHex((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF)
            ));
        }
        ang.appendTail(nsb);

        String legacy = nsb.toString().replace('&', '§');
        return LegacyComponentSerializer.legacySection().deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    private static String toLegacyHex(int r, int g, int b) {
        String hex = String.format("%06X", ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
        StringBuilder out = new StringBuilder(14).append("§x");
        for (int i = 0; i < hex.length(); i++) {
            out.append('§').append(hex.charAt(i));
        }
        return out.toString();
    }
}
