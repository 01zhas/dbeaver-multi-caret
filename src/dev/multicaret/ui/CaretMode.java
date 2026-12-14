package dev.multicaret.ui;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.contexts.IContextActivation;
import org.eclipse.ui.contexts.IContextService;

/**
 * Like IntelliJ/DataGrip: press Ctrl twice quickly to start multi-caret mode. In the mode Up/Down add a caret
 * above/below. Esc leaves the mode and, with several carets, keeps only the last one.
 */
final class CaretMode {
    private static final int DOUBLE_MS = 450;
    private static boolean on;
    private static boolean ctrlDown;
    private static boolean otherKey;
    private static long lastCtrlUp;
    private static StyledText target;

    private CaretMode() {
    }

    static void install(Display d) {
        d.addFilter(SWT.KeyDown, CaretMode::keyDown);
        d.addFilter(SWT.KeyUp, CaretMode::keyUp);
        d.addFilter(SWT.MouseUp, e -> syncContext(e.widget));
    }

    private static boolean enabled() {
        return org.eclipse.core.runtime.preferences.InstanceScope.INSTANCE.getNode("dev.multicaret.dbeaver").getBoolean("enabled", true);
    }

    private static void keyDown(Event e) {
        if (!(e.widget instanceof StyledText) || !enabled()) {
            return;
        }
        StyledText t = (StyledText) e.widget;
        if (e.keyCode == SWT.CTRL) {
            if (!ctrlDown) {
                ctrlDown = true;
                otherKey = false;
                long now = System.currentTimeMillis();
                if (lastCtrlUp != 0 && now - lastCtrlUp <= DOUBLE_MS && t.getEditable()) {
                    start(t);
                    lastCtrlUp = 0;
                }
            }
            return;
        }
        otherKey = true;
        if (e.keyCode == SWT.ESC) {
            boolean several = t.getSelectionRanges().length > 2;
            if (on || several) {
                stop();
                if (several) {
                    EditorCommands.run("selectionOnly", t);
                }
                e.doit = false;
            }
            return;
        }
        if (on && t == target && (e.keyCode == SWT.ARROW_UP || e.keyCode == SWT.ARROW_DOWN)
                && (e.stateMask & (SWT.SHIFT | SWT.ALT | SWT.COMMAND)) == 0) {
            EditorCommands.run(e.keyCode == SWT.ARROW_UP ? "caretAbove" : "caretBelow", t);
            e.doit = false;
        }
    }

    private static IContextActivation multiContext;

    /**
     * Keeps the context "dev.multicaret.multiCaret" active while the focused editor has several carets: its
     * word-move keys then win over the editor's own, which would collapse the carets to one.
     */
    private static void syncContext(Object w) {
        if (!(w instanceof StyledText)) {
            return;
        }
        boolean multi = enabled() && ((StyledText) w).getSelectionRanges().length > 2;
        IContextService cs = PlatformUI.getWorkbench().getService(IContextService.class);
        if (multi && multiContext == null) {
            multiContext = cs.activateContext("dev.multicaret.multiCaret");
        } else if (!multi && multiContext != null) {
            cs.deactivateContext(multiContext);
            multiContext = null;
        }
    }

    private static void keyUp(Event e) {
        syncContext(e.widget);
        if (e.keyCode == SWT.CTRL) {
            ctrlDown = false;
            lastCtrlUp = otherKey ? 0 : System.currentTimeMillis();
        }
    }

    private static void start(StyledText t) {
        on = true;
        target = t;
        status("Multi-caret: Up/Down add carets, Esc to finish");
        t.addDisposeListener(x -> stop());
        t.addListener(SWT.FocusOut, x -> stop());
    }

    private static void stop() {
        if (on) {
            on = false;
            target = null;
            status(null);
        }
    }

    private static void status(String msg) {
        try {
            IWorkbenchWindow w = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage p = w == null ? null : w.getActivePage();
            IEditorPart ed = p == null ? null : p.getActiveEditor();
            if (ed != null) {
                ed.getEditorSite().getActionBars().getStatusLineManager().setMessage(msg);
            }
        } catch (RuntimeException ex) {
            // no status line: the mode still works
        }
    }
}
