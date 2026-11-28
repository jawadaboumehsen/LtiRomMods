#!/bin/sh
# Runs the packaged script with fake device commands. No device properties or partitions are changed.
set -eu

project=$(CDPATH='' cd -- "$(dirname -- "$0")/../.." && pwd)
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
mkdir "$scratch/bin"

cat > "$scratch/bin/getprop" <<'EOF'
#!/bin/sh
case "$1" in
    ro.build.version.sdk) printf '%s\n' "$TEST_SDK" ;;
    ro.boot.slot_suffix) printf '%s\n' _a ;;
    ro.build.version.security_patch) printf '%s\n' 2026-02-01 ;;
    *) exit 1 ;;
esac
EOF
cat > "$scratch/bin/rezetprop" <<'EOF'
#!/bin/sh
printf '%s\n' "$*" >> "$TEST_LOG"
EOF
cat > "$scratch/bin/dd" <<'EOF'
#!/bin/sh
printf '%s' fixture-vbmeta
EOF
chmod 0755 "$scratch/bin/"*
export PATH="$scratch/bin:$PATH"
export TEST_SDK TEST_LOG

for TEST_SDK in 34 35 36 37 '' unknown 36-preview; do
    TEST_LOG="$scratch/properties"
    : > "$TEST_LOG"
    sh "$project/assets/prophide/prophide.sh"
    overrides=$(grep -c '^-n sys.oem_unlock_allowed 0$' "$TEST_LOG" || :)
    case "$TEST_SDK" in
        34|35) expected=1 ;;
        *) expected=0 ;;
    esac
    if [ "$overrides" -ne "$expected" ]; then
        echo "FAIL SDK '$TEST_SDK': expected $expected OEM-unlock overrides, got $overrides" >&2
        exit 1
    fi
    grep -v '^-n sys.oem_unlock_allowed ' "$TEST_LOG" > "$scratch/other-properties"
    if [ -f "$scratch/baseline" ]; then
        cmp "$scratch/baseline" "$scratch/other-properties"
    else
        cp "$scratch/other-properties" "$scratch/baseline"
    fi
    printf "PASS SDK '%s'\n" "$TEST_SDK"
done
