package dev.multicaret;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure text operations over several selections. No SWT or Eclipse types, so they are
 * unit-testable without a display. A selection is {offset, length}; selections must not overlap.
 * Every operation returns the new text and the new selections, so the editor adapter can
 * apply it as one undoable edit.
 */
public final class TextEdits {
    private TextEdits() {
    }

    public static final class Result {
        public final String text;
        public final int[][] selections;

        Result(String text, int[][] selections) {
            this.text = text;
            this.selections = selections;
        }
    }

    /** Replaces each selection with f(selected text); new selections cover the replacements. */
    public static Result mapSelections(String text, int[][] sel, java.util.function.UnaryOperator<String> f) {
        StringBuilder out = new StringBuilder();
        int[][] next = new int[sel.length][];
        int pos = 0;
        for (int i = 0; i < sel.length; i++) {
            if (sel[i][0] < pos) {
                throw new IllegalArgumentException("selections overlap or are unsorted");
            }
            out.append(text, pos, sel[i][0]);
            String repl = f.apply(text.substring(sel[i][0], sel[i][0] + sel[i][1]));
            next[i] = new int[] {out.length(), repl.length()};
            out.append(repl);
            pos = sel[i][0] + sel[i][1];
        }
        out.append(text.substring(pos));
        return new Result(out.toString(), next);
    }

    /** Wraps every selection: "(", ")" or "'" "'" etc. Empty selections are wrapped too, caret goes inside. */
    public static Result wrapEach(String text, int[][] sel, String open, String close) {
        Result r = mapSelections(text, sel, s -> open + s + close);
        int[][] inner = new int[sel.length][];
        for (int i = 0; i < sel.length; i++) {
            inner[i] = new int[] {r.selections[i][0] + open.length(), r.selections[i][1] - open.length() - close.length()};
        }
        return new Result(r.text, inner);
    }

    /**
     * Wraps each non-blank line touched by the selection and separates them with commas:
     * a, b, c -> 'a', 'b', 'c'. A comma already at the end of a line is kept, not doubled; the last line gets none.
     */
    public static Result wrapLines(String text, int from, int to, String open, String close) {
        int[][] lines = lineRanges(text, from, to).toArray(new int[0][]);
        int[] n = {0};
        int[] extra = new int[lines.length];
        Result r = mapSelections(text, lines, s -> {
            boolean last = ++n[0] == lines.length;
            boolean comma = s.endsWith(",");
            String core = comma ? s.substring(0, s.length() - 1).stripTrailing() : s;
            boolean add = comma || !last;
            extra[n[0] - 1] = add ? 1 : 0;
            return open + core + close + (add ? "," : "");
        });
        int[][] inner = new int[lines.length][];
        for (int i = 0; i < lines.length; i++) {
            inner[i] = new int[] {r.selections[i][0] + open.length(), r.selections[i][1] - open.length() - close.length() - extra[i]};
        }
        return new Result(r.text, inner);
    }

    /** Non-blank lines in [from,to], each without the leading indent and trailing spaces. */
    public static List<int[]> lineRanges(String text, int from, int to) {
        List<int[]> out = new ArrayList<>();
        int start = text.lastIndexOf('\n', Math.max(from - 1, 0));
        start = (from == 0) ? 0 : start + 1;
        int p = start;
        while (p <= text.length()) {
            int nl = text.indexOf('\n', p);
            int end = nl < 0 ? text.length() : nl;
            int a = p;
            int b = end;
            while (a < b && Character.isWhitespace(text.charAt(a))) {
                a++;
            }
            while (b > a && Character.isWhitespace(text.charAt(b - 1))) {
                b--;
            }
            if (b > a) {
                out.add(new int[] {a, b - a});
            }
            if (nl < 0 || nl + 1 >= to) { // a selection that ends at a line start does not touch that line
                break;
            }
            p = nl + 1;
        }
        return out;
    }

    /** One caret at the end of each line in [from,to] (like Alt+Shift+I). */
    public static int[][] caretsAtLineEnds(String text, int from, int to) {
        List<int[]> out = new ArrayList<>();
        int p = (from == 0) ? 0 : text.lastIndexOf('\n', from - 1) + 1;
        while (p <= text.length()) {
            int nl = text.indexOf('\n', p);
            int end = nl < 0 ? text.length() : nl;
            if (end > 0 && text.charAt(end - 1) == '\r') {
                end--;
            }
            out.add(new int[] {end, 0});
            if (nl < 0 || nl + 1 >= to) { // a selection that ends at a line start does not touch that line
                break;
            }
            p = nl + 1;
        }
        return out.toArray(new int[0][]);
    }

    /** Turns the selected lines into one list: 'a', 'b', 'c' (quote ' escaped). Blank lines and duplicates dropped. */
    public static String linesToList(String selected, boolean quote, boolean inClause) {
        java.util.Set<String> seen = new java.util.LinkedHashSet<>(); // a list.contains() here is quadratic: 100k ids froze the editor
        for (String raw : selected.split("\\R")) {
            String v = raw.trim();
            if (!v.isEmpty()) {
                seen.add(v);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String v : seen) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(quote ? "'" + v.replace("'", "''") + "'" : v);
        }
        return inClause ? "IN (" + sb + ")" : sb.toString();
    }

    /** Replaces each selection with start, start+step, ... */
    public static Result number(String text, int[][] sel, int start, int step) {
        int[] n = {start};
        return mapSelections(text, sel, s -> {
            String v = Integer.toString(n[0]);
            n[0] += step;
            return v;
        });
    }

    /** Case conversion for names: upper, lower, snake, camel. */
    public static String convertCase(String s, String mode) {
        switch (mode) {
            case "upper":
                return s.toUpperCase(Locale.ROOT);
            case "lower":
                return s.toLowerCase(Locale.ROOT);
            case "snake":
                return s.replaceAll("([a-z0-9])([A-Z])", "$1_$2").replaceAll("[\\s-]+", "_").toLowerCase(Locale.ROOT);
            case "camel": {
                String[] parts = s.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT).split("[_\\s-]+");
                StringBuilder sb = new StringBuilder(parts[0]);
                for (int i = 1; i < parts.length; i++) {
                    if (!parts[i].isEmpty()) {
                        sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
                    }
                }
                return sb.toString();
            }
            default:
                throw new IllegalArgumentException(mode);
        }
    }

    private static boolean wordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /** End of the next word after pos (skips spaces, then one run of word or of other characters), like Ctrl+Right. */
    public static int nextWord(String text, int pos) {
        int n = text.length();
        int p = pos;
        while (p < n && Character.isWhitespace(text.charAt(p))) {
            p++;
        }
        if (p < n) {
            boolean w = wordChar(text.charAt(p));
            while (p < n && !Character.isWhitespace(text.charAt(p)) && wordChar(text.charAt(p)) == w) {
                p++;
            }
        }
        return p;
    }

    /** Start of the previous word before pos, like Ctrl+Left. */
    public static int prevWord(String text, int pos) {
        int p = pos;
        while (p > 0 && Character.isWhitespace(text.charAt(p - 1))) {
            p--;
        }
        if (p > 0) {
            boolean w = wordChar(text.charAt(p - 1));
            while (p > 0 && !Character.isWhitespace(text.charAt(p - 1)) && wordChar(text.charAt(p - 1)) == w) {
                p--;
            }
        }
        return p;
    }
}
