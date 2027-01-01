#!/bin/sh
# Measures the error rate of the speech engine on open recordings from FLEURS (google/fleurs, CC BY 4.0).
# Needs the models: ./gradlew :speech:downloadModels. Downloads 160 MB once, to speech/build/fleurs.
#
# Raise a limit only together with the engine, and explain it in the pull request.
set -eu
cd "$(dirname "$0")/.."
data=speech/build/fleurs
source=https://huggingface.co/datasets/google/fleurs/resolve/70bb2e84b976b7e960aa89f1c648e09c59f894dd/data
clips=150

# <folder in FLEURS> <SHA-256 of the sound> <SHA-256 of the list>
download() {
    [ -f "$data/$1/done" ] && return
    mkdir -p "$data/$1"
    # The start of the archive is enough. Its last file is cut, but there are more files than needed.
    curl -sSfL --retry 3 --range 0-79999999 -o "$data/$1/sound.tar.gz" "$source/$1/audio/dev.tar.gz"
    curl -sSfL --retry 3 -o "$data/$1/list.tsv" "$source/$1/dev.tsv"
    printf '%s  %s\n' "$2" "$data/$1/sound.tar.gz" "$3" "$data/$1/list.tsv" | sha256sum --check --quiet
    tar -xzf "$data/$1/sound.tar.gz" -C "$data/$1" 2> /dev/null || true
    rm "$data/$1/sound.tar.gz"
    touch "$data/$1/done"
}

download ru_ru 78a67ed385fd566c99403455ed9b000c7892d1bce9e0afffe84add050f99c38c \
    25d9dc88a7533fc0f303354a8e6d3c8186c557229c9a0024487090a11226171e
download en_us 943199f18b0f3a25775c1ace58dd50ebb816e2a04d6422b72ecaf14a87f19f01 \
    9d57ee7e91e9d4c92edb39f6bbea668ef8dc2a3ff96eb510d5580b2ad05d17ec

export CARGO_TARGET_DIR="$PWD/speech/build/accuracy"
(cd speech/accuracy && cargo test --quiet --locked > /dev/null && cargo build --release --quiet --locked)

# <language> <folder in FLEURS> <limit, %>
check() {
    "$CARGO_TARGET_DIR/release/accuracy" speech/build/generated/assets/downloadModels \
        "$1" "$data/$2/list.tsv" "$data/$2/dev" "$clips" "$3"
}

echo "| Language | Clips | Wrong words | Error rate | Limit |"
echo "|---|---|---|---|---|"
failed=0
check ru ru_ru 6.25 || failed=1
check en en_us 9.25 || failed=1
exit "$failed"
