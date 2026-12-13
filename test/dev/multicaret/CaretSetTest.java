package dev.multicaret;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class CaretSetTest {
    private static final String T = "id, name, id2, id";

    @Test
    public void emptyCaretSelectsWordThenAddsNext() {
        CaretSet c = CaretSet.of(1, 0).addNext(T, true);
        assertArrayEquals(new int[] {0, 2}, c.last());
        c = c.addNext(T, true);
        assertEquals(2, c.size());
        assertArrayEquals(new int[] {10, 2}, c.last());
    }

    @Test
    public void wrapsAroundAndStops() {
        CaretSet c = CaretSet.of(15, 2).addNext(T, true);
        assertArrayEquals(new int[] {0, 2}, c.last());
        c = c.addNext(T, true).addNext(T, true);
        assertEquals(3, c.size());
        assertSame(c, c.addNext(T, true));
    }

    @Test
    public void skipMovesPrimary() {
        CaretSet c = CaretSet.of(0, 2).addNext(T, true).skipNext(T, true);
        assertEquals(2, c.size());
        assertArrayEquals(new int[] {15, 2}, c.last());
    }

    @Test
    public void caseInsensitive() {
        assertEquals(3, CaretSet.of(0, 2).addAll("Id id ID", false).size());
        assertEquals(1, CaretSet.of(0, 2).addAll("Id id ID", true).size());
    }

    @Test
    public void toggleAndEsc() {
        CaretSet c = CaretSet.of(0, 0).toggleCaret(5).toggleCaret(9);
        assertEquals(3, c.size());
        assertEquals(2, c.toggleCaret(5).size());
        assertEquals(1, CaretSet.of(0, 0).toggleCaret(0).size());
        assertArrayEquals(new int[] {9, 0}, c.keepLast().last());
        assertEquals(2, c.removeLast().size());
    }

    @Test
    public void caretBelowKeepsColumnAndClamps() {
        String t = "abcd\nx\nefgh";
        CaretSet c = CaretSet.of(3, 0).addCaretBelow(t);
        assertArrayEquals(new int[] {6, 0}, c.last());
        c = c.addCaretBelow(t);
        assertArrayEquals(new int[] {8, 0}, c.last());
        assertEquals(1, CaretSet.of(0, 0).addCaretAbove(t).size());
    }

    @Test
    public void pasteDistribution() {
        assertArrayEquals(new String[] {"a", "b"}, CaretSet.distribute("a\nb", 2));
        assertArrayEquals(new String[] {"a", "b"}, CaretSet.distribute("a\nb\n", 2));
        assertArrayEquals(new String[] {"a\nb\nc", "a\nb\nc"}, CaretSet.distribute("a\nb\nc", 2));
    }

    @Test
    public void fromRangesKeepsLastAsPrimary() {
        CaretSet c = CaretSet.fromRanges(new int[][] {{0, 1}, {5, 2}});
        assertEquals(2, c.size());
        assertEquals(5, c.last()[0]);
    }

    @Test
    public void verticalCaretStaysBeforeCarriageReturn() {
        String t = "abcdef\r\nab\r\nabcdef";
        CaretSet down = CaretSet.of(5, 0).addCaretBelow(t); // line 2 is "ab": end is offset 10, before \r
        assertEquals(10, down.last()[0]);
        CaretSet up = CaretSet.of(17, 0).addCaretAbove(t); // from line 3 col 5 up to line 2
        assertEquals(10, up.last()[0]);
    }

    @Test
    public void sortedDropsCaretsInsideASelectedWord() {
        CaretSet s = CaretSet.fromRanges(new int[][] {{1, 0}, {11, 0}, {10, 3}});
        assertEquals(2, s.sorted().length);
        assertEquals(10, s.sorted()[1][0]);
        assertEquals(1, CaretSet.fromRanges(new int[][] {{4, 0}, {4, 0}}).sorted().length);
    }
}
