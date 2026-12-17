package dev.multicaret.ui;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.ui.IStartup;

import dev.multicaret.TextEdits;

/**
 * Typing ( [ { ' " ` over one or several selections wraps each of them, like VS Code.
 * DBeaver's own bracket inserter knows only one selection and garbles the text, so this runs first
 * (a display filter sees the key before the editor's listeners).
 */
public final class TypeWrap implements IStartup {
    @Override
    public void earlyStartup() {
        Display d = Display.getDefault();
        d.asyncExec(() -> {
            d.addFilter(SWT.KeyDown, TypeWrap::onKey);
            CaretMode.install(d);
        });
    }

    private static void onKey(Event e) {
        if (!(e.widget instanceof StyledText) || e.character == 0) {
            return;
        }
        String close = closing(e.character);
        StyledText t = (StyledText) e.widget;
        if (close == null || !t.getEditable() || t.getSelectionRanges().length < 2) {
            return;
        }
        if (!org.eclipse.core.runtime.preferences.InstanceScope.INSTANCE.getNode("dev.multicaret.dbeaver").getBoolean("enabled", true)) {
            return; // Multi-Caret switched off in Preferences
        }
        int[][] sel = EditorCommands.ranges(t);
        boolean any = false;
        for (int[] s : sel) {
            any |= s[1] > 0;
        }
        if (!any) {
            return; // only carets: plain typing inserts the character at each, keep that
        }
        e.doit = false;
        EditorCommands.apply(t, TextEdits.wrapEach(t.getText(), EditorCommands.sorted(sel), String.valueOf(e.character), close));
    }

    static String closing(char c) {
        switch (c) {
            case '(': return ")";
            case '[': return "]";
            case '{': return "}";
            case '\'': return "'";
            case '"': return "\"";
            case '`': return "`";
            default: return null;
        }
    }
}
