import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class Variant3 {
    public static void main(String[] args) throws IOException {
        Path in = Path.of(args.length > 0 ? args[0] : "input3.txt");
        Path out = Path.of("output3.txt");

        // 1. читаем числа и лексемы из файла (разделители — пробелы) в List<String>
        List<String> tokens = new ArrayList<>(Arrays.asList(Files.readString(in).trim().split("\\s+")));
        tokens.removeIf(String::isEmpty);

        List<String> numbers = tokens.stream().filter(t -> t.matches("[+-]?\\d+")).collect(Collectors.toList());
        List<String> lexemes = tokens.stream().filter(t -> !t.matches("[+-]?\\d+")).collect(Collectors.toList());

        // 2. второй List: сортировка по длине строки, затем по наличию цифры 0
        List<String> sorted = new ArrayList<>(tokens);
        sorted.sort(Comparator.comparingInt(String::length)
                .thenComparing(t -> t.indexOf('0') < 0));

        // 3. регулярное выражение: [необязательная цифра] + 4-9 разделителей + число 200..499 + 2 любых символа
        //    matches() сам проверяет всю строку, поэтому ^ и $ не нужны
        Pattern pattern = Pattern.compile("\\d?[@#$^&*(){}]{4,9}[2-4]\\d\\d..");
        List<String> matched = tokens.stream()
                .filter(t -> pattern.matcher(t).matches())
                .collect(Collectors.toList());

        // 4. вывод результатов в консоль и в файл
        List<String> result = List.of(
                "Числа: " + numbers,
                "Лексемы: " + lexemes,
                "Отсортированный List: " + sorted,
                "Лексемы по шаблону: " + matched);
        result.forEach(System.out::println);
        Files.write(out, result);
    }
}
