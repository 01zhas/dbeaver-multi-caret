package dev.multicaret.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Category;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.bindings.Binding;
import org.eclipse.jface.bindings.TriggerSequence;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.keys.IBindingService;

/** Shortcut cheat sheet: every command of the installed 01zhas DBeaver plug-ins with its current key. */
public final class CheatSheet extends AbstractHandler {
    /** Command categories of the plug-in suite; only the installed ones show up. */
    private static final Set<String> CATEGORIES = Set.of("Multi-Caret", "JSON Tools", "SQL Ghost Text", "Workspace Tabs", "Data Profiler");

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        new Sheet(HandlerUtil.getActiveShell(event)).open();
        return null;
    }

    /**
     * The key of a command in any context: the dialog is opened from the Help menu, where the editor's key context is not
     * active, so getBestActiveBindingFor finds nothing and every row would read "not assigned".
     */
    static TriggerSequence keyFor(IBindingService bs, String commandId) {
        TriggerSequence active = bs.getBestActiveBindingFor(commandId);
        if (active != null) {
            return active;
        }
        for (Binding b : bs.getBindings()) {
            if (b.getParameterizedCommand() != null && commandId.equals(b.getParameterizedCommand().getId())) {
                return b.getTriggerSequence();
            }
        }
        return null;
    }

    private static final class Sheet extends Dialog {
        Sheet(Shell parent) {
            super(parent);
            setShellStyle(getShellStyle() | SWT.RESIZE);
        }

        @Override
        protected void configureShell(Shell s) {
            super.configureShell(s);
            s.setText("Plug-in Shortcuts");
        }

        @Override
        protected Control createDialogArea(Composite parent) {
            Composite c = (Composite) super.createDialogArea(parent);
            Table t = new Table(c, SWT.BORDER | SWT.FULL_SELECTION | SWT.V_SCROLL);
            t.setHeaderVisible(true);
            t.setLinesVisible(true);
            GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true);
            gd.widthHint = 560;
            gd.heightHint = 420;
            t.setLayoutData(gd);
            for (String h : new String[] {"Plug-in", "Command", "Shortcut"}) {
                new TableColumn(t, SWT.NONE).setText(h);
            }
            ICommandService cs = PlatformUI.getWorkbench().getService(ICommandService.class);
            IBindingService bs = PlatformUI.getWorkbench().getService(IBindingService.class);
            List<String[]> rows = new ArrayList<>();
            for (Command cmd : cs.getDefinedCommands()) {
                try {
                    Category cat = cmd.getCategory();
                    if (cat == null || !cat.isDefined() || !CATEGORIES.contains(cat.getName())
                            || cmd.getId().endsWith(".cheatsheet") || cmd.getId().endsWith(".menu")
                            || cmd.getId().startsWith("dev.multicaret.") && !MenuHandler.ORDER.contains(cmd.getId())) {
                        continue;
                    }
                    TriggerSequence k = keyFor(bs, cmd.getId());
                    rows.add(new String[] {cat.getName(), cmd.getName(), k == null ? "not assigned (Preferences > Keys)" : k.format().replace("\u2191", "Up").replace("\u2193", "Down"), String.valueOf(MenuHandler.ORDER.indexOf(cmd.getId()))});
                } catch (Exception e) {
                    // undefined command: skip
                }
            }
            rows.sort((a, b) -> a[0].equals(b[0]) ? (a[3].equals(b[3]) ? a[1].compareTo(b[1]) : Integer.compare(Integer.parseInt(a[3]), Integer.parseInt(b[3]))) : a[0].compareTo(b[0]));
            for (String[] r : rows) {
                new TableItem(t, SWT.NONE).setText(new String[] {r[0], r[1], r[2]});
            }
            for (TableColumn col : t.getColumns()) {
                col.pack();
            }
            return c;
        }

        @Override
        protected void createButtonsForButtonBar(Composite parent) {
            createButton(parent, IDialogConstants.OK_ID, IDialogConstants.CLOSE_LABEL, true);
        }
    }
}
