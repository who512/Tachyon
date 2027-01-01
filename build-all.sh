#!/usr/bin/env bash
# 一键构建所有支持的 Minecraft 版本，产物输出到 dist/
#   1.21.8 - 1.21.11  -> 根工程（Yarn 映射 + Loom 1.17.21）
#   26.1.2 - 26.4.1   -> mc26/ 子工程（无混淆，Mojang 官方名 + Loom 1.20.2，需要 Java 25）
# 用法: ./build-all.sh [mc_version ...]   不带参数则构建全部
set -euo pipefail
cd "$(dirname "$0")"

MOD_VERSION=$(grep '^mod_version=' gradle.properties | cut -d= -f2)
mkdir -p dist

# ---------- 1.21.8 - 1.21.11（Yarn） ----------
# <minecraft_version> <yarn_mappings> <fabric_version>
VERSIONS_121=(
  "1.21.8 1.21.8+build.1 0.136.1+1.21.8"
  "1.21.9 1.21.9+build.1 0.134.1+1.21.9"
  "1.21.10 1.21.10+build.3 0.138.4+1.21.10"
  "1.21.11 1.21.11+build.6 0.141.7+1.21.11"
)

for row in "${VERSIONS_121[@]}"; do
  read -r mc yarn fabric <<< "$row"
  if [ "$#" -gt 0 ]; then
    found=0
    for w in "$@"; do [ "$w" = "$mc" ] && found=1; done
    [ "$found" = 1 ] || continue
  fi
  echo ">>> 构建 Minecraft ${mc} (1.21.x / Yarn)"
  ./gradlew --no-daemon -q build \
    -Pminecraft_version="$mc" \
    -Pyarn_mappings="$yarn" \
    -Pfabric_version="$fabric"
  cp "build/libs/tachyon-${MOD_VERSION}-${mc}.jar" dist/
done

# ---------- 26.x（Mojang 官方名，无需 mappings，需 Java 25） ----------
# <minecraft_version> <fabric_version>
VERSIONS_26=(
  "26.1.2 0.155.5+26.1.2"
  "26.2 0.161.2+26.2"
  "26.3 0.170.0+26.3"
  "26.4.1 0.170.1+26.4.1"
)

for row in "${VERSIONS_26[@]}"; do
  read -r mc fabric <<< "$row"
  if [ "$#" -gt 0 ]; then
    found=0
    for w in "$@"; do [ "$w" = "$mc" ] && found=1; done
    [ "$found" = 1 ] || continue
  fi
  echo ">>> 构建 Minecraft ${mc} (26.x / Mojang 映射)"
  ./gradlew -p mc26 --no-daemon -q build \
    -Pminecraft_version="$mc" \
    -Pfabric_version="$fabric"
  cp "mc26/build/libs/tachyon-${MOD_VERSION}-${mc}.jar" dist/
done

echo ">>> 产物:"
ls -lh dist/
