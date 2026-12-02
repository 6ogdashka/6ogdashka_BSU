#!/usr/bin/env bash

set -u

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

JUNIT_JAR="$HOME/.m2/repository/junit/junit/4.13.2/junit-4.13.2.jar"
HAMCREST_JAR="$HOME/.m2/repository/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar"
GSON_JAR="$HOME/.m2/repository/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
CLASSPATH_JARS="$JUNIT_JAR:$HAMCREST_JAR"

if [[ ! -f "$JUNIT_JAR" || ! -f "$HAMCREST_JAR" ]]; then
    echo "Не найдены jar-файлы JUnit/Hamcrest:" >&2
    echo "  $JUNIT_JAR" >&2
    echo "  $HAMCREST_JAR" >&2
    echo "Один раз запустите 'mvn test' в любой лабе, чтобы Maven их скачал." >&2
    exit 1
fi

if [[ "$#" -gt 0 ]]; then
    LABS=("$@")
else
    LABS=(lab1 lab2 lab3)
fi

BUILD_ROOT="${TMPDIR:-/tmp}/pp-tests"
FAILED=()
SUMMARY=()

for LAB in "${LABS[@]}"; do
    LAB_DIR="$ROOT/$LAB"

    if [[ ! -d "$LAB_DIR" ]]; then
        echo "Нет такой папки: $LAB_DIR" >&2
        FAILED+=("$LAB")
        SUMMARY+=("$LAB: НЕТ ПАПКИ")
        continue
    fi

    OUT="$BUILD_ROOT/$LAB"
    rm -rf "$OUT"
    mkdir -p "$OUT"

    echo
    echo "=================== $LAB ==================="

    LIB_CP=""
    if [[ "$LAB" == "lab3" ]]; then
        if [[ ! -f "$GSON_JAR" ]]; then
            echo "Не найден jar Gson: $GSON_JAR" >&2
            echo "Один раз запустите 'mvn -f $LAB/pom.xml dependency:resolve' (нужна сеть)." >&2
            FAILED+=("$LAB")
            SUMMARY+=("$LAB: НЕТ GSON")
            continue
        fi
        LIB_CP="$GSON_JAR"
    fi

    LAB_CP="$OUT:$CLASSPATH_JARS${LIB_CP:+:$LIB_CP}"

    if ! javac -encoding UTF-8 -cp "$LAB_CP" -d "$OUT" "$LAB_DIR"/*.java; then
        echo "ОШИБКА КОМПИЛЯЦИИ (основной код) в $LAB" >&2
        FAILED+=("$LAB")
        continue
    fi

    if ! javac -encoding UTF-8 -cp "$LAB_CP" -d "$OUT" "$LAB_DIR"/src/test/java/*.java; then
        echo "ОШИБКА КОМПИЛЯЦИИ (тесты) в $LAB" >&2
        FAILED+=("$LAB")
        continue
    fi

    TEST_CLASSES=()
    for FILE in "$LAB_DIR"/src/test/java/*.java; do
        NAME="$(basename "$FILE" .java)"
        TEST_CLASSES+=("$NAME")
    done

    RESULT_FILE="$BUILD_ROOT/$LAB.log"
    if ( cd "$LAB_DIR" && java -Dfile.encoding=UTF-8 -cp "$LAB_CP" \
            org.junit.runner.JUnitCore "${TEST_CLASSES[@]}" > "$RESULT_FILE" 2>&1 ); then
        TESTS="$(grep -o 'OK ([0-9]* tests*)' "$RESULT_FILE" | tail -1)"
        echo "OK: ${TESTS:-тесты пройдены}"
        SUMMARY+=("$LAB: ${TESTS:-OK}")
    else
        echo "ПРОВАЛ:" >&2
        grep -E 'Tests run|^[0-9]+\) |FAILURES' "$RESULT_FILE" >&2 || true
        echo "(полный вывод: $RESULT_FILE)" >&2
        FAILED+=("$LAB")
        SUMMARY+=("$LAB: ПРОВАЛ")
    fi
done

echo
echo "=================== ИТОГ ==================="
for LINE in "${SUMMARY[@]}"; do
    echo "  $LINE"
done

if [[ "${#FAILED[@]}" -gt 0 ]]; then
    echo "Есть падения: ${FAILED[*]}"
    exit 1
fi

echo "Все тесты зелёные."
