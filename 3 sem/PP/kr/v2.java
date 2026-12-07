import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class v2 {
    public static void main(String[] args) {
        Path in = Path.of("input2.txt");
        Path out = Path.of("output2.txt");
        try {
            List<String> numbers = readNumbers(in);
            List<BigDecimal> decimals = new ArrayList<>();
            for (String s : numbers) {
                decimals.add(new BigDecimal(s));
            }
            BigDecimal product = BigDecimal.ONE;
            for (BigDecimal d : decimals) {
                product = product.multiply(d);
            }
            Pattern pattern = Pattern.compile("5[3-7]*");
            List<String> matched = new ArrayList<>();
            for (String s : numbers) {
                Matcher m = pattern.matcher(s);
                if (m.matches()) {
                    matched.add(s);
                }
            }
            List<String> result = new ArrayList<>();
            result.add("Исходные числа (строки): " + numbers);
            result.add("List<BigDecimal>: " + decimals);
            result.add("Произведение элементов: " + product.stripTrailingZeros().toPlainString());
            result.add("Подходящие числа: " + matched);
            for (String line : result) {
                System.out.println(line);
            }
            Files.write(out, result);
        } catch (IOException e) {
            System.err.println("Ошибка работы с файлом: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.err.println("В файле есть не число: " + e.getMessage());
        }
    }
    private static List<String> readNumbers(Path in) throws IOException {
        String text = Files.readString(in);
        List<String> numbers = new ArrayList<>(Arrays.asList(text.trim().split("\\s+")));
        numbers.removeIf(String::isEmpty);
        return numbers;
    }
}
