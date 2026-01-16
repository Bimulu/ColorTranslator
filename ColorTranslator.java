package dk.bimulu.babylon.utils;

import net.md_5.bungee.api.ChatColor;

import java.awt.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ColorTranslator håndterer oversættelse af farve- og formatteringstags
 * til Minecraft ChatColor-formatering.
 *
 * <p>Klassen understøtter:</p>
 * <ul>
 *     <li>Hex-farver (&#RRGGBB og #RRGGBB)</li>
 *     <li>Legacy hex-format (&x&R&R&G&G&B&B)</li>
 *     <li>Gradient-tags (&lt;gradient:start:end&gt;text&lt;/gradient&gt;)</li>
 *     <li>Rainbow-tags (&lt;rainbow&gt;text&lt;/rainbow&gt;)</li>
 *     <li>Valgfri fed tekst via :bold i tags</li>
 *     <li>Standard Minecraft farvekoder (&amp;a, &amp;l osv.)</li>
 * </ul>
 *
 * <p>Eksempler:</p>
 * <pre>
 * &lt;gradient:ff0000:00ff00&gt;Hej&lt;/gradient&gt;
 * &lt;rainbow:bold&gt;Farver&lt;/rainbow&gt;
 * &#ff00ff
 * </pre>
 */
public class ColorTranslator {

    /**
     * Matcher hex-farver i formatet &#RRGGBB
     */
    private static final Pattern HEX_PATTERN =
            Pattern.compile("&#([A-Fa-f0-9]{6})");

    /**
     * Matcher hex-farver i formatet #RRGGBB
     */
    private static final Pattern HEX_PATTERN_ALT =
            Pattern.compile("#([A-Fa-f0-9]{6})");

    /**
     * Matcher gradient-tags:
     * &lt;gradient[:bold]:startHex:endHex&gt;tekst&lt;/gradient&gt;
     */
    private static final Pattern GRADIENT_PATTERN =
            Pattern.compile("<gradient(?::(bold))?:([A-Fa-f0-9]{6}):([A-Fa-f0-9]{6})>([^<]+)</gradient>");

    /**
     * Matcher rainbow-tags:
     * &lt;rainbow[:bold]&gt;tekst&lt;/rainbow&gt;
     */
    private static final Pattern RAINBOW_PATTERN =
            Pattern.compile("<rainbow(?::(bold))?>([^<]+)</rainbow>");

    /**
     * Oversætter al farve- og formatteringssyntaks i en tekststreng
     * til Minecraft ChatColor-format.
     *
     * @param text Teksten der skal oversættes
     * @return Oversat tekst med ChatColor-koder
     */
    public static String translate(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        text = translateRainbow(text);
        text = translateGradients(text);
        text = translateHexFormat1(text);
        text = translateHexFormat2(text);
        text = translateLegacyHex(text);
        text = ChatColor.translateAlternateColorCodes('&', text);

        return text;
    }

    /**
     * Oversætter alle rainbow-tags i teksten.
     *
     * @param text Inputtekst
     * @return Tekst hvor rainbow-tags er erstattet
     */
    private static String translateRainbow(String text) {
        Matcher matcher = RAINBOW_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            boolean isBold = matcher.group(1) != null;
            String content = matcher.group(2);
            matcher.appendReplacement(
                    sb,
                    Matcher.quoteReplacement(createRainbow(content, isBold))
            );
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Opretter en rainbow-effekt hvor hver karakter får en ny farve
     * baseret på HSB-farverummet.
     *
     * @param text Tekst der skal farves
     * @param bold Om teksten skal være fed
     * @return Rainbow-farvet tekst
     */
    public static String createRainbow(String text, boolean bold) {
        if (text == null || text.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        int length = text.length();

        for (int i = 0; i < length; i++) {
            float hue = (float) i / length;
            Color color = Color.getHSBColor(hue, 0.8f, 1.0f);

            sb.append(ChatColor.of(color));
            if (bold) sb.append(ChatColor.BOLD);
            sb.append(text.charAt(i));
        }

        return sb.toString();
    }

    /**
     * Oversætter alle gradient-tags i teksten.
     *
     * @param text Inputtekst
     * @return Tekst hvor gradient-tags er erstattet
     */
    private static String translateGradients(String text) {
        Matcher matcher = GRADIENT_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            boolean isBold = matcher.group(1) != null;
            String startHex = matcher.group(2);
            String endHex = matcher.group(3);
            String content = matcher.group(4);

            String gradient = createGradient(content, startHex, endHex, isBold);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(gradient));
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Opretter en farvegradient fra startHex til endHex hen over teksten.
     *
     * @param text Tekst der skal farves
     * @param startHex Startfarve (RRGGBB)
     * @param endHex Slutfarve (RRGGBB)
     * @param bold Om teksten skal være fed
     * @return Gradient-farvet tekst
     */
    public static String createGradient(String text, String startHex, String endHex, boolean bold) {
        if (text.isEmpty()) return "";

        int[] start = hexToRgb(startHex);
        int[] end = hexToRgb(endHex);

        StringBuilder result = new StringBuilder();
        int length = text.length();

        for (int i = 0; i < length; i++) {
            double ratio = length == 1 ? 0 : (double) i / (length - 1);

            int r = (int) (start[0] + ratio * (end[0] - start[0]));
            int g = (int) (start[1] + ratio * (end[1] - start[1]));
            int b = (int) (start[2] + ratio * (end[2] - start[2]));

            String hex = String.format("%02x%02x%02x", r, g, b);
            result.append(ChatColor.of("#" + hex));
            if (bold) result.append(ChatColor.BOLD);
            result.append(text.charAt(i));
        }

        return result.toString();
    }

    /**
     * Oversætter hex-farver i formatet &#RRGGBB
     */
    private static String translateHexFormat1(String text) {
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            matcher.appendReplacement(
                    sb,
                    ChatColor.of("#" + matcher.group(1)).toString()
            );
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Oversætter hex-farver i formatet #RRGGBB
     */
    private static String translateHexFormat2(String text) {
        Matcher matcher = HEX_PATTERN_ALT.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            matcher.appendReplacement(
                    sb,
                    ChatColor.of("#" + matcher.group(1)).toString()
            );
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Oversætter legacy hex-format (&x&R&R&G&G&B&B)
     */
    private static String translateLegacyHex(String text) {
        Pattern pattern = Pattern.compile("&x(&[A-Fa-f0-9]){6}");
        Matcher matcher = pattern.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String matched = matcher.group();
            String hex = matched.replace("&", "").substring(1);
            matcher.appendReplacement(
                    sb,
                    ChatColor.of("#" + hex).toString()
            );
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Opretter en simpel gradient uden fed tekst.
     */
    public static String createGradient(String text, String startHex, String endHex) {
        return createGradient(text, startHex, endHex, false);
    }

    /**
     * Konverterer en hex-farve (RRGGBB) til RGB-array.
     *
     * @param hex Hex-farve uden #
     * @return int[3] med r, g og b
     */
    private static int[] hexToRgb(String hex) {
        return new int[]{
                Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16),
                Integer.parseInt(hex.substring(4, 6), 16)
        };
    }

    /**
     * Fjerner alle farver og formattering fra teksten.
     *
     * @param text Inputtekst
     * @return Ren tekst uden farver
     */
    public static String stripColor(String text) {
        if (text == null) return null;
        return ChatColor.stripColor(translate(text));
    }
}