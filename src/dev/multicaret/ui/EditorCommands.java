package dev.multicaret.ui;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

import dev.multicaret.CaretSet;
import dev.multicaret.TextEdits;

/** One handler for all Multi-Caret commands; the command id selects the action. Works on the focused StyledText. */
public final class EditorCommands extends AbstractHandler {
    private static final String P = "dev.multicaret.";

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        if (!org.eclipse.core.runtime.preferences.InstanceScope.INSTANCE.getNode("dev.multicaret.dbeaver").getBoolean("enabled", true)) {
            return null; // switched off in Preferences > Platypus
        }
        Control focus = Display.getCurrent().getFocusControl();
        if (!(focus instanceof StyledText)) {
            return null;
        }
        StyledText t = (StyledText) focus;
        if (!t.getEditable() && !event.getCommand().getId().startsWith(P + "select")) {
            return null;
        }
        run(event.getCommand().getId().substring(P.length()), t);
        return null;
    }

    /** Public for the integration test. */
    public static void run(String action, StyledText t) {
        String text = t.getText();
        int[][] sel = ranges(t);
        switch (action) {
            case "selectNext":
                select(t, CaretSet.fromRanges(sel).addNext(text, true), sel.length);
                break;
            case "selectSkip":
                select(t, CaretSet.fromRanges(sel).skipNext(text, true), sel.length);
                break;
            case "selectAll":
                select(t, CaretSet.fromRanges(sel).addAll(text, true), sel.length);
                break;
            case "caretAbove":
                select(t, CaretSet.fromRanges(topFirst(sel)).addCaretAbove(text), -1);
                break;
            case "caretBelow":
                select(t, CaretSet.fromRanges(sel).addCaretBelow(text), -1);
                break;
            case "selectionOnly":
                select(t, CaretSet.fromRanges(sel).keepLast(), -1);
                break;
            case "caretsAtLineEnds": {
                int[] f = {sel[0][0], sel[sel.length - 1][0] + sel[sel.length - 1][1]};
                int[][] c = TextEdits.caretsAtLineEnds(text, f[0], f[1]);
                if (c.length > 0) {
                    t.setSelectionRanges(flat(c));
                    status(c.length + (c.length == 1 ? " caret" : " carets"));
                }
                break;
            }
            case "wrapParens": apply(t, wrap(text, sorted(sel), "(", ")")); break;
            case "wrapBrackets": apply(t, wrap(text, sorted(sel), "[", "]")); break;
            case "wrapSingleQuotes": apply(t, wrap(text, sorted(sel), "'", "'")); break;
            case "wrapDoubleQuotes": apply(t, wrap(text, sorted(sel), "\"", "\"")); break;
            case "linesToInList": {
                int a = sel[0][0], b = sel[sel.length - 1][0] + sel[sel.length - 1][1];
                if (b > a) {
                    String r = TextEdits.linesToList(text.substring(a, b), true, true);
                    t.replaceTextRange(a, b - a, r);
                    t.setSelectionRange(a, r.length());
                }
                break;
            }
            case "wordNext": moveWords(t, true, false); break;
            case "wordPrev": moveWords(t, false, false); break;
            case "selectWordNext": moveWords(t, true, true); break;
            case "selectWordPrev": moveWords(t, false, true); break;
            case "numberSelections": apply(t, TextEdits.number(text, sorted(sel), 1, 1)); break;
            default:
                throw new IllegalArgumentException(action);
        }
    }

    /** One multi-line selection: wrap every non-blank line and add commas (a, b, c -> 'a', 'b', 'c'); otherwise wrap each selection. */
    private static TextEdits.Result wrap(String text, int[][] sel, String open, String close) {
        if (sel.length == 1 && sel[0][1] > 0 && text.substring(sel[0][0], sel[0][0] + sel[0][1]).indexOf('\n') >= 0) {
            return TextEdits.wrapLines(text, sel[0][0], sel[0][0] + sel[0][1], open, close);
        }
        return TextEdits.wrapEach(text, sel, open, close);
    }

    /** Word move on every caret; StyledText's own word move collapses several carets to one. */
    private static void moveWords(StyledText t, boolean right, boolean extend) {
        String text = t.getText();
        int[][] sel = ranges(t);
        int[] out = new int[sel.length * 2];
        for (int i = 0; i < sel.length; i++) {
            int a = sel[i][0];
            int b = a + sel[i][1];
            if (right) {
                b = TextEdits.nextWord(text, b);
                a = extend ? a : b;
            } else {
                a = TextEdits.prevWord(text, a);
                b = extend ? b : a;
            }
            out[2 * i] = a;
            out[2 * i + 1] = b - a;
        }
        t.setSelectionRanges(out);
    }

    /** The editor lists selections by position; going up must start from the topmost one, so make it the "last" (primary). */
    private static int[][] topFirst(int[][] sel) {
        int[][] r = new int[sel.length][];
        for (int i = 0; i < sel.length; i++) {
            r[i] = sel[sel.length - 1 - i];
        }
        return r;
    }

    static int[][] ranges(StyledText t) {
        int[] r = t.getSelectionRanges();
        int[][] out = new int[r.length / 2][];
        for (int i = 0; i < out.length; i++) {
            out[i] = new int[] {r[2 * i], r[2 * i + 1]};
        }
        return out;
    }

    static int[][] sorted(int[][] s) {
        int[][] c = s.clone();
        java.util.Arrays.sort(c, (x, y) -> Integer.compare(x[0], y[0]));
        return c;
    }

    static int[] flat(int[][] s) {
        int[] f = new int[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            f[2 * i] = s[i][0];
            f[2 * i + 1] = s[i][1];
        }
        return f;
    }

    /** before: caret count before the command (-1: do not report "no more"). Shows the caret count in the status line. */
    private static void select(StyledText t, CaretSet set, int before) {
        int[][] now = set.sorted();
        t.setSelectionRanges(flat(now));
        status(before >= 0 && now.length == before ? "No more occurrences" : now.length + (now.length == 1 ? " caret" : " carets"));
    }

    /** Message in the status line of the active editor; silent where there is none (tests, other parts). */
    private static void status(String message) {
        try {
            org.eclipse.ui.IEditorPart ed = org.eclipse.ui.PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().getActiveEditor();
            org.eclipse.ui.texteditor.IEditorStatusLine line = ed == null ? null : ed.getAdapter(org.eclipse.ui.texteditor.IEditorStatusLine.class);
            if (line != null) {
                line.setMessage(false, "Multi-Caret: " + message, null);
            }
        } catch (RuntimeException e) {
            // no workbench: nothing to show
        }
    }

    /** Replaces only the changed middle of the text: one edit, so one undo step. */
    static void apply(StyledText t, TextEdits.Result r) {
        String old = t.getText();
        String now = r.text;
        int p = 0;
        int max = Math.min(old.length(), now.length());
        while (p < max && old.charAt(p) == now.charAt(p)) {
            p++;
        }
        int s = 0;
        while (s < max - p && old.charAt(old.length() - 1 - s) == now.charAt(now.length() - 1 - s)) {
            s++;
        }
        // With several selections active, StyledText.replaceTextRange applies the edit at each of them; collapse first.
        t.setSelection(p);
        t.replaceTextRange(p, old.length() - p - s, now.substring(p, now.length() - s));
        t.setSelectionRanges(flat(r.selections));
    }
}
