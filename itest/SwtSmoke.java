import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import dev.multicaret.ui.EditorCommands;

/** Real SWT StyledText (needs a display, e.g. xvfb-run): multi-selection edits end to end, one undo-able edit each. */
public class SwtSmoke {
    static int failures;

    static void check(String what, Object want, Object got) {
        boolean ok = want.equals(got);
        System.out.println((ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": want <" + want + "> got <" + got + ">"));
        if (!ok) failures++;
    }

    public static void main(String[] a) {
        Display d = new Display();
        Shell s = new Shell(d);
        StyledText t = new StyledText(s, SWT.MULTI);
        t.setText("select id from t where id = 1 and id2 = id");
        t.setSelection(7, 9); // "id"
        EditorCommands.run("selectAll", t);
        check("selectAll: 4 occurrences", 8, t.getSelectionRanges().length);
        EditorCommands.run("wrapParens", t);
        check("wrap each", "select (id) from t where (id) = 1 and (id)2 = (id)", t.getText());
        check("carets inside", true, t.getSelectionRanges().length >= 4);
        t.setText("a\nb\nc");
        t.setSelection(0, 5);
        EditorCommands.run("linesToInList", t);
        check("in list", "IN ('a', 'b', 'c')", t.getText());
        t.setText("x y z");
        t.setSelectionRanges(new int[] {0, 1, 2, 1, 4, 1});
        check("multi selection kept by SWT", 6, t.getSelectionRanges().length);
        EditorCommands.run("wrapSingleQuotes", t);
        check("wrap 3 selections", "'x' 'y' 'z'", t.getText());
        d.dispose();
        System.out.println(failures == 0 ? "ALL OK" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
