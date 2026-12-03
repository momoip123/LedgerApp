#!/usr/bin/env bash
# 用法：scripts/release.sh <versionName> <versionCode> "<本次功能说明>"
# 例：scripts/release.sh 1.6.0 6 "新增预算提醒"
set -euo pipefail
cd "$(dirname "$0")/.."
VERSION_NAME="${1:?缺少 versionName}"
VERSION_CODE="${2:?缺少 versionCode}"
NOTE="${3:?缺少版本说明}"

python3 - "$VERSION_NAME" "$VERSION_CODE" <<'PY'
import re,sys
name,code=sys.argv[1],sys.argv[2]
p='app/build.gradle.kts'
s=open(p).read()
s=re.sub(r'versionCode = \d+', f'versionCode = {code}', s, count=1)
s=re.sub(r'versionName = "[^"]+"', f'versionName = "{name}"', s, count=1)
open(p,'w').write(s)
PY
printf '%s\n' "$VERSION_NAME" > VERSION

JAVA_HOME=/home/user/buildenv/jdk-17.0.12+7 \
/home/user/buildenv/gradle-8.7/bin/gradle :app:assembleRelease --offline --no-daemon --console=plain
mkdir -p releases
cp app/build/outputs/apk/release/app-release.apk "releases/记账本-v${VERSION_NAME}.apk"

python3 - "$VERSION_NAME" "$VERSION_CODE" "$NOTE" <<'PY'
import sys
version,code,note=sys.argv[1],sys.argv[2],sys.argv[3]
p='README.md'
s=open(p).read()
marker='| v1.5.0 |'
today=__import__('datetime').date.today().isoformat()
row=f'| v{version} | {today} | {note} |\n'
if row not in s:
    s=s.replace(marker, row+marker, 1)
import re
s=re.sub(r'当前版本：\*\*v[0-9.]+\*\*（versionCode \d+）', f'当前版本：**v{version}**（versionCode {code}）', s, count=1)
open(p,'w').write(s)
PY
echo "已发布 v${VERSION_NAME} -> releases/记账本-v${VERSION_NAME}.apk"
