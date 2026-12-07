#!/usr/bin/env bash
set -euo pipefail

ROOT="$(git rev-parse --show-toplevel)"
BUILD_ROOT="${ROOT}/build/pinned-htmlunit-slotmap-api28"
WORK_ROOT="${BUILD_ROOT}/sources"
RHINO_COMMIT="76460c0312bfd351df6f2bb11168102cdb54170a"
PACKAGING_COMMIT="3eb5071cdca4a357119d1063a53d5f2d47984ed2"
ARTIFACT_VERSION="5.3.0-legado.4-badcat.1"
PATCH_FILE="${ROOT}/third_party/htmlunit-core-js-5.3.0-legado.4/SlotMapOwner.patch"
FORK_DIR="${WORK_ROOT}/htmlunit-rhino-fork"
PACKAGING_DIR="${WORK_ROOT}/htmlunit-core-js"
MAVEN_DIR="${ROOT}/third_party/maven/org/htmlunit/htmlunit-core-js/${ARTIFACT_VERSION}"

rm -rf "${WORK_ROOT}"
mkdir -p "${WORK_ROOT}" "${BUILD_ROOT}"

git clone --no-checkout https://github.com/mgz0227/htmlunit-rhino-fork.git "${FORK_DIR}"
git -C "${FORK_DIR}" fetch --depth 1 origin "${RHINO_COMMIT}"
git -C "${FORK_DIR}" checkout --detach FETCH_HEAD
test "$(git -C "${FORK_DIR}" rev-parse HEAD)" = "${RHINO_COMMIT}"

git clone --no-checkout https://github.com/mgz0227/htmlunit-core-js.git "${PACKAGING_DIR}"
git -C "${PACKAGING_DIR}" fetch --depth 1 origin "${PACKAGING_COMMIT}"
git -C "${PACKAGING_DIR}" checkout --detach FETCH_HEAD
test "$(git -C "${PACKAGING_DIR}" rev-parse HEAD)" = "${PACKAGING_COMMIT}"

git -C "${FORK_DIR}" apply --check "${PATCH_FILE}"
git -C "${FORK_DIR}" apply "${PATCH_FILE}"
python3 - "${PACKAGING_DIR}/pom.xml" "${ARTIFACT_VERSION}" <<'PY'
from pathlib import Path
import re
import sys

pom = Path(sys.argv[1])
version = sys.argv[2]
text = pom.read_text(encoding="utf-8")

# This POM is used only to build a local runtime JAR, never to publish it.
# Remove exactly the Sonatype release-publishing extension from this temporary
# clone so Maven does not resolve an irrelevant build extension from Central.
publishing_plugin = re.compile(
    r"(?ms)^[ \\t]*<plugin>\\s*"
    r"<groupId>org\\.sonatype\\.central</groupId>\\s*"
    r"<artifactId>central-publishing-maven-plugin</artifactId>.*?"
    r"^[ \\t]*</plugin>\\s*"
)
text, removed = publishing_plugin.subn("", text)
if removed != 1:
    raise SystemExit(f"Expected exactly one Sonatype publishing plugin in {pom}, removed {removed}")

old = "<version>5.3.0-legado.4</version>"
if text.count(old) != 1:
    raise SystemExit(f"Expected exactly one project version marker in {pom}, got {text.count(old)}")
pom.write_text(text.replace(old, f"<version>{version}</version>", 1), encoding="utf-8")
print("LOCAL_BUILD_POM_PUBLISHING_EXTENSION=REMOVED")
PY

{
  echo "RHINO_FORK_COMMIT=$(git -C "${FORK_DIR}" rev-parse HEAD)"
  echo "PACKAGING_COMMIT=$(git -C "${PACKAGING_DIR}" rev-parse HEAD)"
  echo "SLOTMAP_PATCH_SHA256=$(sha256sum "${PATCH_FILE}" | awk '{print $1}')"
  echo "ARTIFACT_COORDINATE=org.htmlunit:htmlunit-core-js:${ARTIFACT_VERSION}"
} | tee "${BUILD_ROOT}/source-identity.txt"

(
  cd "${PACKAGING_DIR}"
  mvn --batch-mode -T 1 clean package \
    -Dmaven.test.skip=true -Dgpg.skip=true -Dmaven.javadoc.skip=true \
    -Dmaven.compiler.showWarnings=false
)

BUILT_JAR="${PACKAGING_DIR}/target/htmlunit-core-js-${ARTIFACT_VERSION}.jar"
test -s "${BUILT_JAR}"
mkdir -p "${MAVEN_DIR}"
cp "${BUILT_JAR}" "${MAVEN_DIR}/htmlunit-core-js-${ARTIFACT_VERSION}.jar"
cp "${PACKAGING_DIR}/pom.xml" "${MAVEN_DIR}/htmlunit-core-js-${ARTIFACT_VERSION}.pom"
cp "${BUILT_JAR}" "${BUILD_ROOT}/htmlunit-core-js-${ARTIFACT_VERSION}.jar"

JAR="${MAVEN_DIR}/htmlunit-core-js-${ARTIFACT_VERSION}.jar"
javap -classpath "${JAR}" -p -c 'org.htmlunit.corejs.javascript.SlotMapOwner$ThreadedAccess' \
  > "${BUILD_ROOT}/patched-threaded-access.javap"
if grep -E 'VarHandle|MethodHandle|findVarHandle|compareAndExchange|AtomicReferenceFieldUpdater' \
  "${BUILD_ROOT}/patched-threaded-access.javap"; then
  echo "Unsupported atomic/VarHandle linkage remains in ThreadedAccess" >&2
  exit 1
fi
grep -F 'monitorenter' "${BUILD_ROOT}/patched-threaded-access.javap"
grep -F 'monitorexit' "${BUILD_ROOT}/patched-threaded-access.javap"
javap -classpath "${JAR}" -p -v org.htmlunit.corejs.javascript.SlotMapOwner \
  > "${BUILD_ROOT}/patched-slotmap-owner.javap"
grep -E 'private volatile .*slotMap|ACC_PRIVATE, ACC_VOLATILE' \
  "${BUILD_ROOT}/patched-slotmap-owner.javap"
jar tf "${JAR}" | grep -Fx 'org/htmlunit/corejs/javascript/SlotMapOwner$ThreadedAccess.class'

sha256sum "${JAR}" | tee "${BUILD_ROOT}/artifact.sha256"
wc -c "${JAR}" | tee "${BUILD_ROOT}/artifact-size.txt"
echo "RESTORED_PINNED_API28_SAFE_RHINO=${ARTIFACT_VERSION}"
