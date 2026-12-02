import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.text.ParseException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

@RunWith(Parameterized.class)
public class FindTimesParameterizedTest {

    @Parameterized.Parameters(name = "{index}: \"{0}\" -> {1}")
    public static Collection<Object[]> data() {
        return Arrays.asList(new Object[][]{
                {"00-00", Collections.singletonList("00-00")},
                {"09-05", Collections.singletonList("09-05")},
                {"14-30", Collections.singletonList("14-30")},
                {"23-59", Collections.singletonList("23-59")},
                {"24-00", Collections.emptyList()},
                {"12-60", Collections.emptyList()},
                {"9-30", Collections.emptyList()},
                {"1230", Collections.emptyList()},
                {"12-5", Collections.emptyList()},
                {"", Collections.emptyList()},
                {"1.5e-3", Collections.emptyList()}
        });
    }

    private final String token;

    private final List<String> expected;

    public FindTimesParameterizedTest(String token, List<String> expected) {
        this.token = token;
        this.expected = expected;
    }

    @Test
    public void shouldRecogniseOnlyValidTimeValues() throws ParseException {
        List<String> actual = TextProcessor.findTimes(Collections.singletonList(token));

        assertEquals("лексема \"" + token + "\"", expected, actual);
    }
}
