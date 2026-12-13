package dev.multicaret.ui;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Category;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.bindings.TriggerSequence;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.keys.IBindingService;

/**
 * Toolbar button: drops down every Multi-Caret command with its shortcut, so nothing has to be memorised.
 * Commands run on the text editor that had focus when the button was pressed.
 */
public final class MenuHandler extends AbstractHandler {
    private static final String CATEGORY = "dev.multicaret.category";

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        Display d = Display.getCurrent();
        Control f = d.getFocusControl();
        final StyledText target = f instanceof StyledText ? (StyledText) f : null;
        ICommandService cs = PlatformUI.getWorkbench().getService(ICommandService.class);
        IBindingService bs = PlatformUI.getWorkbench().getService(IBindingService.class);
        IHandlerService hs = PlatformUI.getWorkbench().getService(IHandlerService.class);
        Menu m = new Menu(d.getActiveShell(), SWT.POP_UP);
        for (Command c : commands(cs)) {
            if (c.getId().equals("dev.multicaret.caretAbove") || c.getId().equals("dev.multicaret.wrapParens")) {
                new MenuItem(m, SWT.SEPARATOR);
            }
            MenuItem mi = new MenuItem(m, SWT.PUSH);
            TriggerSequence k = bs.getBestActiveBindingFor(c.getId());
            try {
                mi.setText(c.getName() + (k == null ? "" : "\t" + k.format().replace("\u2191", "Up").replace("\u2193", "Down")));
            } catch (Exception e) {
                mi.setText(c.getId());
            }
            final String id = c.getId();
            mi.addListener(SWT.Selection, e -> {
                if (target != null && !target.isDisposed()) {
                    target.setFocus();
                }
                try {
                    hs.executeCommand(id, null);
                } catch (Exception ex) {
                    // not applicable here (no text editor focused)
                }
            });
        }
        new MenuItem(m, SWT.SEPARATOR);
        MenuItem sheet = new MenuItem(m, SWT.PUSH);
        sheet.setText("Plug-in Shortcuts...");
        sheet.addListener(SWT.Selection, e -> {
            try {
                hs.executeCommand("dev.multicaret.cheatsheet", null);
            } catch (Exception ex) {
                // no window
            }
        });
        m.setLocation(d.getCursorLocation());
        m.setVisible(true);
        return null;
    }

    static List<Command> commands(ICommandService cs) {
        List<Command> out = new ArrayList<>();
        Category cat = cs.getCategory(CATEGORY);
        for (Command c : cs.getDefinedCommands()) {
            try {
                if (c.getCategory() == cat && ORDER.contains(c.getId())) { // ORDER also drops stale commands DBeaver keeps in workbench.xmi
                    out.add(c);
                }
            } catch (Exception e) {
                // undefined command: skip
            }
        }
        out.sort((a, b) -> Integer.compare(ORDER.indexOf(a.getId()), ORDER.indexOf(b.getId())));
        return out;
    }

    /** Same order as in plugin.xml and the editor context menu. */
    static final List<String> ORDER = List.of("dev.multicaret.selectNext", "dev.multicaret.selectSkip", "dev.multicaret.selectAll", "dev.multicaret.caretAbove", "dev.multicaret.caretBelow", "dev.multicaret.caretsAtLineEnds", "dev.multicaret.selectionOnly", "dev.multicaret.wrapParens", "dev.multicaret.wrapBrackets", "dev.multicaret.wrapSingleQuotes", "dev.multicaret.wrapDoubleQuotes", "dev.multicaret.linesToInList", "dev.multicaret.numberSelections");
}
