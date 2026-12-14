package shop;

import java.util.List;

public final class StringBenchmark {
    private static final String PIECE = "x";

    private StringBenchmark() {
    }

    public static List<BenchmarkResult> run(int iterations) {
        byBuilder(20000);
        byBuffer(20000);
        byPlus(3000);
        return List.of(byPlus(iterations), byBuilder(iterations), byBuffer(iterations));
    }

    private static BenchmarkResult byPlus(int iterations) {
        String result = "";
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            result += PIECE;
        }
        return new BenchmarkResult("оператор \"+\"", iterations, (System.nanoTime() - start) / 1_000_000.0, result.length());
    }

    private static BenchmarkResult byBuilder(int iterations) {
        StringBuilder sb = new StringBuilder();
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sb.append(PIECE);
        }
        return new BenchmarkResult("StringBuilder", iterations, (System.nanoTime() - start) / 1_000_000.0, sb.length());
    }

    private static BenchmarkResult byBuffer(int iterations) {
        StringBuffer sb = new StringBuffer();
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sb.append(PIECE);
        }
        return new BenchmarkResult("StringBuffer", iterations, (System.nanoTime() - start) / 1_000_000.0, sb.length());
    }

    public static String conclusion(List<BenchmarkResult> results) {
        BenchmarkResult plus = results.get(0);
        BenchmarkResult builder = results.get(1);
        BenchmarkResult buffer = results.get(2);
        double ratio = plus.millis() / Math.max(builder.millis(), 0.001);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Конкатенація через \"+\" виявилась повільнішою за StringBuilder приблизно у %.0f разів.%n", ratio));
        sb.append("Причина: String незмінний, тому кожне \"+\" створює новий рядок і копіює весь попередній вміст ");
        sb.append("(квадратична складність), а StringBuilder дописує символи у внутрішній буфер (амортизовано лінійно).");
        sb.append(System.lineSeparator());
        if (buffer.millis() > builder.millis()) {
            sb.append("StringBuffer повільніший за StringBuilder через синхронізацію методів, тому в однопотоковому коді краще StringBuilder.");
        } else {
            sb.append("StringBuffer у цьому запуску виявився порівнянним зі StringBuilder: різниця від синхронізації мала.");
        }
        return sb.toString();
    }
}
