package dev.multicaret;

import java.util.ArrayList;
import java.util.List;

/**
 * The set of selections of one editor, as {offset, length} pairs in the order they were added
 * (the last one is the "primary" selection, like VSCode and DataGrip). Immutable: every
 * operation returns a new set. No SWT types.
 */
public final class CaretSet {
    private final List<int[]> sel;

    private CaretSet(List<int[]> sel) {
        this.sel = sel;
    }

    public static CaretSet of(int offset, int length) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[] {offset, length});
        return new CaretSet(l);
    }

    /** From editor selection ranges {offset, length}; the last one is the primary selection. */
    public static CaretSet fromRanges(int[][] ranges) {
        List<int[]> l = new ArrayList<>();
        for (int[] r : ranges) {
            l.add(new int[] {r[0], r[1]});
        }
        return new CaretSet(l);
    }

    public int size() {
        return sel.size();
    }

    public int[] last() {
        return sel.get(sel.size() - 1);
    }

    /**
     * Selections sorted by offset, for applying edits. A selection that starts inside an earlier one (a caret in a word
     * that was just selected) and a second caret at the same offset are dropped: edits must not overlap.
     */
    public int[][] sorted() {
        int[][] a = sel.toArray(new int[0][]);
        java.util.Arrays.sort(a, (x, y) -> x[0] != y[0] ? Integer.compare(x[0], y[0]) : Integer.compare(y[1], x[1]));
        List<int[]> out = new ArrayList<>(a.length);
        int[] prev = null;
        for (int[] x : a) {
            boolean inside = prev != null && x[0] < prev[0] + prev[1];
            boolean twin = prev != null && x[1] == 0 && prev[1] == 0 && x[0] == prev[0];
            if (!inside && !twin) {
                out.add(x);
                prev = x;
            }
        }
        return out.toArray(new int[0][]);
    }

    private CaretSet plus(int offset, int length) {
        List<int[]> l = new ArrayList<>(sel);
        l.add(new int[] {offset, length});
        return new CaretSet(l);
    }

    /** Alt+click: adds a caret, or removes the caret at that offset. The last remaining one is kept. */
    public CaretSet toggleCaret(int offset) {
        for (int i = 0; i < sel.size(); i++) {
            int[] s = sel.get(i);
            if (s[1] == 0 && s[0] == offset) {
                if (sel.size() == 1) {
                    return this;
                }
                List<int[]> l = new ArrayList<>(sel);
                l.remove(i);
                return new CaretSet(l);
            }
        }
        return plus(offset, 0);
    }

    /** Esc: keep only the most recently added selection. */
    public CaretSet keepLast() {
        return of(last()[0], last()[1]);
    }

    /** Remove the most recently added selection (the last one cannot be removed). */
    public CaretSet removeLast() {
        if (sel.size() == 1) {
            return this;
        }
        return new CaretSet(new ArrayList<>(sel.subList(0, sel.size() - 1)));
    }

    /**
     * Ctrl+D / Alt+J. If the primary selection is empty, selects the word under it.
     * Otherwise adds the next occurrence of the selected text after the primary one (wraps around,
     * skips places already selected). Returns this when there is nothing new.
     */
    public CaretSet addNext(String text, boolean caseSensitive) {
        int[] p = last();
        if (p[1] == 0) {
            int[] w = wordAt(text, p[0]);
            return w == null ? this : withLast(w[0], w[1]);
        }
        int[] next = findNext(text, p, caseSensitive);
        return next == null ? this : plus(next[0], next[1]);
    }

    /** F3 in DataGrip: do not take the next occurrence, move the primary selection to it instead. */
    public CaretSet skipNext(String text, boolean caseSensitive) {
        int[] p = last();
        if (p[1] == 0) {
            return this;
        }
        int[] next = findNext(text, p, caseSensitive);
        return next == null ? this : withLast(next[0], next[1]);
    }

    /** Ctrl+Shift+L: select every occurrence of the primary selection (or its word). */
    public CaretSet addAll(String text, boolean caseSensitive) {
        int[] p = last();
        if (p[1] == 0) {
            int[] w = wordAt(text, p[0]);
            if (w == null) {
                return this;
            }
            p = w;
        }
        String needle = text.substring(p[0], p[0] + p[1]);
        List<int[]> l = new ArrayList<>();
        int from = 0;
        while (true) {
            int i = indexOf(text, needle, from, caseSensitive);
            if (i < 0) {
                break;
            }
            l.add(new int[] {i, needle.length()});
            from = i + needle.length();
        }
        return new CaretSet(l);
    }

    /** Alt+Shift+Down style: one caret per line between the primary selection's line and targetLine, same column. */
    public CaretSet addCaretBelow(String text) {
        return addVertical(text, 1);
    }

    public CaretSet addCaretAbove(String text) {
        return addVertical(text, -1);
    }

    private CaretSet addVertical(String text, int dir) {
        int off = last()[0] + (dir > 0 ? last()[1] : 0);
        int lineStart = text.lastIndexOf('\n', off - 1) + 1;
        int col = off - lineStart;
        int target;
        if (dir > 0) {
            int nl = text.indexOf('\n', off);
            if (nl < 0) {
                return this;
            }
            int ns = nl + 1;
            int ne = text.indexOf('\n', ns);
            target = ns + Math.min(col, contentEnd(text, ne < 0 ? text.length() : ne) - ns);
        } else {
            if (lineStart == 0) {
                return this;
            }
            int ps = text.lastIndexOf('\n', lineStart - 2) + 1;
            target = ps + Math.min(col, contentEnd(text, lineStart - 1) - ps);
        }
        return plus(target, 0);
    }

    /** End of a line's text: a \r before the line break is not text, the caret must not stand between \r and \n. */
    private static int contentEnd(String text, int breakAt) {
        return breakAt > 0 && breakAt <= text.length() && text.charAt(breakAt - 1) == '\r' ? breakAt - 1 : breakAt;
    }

    private CaretSet withLast(int offset, int length) {
        List<int[]> l = new ArrayList<>(sel);
        l.set(l.size() - 1, new int[] {offset, length});
        return new CaretSet(l);
    }

    private int[] findNext(String text, int[] p, boolean cs) {
        String needle = text.substring(p[0], p[0] + p[1]);
        int start = p[0] + p[1];
        for (int pass = 0; pass < 2; pass++) {
            int from = pass == 0 ? start : 0;
            int i = indexOf(text, needle, from, cs);
            while (i >= 0) {
                if (!taken(i, needle.length())) {
                    return new int[] {i, needle.length()};
                }
                i = indexOf(text, needle, i + 1, cs);
            }
        }
        return null;
    }

    private boolean taken(int off, int len) {
        for (int[] s : sel) {
            if (off < s[0] + s[1] && s[0] < off + len || (s[1] == 0 && s[0] == off)) {
                return true;
            }
        }
        return false;
    }

    private static int indexOf(String text, String needle, int from, boolean cs) {
        if (cs) {
            return text.indexOf(needle, from);
        }
        int n = needle.length();
        for (int i = from; i + n <= text.length(); i++) {
            if (text.regionMatches(true, i, needle, 0, n)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean word(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    static int[] wordAt(String text, int off) {
        int a = off;
        int b = off;
        while (a > 0 && word(text.charAt(a - 1))) {
            a--;
        }
        while (b < text.length() && word(text.charAt(b))) {
            b++;
        }
        return a == b ? null : new int[] {a, b - a};
    }

    /** Paste with several carets: if the clipboard has exactly n lines, one line per caret; else all text at each. */
    public static String[] distribute(String clipboard, int n) {
        String[] lines = clipboard.split("\\R", -1);
        if (lines.length > 1 && lines.length == n + (clipboard.endsWith("\n") ? 1 : 0) && n > 0) {
            String[] out = new String[n];
            System.arraycopy(lines, 0, out, 0, n);
            return out;
        }
        String[] out = new String[n];
        java.util.Arrays.fill(out, clipboard);
        return out;
    }
}
