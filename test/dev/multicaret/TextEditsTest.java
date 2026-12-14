package dev.multicaret;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TextEditsTest {
    @Test
    public void selectionEndingAtLineStartDoesNotTouchNextLine() {
        assertEquals("(a)\nb\n", TextEdits.wrapLines("a\nb\n", 0, 2, "(", ")").text);
        assertEquals(1, TextEdits.caretsAtLineEnds("a\nb\n", 0, 2).length);
    }

    @Test
    public void wrapEachKeepsInnerSelection() {
        TextEdits.Result r = TextEdits.wrapEach("a b c", new int[][] {{0, 1}, {4, 1}}, "(", ")");
        assertEquals("(a) b (c)", r.text);
        assertArrayEquals(new int[] {1, 1}, r.selections[0]);
        assertArrayEquals(new int[] {7, 1}, r.selections[1]);
    }

    @Test
    public void wrapEmptySelectionPutsCaretInside() {
        TextEdits.Result r = TextEdits.wrapEach("x", new int[][] {{1, 0}}, "'", "'");
        assertEquals("x''", r.text);
        assertArrayEquals(new int[] {2, 0}, r.selections[0]);
    }

    @Test
    public void wrapLinesSkipsBlankAndIndent() {
        String t = "  a\n\n b ,\nc";
        TextEdits.Result r = TextEdits.wrapLines(t, 0, t.length(), "(", ")");
        assertEquals("  (a),\n\n (b),\n(c)", r.text);
    }

    @Test
    public void wrapLinesAddsCommasBetweenLinesOnly() {
        TextEdits.Result r = TextEdits.wrapLines("a\nb\nc", 0, 5, "'", "'");
        assertEquals("'a',\n'b',\n'c'", r.text);
        assertEquals("'a',\n'b',\n'c'", TextEdits.wrapLines("a,\nb,\nc", 0, 7, "'", "'").text);
    }

    @Test
    public void caretsAtLineEnds() {
        int[][] c = TextEdits.caretsAtLineEnds("ab\r\ncd\nef", 0, 8);
        assertEquals(3, c.length);
        assertArrayEquals(new int[] {2, 0}, c[0]);
        assertArrayEquals(new int[] {6, 0}, c[1]);
    }

    @Test
    public void linesToIn() {
        assertEquals("IN ('a', 'it''s', 'b')", TextEdits.linesToList("a\n it's \n\na\nb\n", true, true));
        assertEquals("1, 2", TextEdits.linesToList("1\n2", false, false));
    }

    @Test
    public void numbering() {
        assertEquals("1,3,5", TextEdits.number("x,x,x", new int[][] {{0, 1}, {2, 1}, {4, 1}}, 1, 2).text);
    }

    @Test
    public void cases() {
        assertEquals("order_id", TextEdits.convertCase("orderId", "snake"));
        assertEquals("orderId", TextEdits.convertCase("order_id", "camel"));
        assertEquals("ORDER ID", TextEdits.convertCase("order id", "upper"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void overlapRejected() {
        TextEdits.mapSelections("abcdef", new int[][] {{0, 3}, {2, 2}}, s -> s);
    }

    @Test(timeout = 5000)
    public void linesToListHandlesHundredThousandLines() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100_000; i++) {
            sb.append(i).append('\n');
        }
        String r = TextEdits.linesToList(sb.toString(), false, false);
        assertEquals(688_888, r.length());
    }

    @Test
    public void wordMoves() {
        assertEquals(3, TextEdits.nextWord("one two", 0));
        assertEquals(7, TextEdits.nextWord("one two", 3));
        assertEquals(4, TextEdits.nextWord("a.b.c", 1) + 2);
        assertEquals(4, TextEdits.prevWord("one two", 7));
        assertEquals(0, TextEdits.prevWord("one two", 4));
    }
}
