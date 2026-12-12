package dev.multicaret.ui;

import dev.multicaret.CaretSet;
import dev.multicaret.TextEdits;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExecutableExtension;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRewriteTarget;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.handlers.HandlerUtil;

/**
 * One handler class for every Multi-Caret command; plugin.xml passes the action name as
 * {@code class="dev.multicaret.ui.CaretHandler:addNext"}. All logic lives in {@link CaretSet} and
 * {@link TextEdits}; this class only moves selections between the viewer and those classes.
 */
public final class CaretHandler extends AbstractHandler implements IExecutableExtension {
	private String action = "";

	@Override
	public void setInitializationData(IConfigurationElement config, String propertyName, Object data) throws CoreException {
		action = data == null ? "" : data.toString();
	}

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IEditorPart editor = HandlerUtil.getActiveEditor(event);
		ITextViewer viewer = editor == null ? null : editor.getAdapter(ITextViewer.class);
		if (viewer == null || !(viewer.getTextWidget() instanceof StyledText)) {
			return null;
		}
		StyledText st = viewer.getTextWidget();
		IDocument doc = viewer.getDocument();
		if (doc == null || !st.getEditable() && !isNavigation()) {
			return null;
		}
		try {
			run(viewer, st, doc);
		} catch (BadLocationException e) {
			throw new ExecutionException("Multi-Caret: " + e.getMessage(), e);
		}
		return null;
	}

	private boolean isNavigation() {
		switch (action) {
			case "addNext": case "skipNext": case "addAll": case "removeLast": case "keepLast":
			case "caretAbove": case "caretBelow": case "caretsAtLineEnds":
				return true;
			default:
				return false;
		}
	}

	private void run(ITextViewer viewer, StyledText st, IDocument doc) throws BadLocationException {
		String text = doc.get();
		CaretSet carets = read(viewer, st);
		switch (action) {
			case "addNext":
				select(viewer, st, carets.addNext(text, true));
				return;
			case "skipNext":
				select(viewer, st, carets.skipNext(text, true));
				return;
			case "addAll":
				select(viewer, st, carets.addAll(text, true));
				return;
			case "removeLast":
				select(viewer, st, carets.removeLast());
				return;
			case "keepLast":
				select(viewer, st, carets.keepLast());
				return;
			case "caretAbove":
				select(viewer, st, carets.addCaretAbove(text));
				return;
			case "caretBelow":
				select(viewer, st, carets.addCaretBelow(text));
				return;
			case "caretsAtLineEnds": {
				int[] last = carets.last();
				int[][] c = TextEdits.caretsAtLineEnds(text, last[0], last[0] + last[1]);
				CaretSet next = CaretSet.of(c[0][0], 0);
				for (int i = 1; i < c.length; i++) {
					next = next.toggleCaret(c[i][0]);
				}
				select(viewer, st, next);
				return;
			}
			default:
				edit(viewer, st, doc, text, carets);
		}
	}

	private void edit(ITextViewer viewer, StyledText st, IDocument doc, String text, CaretSet carets) throws BadLocationException {
		int[][] sel = carets.sorted();
		TextEdits.Result r;
		switch (action) {
			case "wrapParens":
				r = TextEdits.wrapEach(text, sel, "(", ")");
				break;
			case "wrapQuotes":
				r = TextEdits.wrapEach(text, sel, "'", "'");
				break;
			case "wrapDoubleQuotes":
				r = TextEdits.wrapEach(text, sel, "\"", "\"");
				break;
			case "wrapBrackets":
				r = TextEdits.wrapEach(text, sel, "[", "]");
				break;
			case "wrapLinesParens":
				r = TextEdits.wrapLines(text, sel[0][0], sel[sel.length - 1][0] + sel[sel.length - 1][1], "(", ")");
				break;
			case "linesToIn":
				r = TextEdits.mapSelections(text, sel, s -> TextEdits.linesToList(s, true, true));
				break;
			case "linesToList":
				r = TextEdits.mapSelections(text, sel, s -> TextEdits.linesToList(s, true, false));
				break;
			case "number":
				r = TextEdits.number(text, sel, 1, 1);
				break;
			case "upper": case "lower": case "snake": case "camel":
				r = TextEdits.mapSelections(text, sel, s -> TextEdits.convertCase(s, action));
				break;
			default:
				return;
		}
		apply(viewer, st, doc, text, r);
	}

	/** One compound change = one undo step. Only the changed span is replaced, so folding and markers survive. */
	private void apply(ITextViewer viewer, StyledText st, IDocument doc, String before, TextEdits.Result r) throws BadLocationException {
		String after = r.text;
		int a = 0;
		int max = Math.min(before.length(), after.length());
		while (a < max && before.charAt(a) == after.charAt(a)) {
			a++;
		}
		int b = 0;
		while (b < max - a && before.charAt(before.length() - 1 - b) == after.charAt(after.length() - 1 - b)) {
			b++;
		}
		IRewriteTarget target = viewer instanceof ITextViewerExtension ? ((ITextViewerExtension) viewer).getRewriteTarget() : null;
		if (target != null) {
			target.beginCompoundChange();
		}
		try {
			doc.replace(a, before.length() - a - b, after.substring(a, after.length() - b));
		} finally {
			if (target != null) {
				target.endCompoundChange();
			}
		}
		CaretSet set = null;
		for (int[] s : r.selections) {
			set = set == null ? CaretSet.of(s[0], s[1]) : set.plusRange(s[0], s[1]);
		}
		select(viewer, st, set);
	}

	private static CaretSet read(ITextViewer viewer, StyledText st) {
		int[] r = st.getSelectionRanges();
		CaretSet set = null;
		for (int i = 0; i + 1 < r.length; i += 2) {
			int off = model(viewer, r[i]);
			set = set == null ? CaretSet.of(off, r[i + 1]) : set.plusRange(off, r[i + 1]);
		}
		return set == null ? CaretSet.of(model(viewer, st.getCaretOffset()), 0) : set;
	}

	private static void select(ITextViewer viewer, StyledText st, CaretSet set) {
		int[][] a = set.sorted();
		int[] flat = new int[a.length * 2];
		for (int i = 0; i < a.length; i++) {
			flat[2 * i] = widget(viewer, a[i][0]);
			flat[2 * i + 1] = a[i][1];
		}
		st.setSelectionRanges(flat);
	}

	private static int model(ITextViewer v, int widgetOffset) {
		if (v instanceof ITextViewerExtension5) {
			int m = ((ITextViewerExtension5) v).widgetOffset2ModelOffset(widgetOffset);
			return m < 0 ? widgetOffset : m;
		}
		return widgetOffset;
	}

	private static int widget(ITextViewer v, int modelOffset) {
		if (v instanceof ITextViewerExtension5) {
			int w = ((ITextViewerExtension5) v).modelOffset2WidgetOffset(modelOffset);
			return w < 0 ? modelOffset : w;
		}
		return modelOffset;
	}
}
