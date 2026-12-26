# TestLogParser

Учебная задача по Java core: разбор лога автотестов с обработкой повторов и битых строк.

## Запуск в IntelliJ IDEA

1. Открыть папку проекта в IntelliJ IDEA.
2. Убедиться, что выбран JDK 21 (File → Project Structure → Project SDK).
3. Запустить конфигурацию **TestLogParser** (working directory — корень проекта).
   Либо открыть `src/TestLogParser.java` и нажать Run у метода `main`.

`run.log` лежит в корне проекта, поэтому `main` находит его без дополнительных настроек.

## Запуск из терминала

```powershell
javac -encoding UTF-8 -d out src/*.java
java -cp out TestLogParser
```

## Что делает программа

- `parse(List<String>)` разбирает строки формата `Имя|Статус|Длительность`.
- Для повторяющегося имени остаётся последняя попытка.
- Битые строки не выбрасывают исключение, а попадают в `errors` с причиной.
- `firstFailed(List<TestResult>)` возвращает `Optional<TestResult>`.
- `main` читает `run.log` через `BufferedReader` в try-with-resources и печатает отчёт.

## Ожидаемый вывод для приложенного `run.log`

```text
Результаты:
  LoginTest — PASSED (140 ms)
  CommentTest — SKIPPED (0 ms)
  CreateTaskTest — PASSED (920 ms)
Битые строки: CreateTaskTest|FAILED|89o — не число в длительности
Первый упавший: Упадений нет
```

> В образце из задания строка с ошибкой записана как `CreateTaskTest!FAILED|89o`.
> В ней только один разделитель `|`, поэтому корректный разбор видит два поля,
> а не три. В демо-логе используется запись `CreateTaskTest|FAILED|89o`:
> она позволяет показать именно ошибку «не число в длительности».
