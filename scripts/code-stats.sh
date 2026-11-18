#!/bin/bash
# Prints lines of code, classes, methods and unit tests per subsystem.
# Run from the repository root: bash scripts/code-stats.sh

modules="common central-controller elevator-controller user-terminal evaluation"

count_lines() {
    # Java lines without blank lines and comments
    find "$1" -name '*.java' -exec cat {} + 2>/dev/null \
        | grep -Ev '^[[:space:]]*($|//|/\*|\*)' | wc -l | tr -d ' '
}

count_classes() {
    # Classes, records, enums and interfaces, nested ones included
    find "$1" -name '*.java' -exec cat {} + 2>/dev/null \
        | grep -Ec '^[[:space:]]*((public|protected|private|abstract|final|static|sealed) )*(class|record|enum|interface) [A-Z]'
}

count_methods() {
    # Methods and constructors that have a visibility or other modifier
    find "$1" -name '*.java' -exec cat {} + 2>/dev/null \
        | grep -E '^[[:space:]]+((public|protected|private|static|final|synchronized|abstract|default) )+[^=;]*\(' \
        | grep -Evc '(class|record|enum|interface|new) '
}

count_tests() {
    find "$1" -name '*.java' -exec cat {} + 2>/dev/null \
        | grep -Ec '@(Test|ParameterizedTest)'
}

printf '%-22s %8s %8s %8s %8s\n' "Module" "Lines" "Classes" "Methods" "Tests"
total_l=0; total_c=0; total_m=0; total_t=0
for m in $modules; do
    l=$(count_lines "$m/src/main/java")
    c=$(count_classes "$m/src/main/java")
    me=$(count_methods "$m/src/main/java")
    t=$(count_tests "$m/src/test/java")
    printf '%-22s %8s %8s %8s %8s\n' "$m" "$l" "$c" "$me" "$t"
    total_l=$((total_l + l)); total_c=$((total_c + c))
    total_m=$((total_m + me)); total_t=$((total_t + t))
done
printf '%-22s %8s %8s %8s %8s\n' "TOTAL" "$total_l" "$total_c" "$total_m" "$total_t"
echo "Test code lines (all modules): $(for m in $modules; do count_lines "$m/src/test/java"; done | paste -sd+ - | bc)"