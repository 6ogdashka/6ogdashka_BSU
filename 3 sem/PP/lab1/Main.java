import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Scanner;

class SeriesCalculator {
    static final int MIN_K = 1;
    static final int MAX_K = 1000;
    private static final double LOWER_BOUND = -1.0;
    private static final double UPPER_BOUND = 1.0;
    private static final int MAX_ITERATIONS = 10_000_000;

    private SeriesCalculator() {
    }

    public static double calculateSimple(double x, int k) {
        validateX(x);
        validateK(k);
        double e = Math.pow(10, -k);
        if (e == 0.0) {
            e = Double.MIN_VALUE;
        }

        double sum = 1.0;
        double term = 1.0;

        for (int n = 1; n <= MAX_ITERATIONS; n++) {
            term = term * (-x) * (2.0 * n - 1.0) / (2.0 * n);
            if (Math.abs(term) < e) {
                return sum;
            }
            sum += term;
        }
        throw new ArithmeticException("Ряд не сошёлся за " + MAX_ITERATIONS
                + " итераций: x = " + x + " слишком близко к границе интервала");
    }

    public static BigDecimal calculateBig(String xStr, int k) {
        Objects.requireNonNull(xStr, "xStr");

        validateK(k);

        BigDecimal x = new BigDecimal(xStr.trim());
        validateX(x);

        BigDecimal e = BigDecimal.ONE.movePointLeft(k);

        MathContext mc = new MathContext(k + 5, RoundingMode.HALF_UP);

        BigDecimal sum = BigDecimal.ONE;
        BigDecimal term = BigDecimal.ONE;

        for (int n = 1; n <= MAX_ITERATIONS; n++) {
            BigDecimal numerator = BigDecimal.valueOf(2L * n - 1).multiply(x.negate());

            BigDecimal denominator = BigDecimal.valueOf(2L * n);

            BigDecimal multiplier = numerator.divide(denominator, mc);

            term = term.multiply(multiplier, mc);

            if (term.abs().compareTo(e) < 0) {
                return sum;
            }
            sum = sum.add(term);
        }
        throw new ArithmeticException("Ряд не сошёлся за " + MAX_ITERATIONS
                + " итераций: x = " + x + " слишком близко к границе интервала");
    }
    private static void validateX(double x) {
        if (Double.isNaN(x) || Double.isInfinite(x)) {
            throw new IllegalArgumentException("x должен быть конечным числом, получено: " + x);
        }
        if (x <= LOWER_BOUND || x >= UPPER_BOUND) {
            throw new IllegalArgumentException("Ряд сходится только при -1 < x < 1, получено x = " + x);
        }
    }
    private static void validateX(BigDecimal x) {
        if (x.abs().compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("Ряд сходится только при -1 < x < 1, получено x = " + x);
        }
    }
    private static void validateK(int k) {
        if (k < MIN_K || k > MAX_K) {
            throw new IllegalArgumentException("Точность k должна быть натуральным числом от "
                    + MIN_K + " до " + MAX_K + ", получено k = " + k);
        }
    }
}

public class Main {

    private Main() {
    }

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("--- Ввод для простых типов (double) ---");
        double xDouble = readDouble(scanner, "Введите x (-1 < x < 1): ");
        int kDouble = readInt(scanner, "Введите k (натуральное число): ");

        System.out.println("\n--- Ввод для типов BigDecimal ---");
        String xStr = readLine(scanner, "Введите x (-1 < x < 1): ");
        int kBig = readInt(scanner, "Введите k (натуральное число): ");

        try {
            double sumDouble = SeriesCalculator.calculateSimple(xDouble, kDouble);
            double standardDouble = 1.0 / Math.sqrt(1.0 + xDouble);

            BigDecimal sumBig = SeriesCalculator.calculateBig(xStr, kBig);
            double standardBigDouble = 1.0 / Math.sqrt(1.0 + Double.parseDouble(xStr));

            printResults(sumDouble, standardDouble, sumBig, standardBigDouble, kDouble, kBig);
        } catch (IllegalArgumentException | ArithmeticException e) {
            System.err.println("Ошибка: " + e.getMessage());
        }
    }

    private static void printResults(double sumDouble, double standardDouble,
                                     BigDecimal sumBig, double standardBigDouble,
                                     int kDouble, int kBig) {
        int precisionDouble = kDouble + 1;
        int precisionBig = kBig + 1;

        System.out.println("\n--- Результаты ---");
        System.out.printf("Моя сумма (double)      : %+-20." + precisionDouble + "f%n", sumDouble);
        System.out.printf("Стандартная сумма (double): %+-20." + precisionDouble + "f%n", standardDouble);
        System.out.printf("Моя сумма (BigDecimal)  : %+-20." + precisionBig + "f%n", sumBig);
        System.out.printf("Стандартная сумма (Big)   : %+-20." + precisionBig + "f%n", standardBigDouble);

        int roundedDouble = (int) Math.round(sumDouble);
        int roundedBig = sumBig.setScale(0, RoundingMode.HALF_UP).intValue();

        System.out.printf("Округленная сумма (double) в 16-ричном: %#X%n", roundedDouble);
        System.out.printf("Округленная сумма (Big) в 8-ричном    : %#o%n", roundedBig);
    }

    private static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("Входные данные закончились");
        }
        return scanner.nextLine().trim();
    }

    private static double readDouble(Scanner scanner, String prompt) {
        while (true) {
            String line = readLine(scanner, prompt);
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.println("Ожидалось вещественное число, повторите ввод.");
            }
        }
    }

    private static int readInt(Scanner scanner, String prompt) {
        while (true) {
            String line = readLine(scanner, prompt);
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Ожидалось целое число, повторите ввод.");
            }
        }
    }
}
