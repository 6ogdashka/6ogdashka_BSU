import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.StringTokenizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextProcessor {

    private static final Pattern EXP_NUMBER_PATTERN = Pattern.compile("^[-+]?\\d+(\\.\\d+)?[eE][-+]?\\d+$");
    private static final Pattern TIME_PATTERN = Pattern.compile("^(0[0-9]|1[0-9]|2[0-3])-(0[0-9]|[0-5][0-9])$");
    private static final Pattern RU_WORD_ENDING_WITH_DIGIT_PATTERN =
            Pattern.compile("[а-яА-ЯёЁ][а-яА-ЯёЁ0-9\\s]*\\d");
    private static final String TIME_FORMAT = "HH-mm";
    private static final double RANDOM_BOUND = 1000.0;

    private TextProcessor() {
    }

    public static List<String> processText(String text, String delimiters) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(delimiters, "delimiters");

        List<String> tokens = new ArrayList<>();
        StringTokenizer tokenizer = new StringTokenizer(text, delimiters);
        while (tokenizer.hasMoreTokens()) {
            tokens.add(tokenizer.nextToken());
        }
        return tokens;
    }

    public static String getFirstExpToken(List<String> tokens) {
        Objects.requireNonNull(tokens, "tokens");

        for (String token : tokens) {
            if (EXP_NUMBER_PATTERN.matcher(token).matches()) {
                return token;
            }
        }
        return null;
    }

    public static int ComparatorExp(String s1, String s2) {
        return Double.compare(Double.parseDouble(s1), Double.parseDouble(s2));
    }

    public static String[] findAndSortExpNumbers(List<String> tokens) {
        Objects.requireNonNull(tokens, "tokens");

        List<String> numbers = new ArrayList<>();
        for (String token : tokens) {
            if (EXP_NUMBER_PATTERN.matcher(token).matches()) {
                numbers.add(token);
            }
        }

        String[] result = numbers.toArray(new String[0]);
        Arrays.sort(result, TextProcessor::ComparatorExp);
        return result;
    }

    public static List<String> findTimes(List<String> tokens) throws ParseException {
        Objects.requireNonNull(tokens, "tokens");

        List<String> times = new ArrayList<>();
        SimpleDateFormat format = new SimpleDateFormat(TIME_FORMAT);
        format.setLenient(false);

        for (String token : tokens) {
            if (TIME_PATTERN.matcher(token).matches()) {
                Date date = format.parse(token);
                times.add(format.format(date));
            }
        }
        return times;
    }

    public static String insertRandomNumber(String text, String firstExp, String delimiters) {
        Objects.requireNonNull(text, "text");
        if (delimiters == null || delimiters.isEmpty()) {
            throw new IllegalArgumentException("Набор разделителей не может быть пустым");
        }

        double randomValue = Math.random() * RANDOM_BOUND;
        char delimiter = delimiters.charAt(0);
        String insertion = delimiter + String.format(Locale.US, "%.2f", randomValue) + delimiter;

        StringBuilder result = new StringBuilder(text);

        if (firstExp != null) {
            int position = result.indexOf(firstExp);
            if (position >= 0) {
                result.insert(position + firstExp.length(), insertion);
                return result.toString();
            }
        }

        int position = result.length() / 2;
        while (position < result.length() && delimiters.indexOf(result.charAt(position)) < 0) {
            position++;
        }
        result.insert(position, insertion);
        return result.toString();
    }

    public static String removeMinLengthSubstrings(String text) {
        Objects.requireNonNull(text, "text");

        Matcher matcher = RU_WORD_ENDING_WITH_DIGIT_PATTERN.matcher(text);

        int minLength = Integer.MAX_VALUE;
        while (matcher.find()) {
            minLength = Math.min(minLength, matcher.group().length());
        }
        if (minLength == Integer.MAX_VALUE) {
            return text;
        }

        StringBuilder result = new StringBuilder(text.length());
        matcher.reset();
        while (matcher.find()) {
            String match = matcher.group();
            String replacement = (match.length() == minLength) ? "" : Matcher.quoteReplacement(match);
            matcher.appendReplacement(result, replacement);
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
