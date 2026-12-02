import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import java.text.ParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class TextProcessorTest {

    private static final String TEXT =
            "Начало1 ;,, 1.5e-3,763.73, | 14-30 ;; А5, Б3, , -2.4E+5 ;| 24-15 ,С3, Код9 | 4.22 ;; конец2";
    private static final String DELIMITERS = ";|,";
    private static final String DELIMITERS_WITH_SPACE = ";|, ";

    @Rule
    public final Timeout timeout = Timeout.seconds(30);

    private List<String> tokens;

    @Before
    public void setUp() {
        tokens = TextProcessor.processText(TEXT, DELIMITERS_WITH_SPACE);
    }

    @Test
    public void shouldSplitTextBySeveralDelimiters() {
        List<String> actual = TextProcessor.processText("abc;;def,ghi", ";,");

        assertEquals(Arrays.asList("abc", "def", "ghi"), actual);
    }

    @Test
    public void shouldIgnoreRepeatedAndMixedDelimiters() {
        List<String> actual = TextProcessor.processText("a;;b,,,c|d", ";|,");

        assertEquals("несколько разделителей подряд не создают пустых лексем",
                Arrays.asList("a", "b", "c", "d"), actual);
    }

    @Test
    public void shouldSplitLabTextIntoTwelveTokens() {
        assertEquals(Arrays.asList(
                        "Начало1", "1.5e-3", "763.73", "14-30", "А5", "Б3",
                        "-2.4E+5", "24-15", "С3", "Код9", "4.22", "конец2"),
                tokens);
    }

    @Test
    public void shouldReturnEmptyListForEmptyText() {
        assertTrue("пустой текст не содержит лексем",
                TextProcessor.processText("", DELIMITERS).isEmpty());
    }

    @Test
    public void shouldReturnSingleTokenWhenThereAreNoDelimiters() {
        assertEquals(Collections.singletonList("лексема"),
                TextProcessor.processText("лексема", DELIMITERS));
    }

    @Test
    public void shouldRejectNullText() {
        assertThrows(NullPointerException.class, () -> TextProcessor.processText(null, DELIMITERS));
    }

    @Test
    public void shouldFindFirstExponentialNumber() {
        assertEquals("1.5e-3", TextProcessor.getFirstExpToken(tokens));
    }

    @Test
    public void shouldReturnNullWhenThereIsNoExponentialNumber() {
        assertNull(TextProcessor.getFirstExpToken(Arrays.asList("abc", "1.5", "14-30")));
    }

    @Test
    public void shouldCompareExponentialNumbersByValue() {
        assertTrue("1.5e-3 > -2.4E+5", TextProcessor.ComparatorExp("1.5e-3", "-2.4E+5") > 0);
        assertTrue("-2.4E+5 < 1.5e-3", TextProcessor.ComparatorExp("-2.4E+5", "1.5e-3") < 0);
        assertEquals("одинаковые значения сравниваются как равные",
                0, TextProcessor.ComparatorExp("1e2", "100.0e0"));
    }

    @Test
    public void shouldSortExponentialNumbersAscending() {
        String[] actual = TextProcessor.findAndSortExpNumbers(tokens);

        assertArrayEquals(new String[]{"-2.4E+5", "1.5e-3"}, actual);
    }

    @Test
    public void shouldReturnEmptyArrayWhenThereAreNoExponentialNumbers() {
        String[] actual = TextProcessor.findAndSortExpNumbers(Arrays.asList("abc", "763.73"));

        assertEquals(0, actual.length);
    }

    @Test
    public void shouldFindTimeInLabText() throws ParseException {
        assertEquals(Collections.singletonList("14-30"), TextProcessor.findTimes(tokens));
    }

    @Test
    public void shouldReturnEmptyListWhenThereIsNoTime() throws ParseException {
        assertTrue(TextProcessor.findTimes(Arrays.asList("abc", "1.5e-3", "1230")).isEmpty());
    }

    @Test
    public void shouldKeepOrderOfTimes() throws ParseException {
        assertEquals(Arrays.asList("00-00", "23-59", "12-30"),
                TextProcessor.findTimes(Arrays.asList("00-00", "число 5", "23-59", "12-30")));
    }

    @Test
    public void shouldInsertRandomNumberRightAfterFirstExponentialNumber() {
        String result = TextProcessor.insertRandomNumber(TEXT, "1.5e-3", DELIMITERS);

        assertTrue("число вставляется сразу после первого экспоненциального числа, получено: " + result,
                result.startsWith("Начало1 ;,, 1.5e-3;"));
        assertTrue("вставлено число с двумя знаками после запятой, получено: " + result,
                result.matches(".*1\\.5e-3;\\d+\\.\\d{2};.*"));
        assertEquals("если убрать вставку, должен получиться исходный текст",
                TEXT, result.replaceFirst(";\\d+\\.\\d{2};", ""));
    }

    @Test
    public void shouldInsertRandomNumberInMiddleWhenThereIsNoExponentialNumber() {
        String text = "Начало ;,, 763.73, | 14-30 ;; конец";

        String result = TextProcessor.insertRandomNumber(text, null, DELIMITERS);

        assertNotEquals("текст должен измениться", text, result);
        assertTrue("число вставлено между разделителями, получено: " + result,
                result.matches(".*;\\d+\\.\\d{2};.*"));
        assertEquals("если убрать вставку, должен получиться исходный текст",
                text, result.replaceFirst(";\\d+\\.\\d{2};", ""));
    }

    @Test
    public void shouldAppendRandomNumberWhenTextHasNoDelimiters() {
        String result = TextProcessor.insertRandomNumber("abcdef", null, ";");

        assertTrue("получено: " + result, result.matches("abcdef;\\d+\\.\\d{2};"));
    }

    @Test
    public void shouldInsertInMiddleWhenFirstExpNumberIsAbsentFromText() {
        String result = TextProcessor.insertRandomNumber("abcdef", "1.5e-3", ";");

        assertTrue("получено: " + result, result.matches("abcdef;\\d+\\.\\d{2};"));
    }

    @Test
    public void shouldRejectEmptyDelimiters() {
        assertThrows("пустая строка разделителей не позволяет вставить число",
                IllegalArgumentException.class, () -> TextProcessor.insertRandomNumber("abc", null, ""));
        assertThrows(IllegalArgumentException.class, () -> TextProcessor.insertRandomNumber("abc", null, null));
    }

    @Test
    public void shouldRemoveShortestSubstringsFromLabText() {
        String expected = "Начало1 ;,, 1.5e-3,763.73, | 14-30 ;; , , , -2.4E+5 ;| 24-15 ,, Код9 | 4.22 ;; конец2";

        assertEquals(expected, TextProcessor.removeMinLengthSubstrings(TEXT));
    }

    @Test
    public void shouldRemoveOnlyShortestSubstring() {
        assertEquals(" | привет 4.22 | конец2",
                TextProcessor.removeMinLengthSubstrings("Код9 | привет 4.22 | конец2"));
    }

    @Test
    public void shouldRemoveWholeSubstringThatEndsWithSeveralDigits() {
        assertEquals("", TextProcessor.removeMinLengthSubstrings("Код99"));
    }

    @Test
    public void shouldNotCutShorterSubstringOutOfLongerOne() {
        assertEquals("БА5, ", TextProcessor.removeMinLengthSubstrings("БА5, А5"));
    }

    @Test
    public void shouldReturnSameTextWhenThereAreNoMatches() {
        String text = "123 456 7.5";

        assertEquals("подстрок, начинающихся с русской буквы, нет", text,
                TextProcessor.removeMinLengthSubstrings(text));
    }

    @Test
    public void shouldRejectNullTextWhenRemovingSubstrings() {
        assertThrows(NullPointerException.class, () -> TextProcessor.removeMinLengthSubstrings(null));
    }

    @Test
    public void shouldProcessTextFromStartToFinish() throws ParseException {
        String firstExp = TextProcessor.getFirstExpToken(tokens);
        String afterInsert = TextProcessor.insertRandomNumber(TEXT, firstExp, DELIMITERS);
        String result = TextProcessor.removeMinLengthSubstrings(afterInsert);

        assertArrayEquals(new String[]{"-2.4E+5", "1.5e-3"}, TextProcessor.findAndSortExpNumbers(tokens));
        assertEquals("1.5e-3", firstExp);
        assertEquals(Collections.singletonList("14-30"), TextProcessor.findTimes(tokens));

        assertTrue("получено: " + result, result.matches("Начало1 ;,, 1\\.5e-3;\\d+\\.\\d{2};,763\\.73, \\| 14-30 ;; "
                + ", , , -2\\.4E\\+5 ;\\| 24-15 ,, Код9 \\| 4\\.22 ;; конец2"));
    }
}
