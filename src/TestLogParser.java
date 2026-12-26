import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class TestLogParser {

    private static final String SEPARATOR = "|";
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d+");

    private final List<String> errors = new ArrayList<>();

    public List<TestResult> parse(List<String> lines) {
        errors.clear();

        if (lines == null) {
            errors.add("список строк равен null — разбирать нечего");
            return List.of();
        }

        Set<TestResult> results = new LinkedHashSet<>();
        Map<String, TestResult> lastAttemptByName = new HashMap<>();

        for (String line : lines) {
            if (line == null) {
                addError("<null>", "пустая строка");
                continue;
            }

            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                addError("<пустая строка>", "пустая строка");
                continue;
            }

            String[] fields = trimmed.split(Pattern.quote(SEPARATOR), -1);
            if (fields.length != 3) {
                addError(trimmed, fieldCountError(trimmed, fields.length));
                continue;
            }

            String name = fields[0].trim();
            String statusText = fields[1].trim();
            String durationText = fields[2].trim();

            if (name.isEmpty()) {
                addError(trimmed, "пустое имя теста");
                continue;
            }
            if (statusText.isEmpty()) {
                addError(trimmed, "пустой статус");
                continue;
            }

            Status status;
            try {
                status = Status.valueOf(statusText);
            } catch (IllegalArgumentException e) {
                addError(trimmed, "неизвестный статус: " + statusText);
                continue;
            }

            if (durationText.isEmpty()) {
                addError(trimmed, "пустая длительность");
                continue;
            }
            if (!INTEGER.matcher(durationText).matches()) {
                addError(trimmed, "не число в длительности");
                continue;
            }

            long durationMs;
            try {
                durationMs = Long.parseLong(durationText);
            } catch (NumberFormatException e) {
                addError(trimmed, "слишком большая длительность");
                continue;
            }
            if (durationMs < 0) {
                addError(trimmed, "отрицательная длительность");
                continue;
            }

            TestResult current = new TestResult(name, status, durationMs);

            TestResult previous = lastAttemptByName.put(name, current);
            if (previous != null) {
                results.remove(previous);
            }
            results.add(current);
        }

        return new ArrayList<>(results);
    }

    public List<String> getErrors() {
        return List.copyOf(errors);
    }

    public static Optional<TestResult> firstFailed(List<TestResult> results) {
        if (results == null) {
            return Optional.empty();
        }

        for (TestResult result : results) {
            if (result.status() == Status.FAILED) {
                return Optional.of(result);
            }
        }
        return Optional.empty();
    }

    public static void main(String[] args) {
        Path logFile = Path.of("run.log");
        List<String> lines = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(logFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            System.err.println("Не удалось прочитать " + logFile.toAbsolutePath() + ": " + e.getMessage());
            return;
        }

        TestLogParser parser = new TestLogParser();
        List<TestResult> results = parser.parse(lines);
        List<String> parseErrors = parser.getErrors();

        System.out.println("Результаты:");
        for (TestResult result : results) {
            System.out.printf("  %s — %s (%d ms)%n",
                    result.name(), result.status(), result.durationMs());
        }

        if (parseErrors.isEmpty()) {
            System.out.println("Битые строки: нет");
        } else {
            System.out.println("Битые строки: " + parseErrors.get(0));
            for (int i = 1; i < parseErrors.size(); i++) {
                System.out.println("  " + parseErrors.get(i));
            }
        }

        String firstFailed = firstFailed(results)
                .map(result -> result.name() + " — " + result.status()
                        + " (" + result.durationMs() + " ms)")
                .orElse("Падений нет");
        System.out.println("Первый упавший: " + firstFailed);
    }

    private void addError(String source, String reason) {
        errors.add(source + " — " + reason);
    }

    private static String fieldCountError(String line, int fields) {
        if (!line.contains(SEPARATOR)) {
            return "нет разделителя '|' (ожидалось 3 поля)";
        }
        if (fields < 3) {
            return "недостаточно полей (ожидалось 3, найдено " + fields + ")";
        }
        return "слишком много полей (ожидалось 3, найдено " + fields + ")";
    }
}
