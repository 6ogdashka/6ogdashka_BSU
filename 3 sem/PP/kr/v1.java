import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class v1 {
    public static void main(String[] args) throws IOException {
        Path in = Path.of("input1.txt");
        Path out = Path.of("output1.txt");
        List<String> numbers = new ArrayList<>();
        for (String line : Files.readAllLines(in))
            numbers.addAll(Arrays.asList(line.trim().split("\\s+")));
        numbers.removeIf(String::isEmpty);
        List<BigInteger> bigInts = numbers.stream()
                .map(BigInteger::new)
                .collect(Collectors.toList());
        BigInteger sum = bigInts.stream().reduce(BigInteger.ZERO, BigInteger::add);
        Pattern pattern = Pattern.compile("1[0-37-9]*0");
        List<String> matched = numbers.stream()
                .filter(s -> pattern.matcher(s).matches())
                .collect(Collectors.toList());
        List<String> result = List.of(
                "Исходные числа (строки): " + numbers,
                "List<BigInteger>: " + bigInts,
                "Сумма элементов: " + sum,
                "Подходящие числа: " + matched);
        result.forEach(System.out::println);
        Files.write(out, result);
    }
}

