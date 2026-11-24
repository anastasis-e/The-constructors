#!/bin/bash
# Prints Java files, packages, lines of code, classes, methods and unit tests
# per subsystem.
# Run from the repository root: bash scripts/code-stats.sh

modules="common central-controller elevator-controller user-terminal evaluation"

count_files() {
    # Java source files, package-info.java included
    find "$1" -name '*.java' 2>/dev/null | wc -l | tr -d ' '
}

list_packages() {
    # The name of every package declared in the Java files, once each
    find "$1" -name '*.java' -exec grep -h '^package ' {} + 2>/dev/null \
        | sed 's/^package[[:space:]]*//; s/;.*//' | sort -u
}

count_packages() {
    list_packages "$1" | grep -c .
}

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

format='%-22s %6s %9s %6s %8s %8s %6s\n'
printf "$format" "Module" "Files" "Packages" "Lines" "Classes" "Methods" "Tests"
total_f=0; total_l=0; total_c=0; total_m=0; total_t=0
for m in $modules; do
    f=$(count_files "$m/src/main/java")
    p=$(count_packages "$m/src/main/java")
    l=$(count_lines "$m/src/main/java")
    c=$(count_classes "$m/src/main/java")
    me=$(count_methods "$m/src/main/java")
    t=$(count_tests "$m/src/test/java")
    printf "$format" "$m" "$f" "$p" "$l" "$c" "$me" "$t"
    total_f=$((total_f + f)); total_l=$((total_l + l)); total_c=$((total_c + c))
    total_m=$((total_m + me)); total_t=$((total_t + t))
done
# Packages are counted once overall, in case two modules share a package
total_p=$(for m in $modules; do list_packages "$m/src/main/java"; done \
    | sort -u | grep -c .)
printf "$format" "TOTAL" "$total_f" "$total_p" "$total_l" "$total_c" "$total_m" "$total_t"
echo "Test files (all modules): $(for m in $modules; do count_files "$m/src/test/java"; done | paste -sd+ - | bc)"
echo "Test code lines (all modules): $(for m in $modules; do count_lines "$m/src/test/java"; done | paste -sd+ - | bc)"