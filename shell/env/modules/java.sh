# If you modify this make sure to align with versions.jvm in
# $THORG_KOTLIN_MP_ROOT/gradle/libs.versions.toml
export THORG_DEFAULT_JAVA_VERSION=21

# Verifies that 'java' and $JAVA_HOME/bin/java both point to the desired Java version.
# Usage: java.verify_version_is <expected_version>
# Example: java.verify_version_is 21
#
# Throws if:
#   - JAVA_HOME is not set
#   - java command is not found
#   - $JAVA_HOME/bin/java doesn't exist
#   - Either java version doesn't match expected version
java.verify_version_is() {
    local expected_version="${1:?expected_version}"

    if [[ -z "$expected_version" ]]; then
        throw "Expected Java version not provided. Usage: java.verify_version_is <version>"
    fi

    # Check JAVA_HOME is set
    if [[ -z "$JAVA_HOME" ]]; then
        throw "JAVA_HOME is not set"
    fi

    # Check java command exists
    if ! command -v java &>/dev/null; then
        throw "'java' command not found in PATH"
    fi

    # Check $JAVA_HOME/bin/java exists
    if [[ ! -x "$JAVA_HOME/bin/java" ]]; then
        throw "$JAVA_HOME/bin/java does not exist or is not executable"
    fi

    # Extract version from 'java' in PATH
    # Filters for line containing 'version', then extracts major version number
    local path_java_version
    path_java_version=$(java -version 2>&1 | grep -i 'version' | head -1 | sed -E 's/.*version "([0-9]+).*/\1/')

    # Extract version from $JAVA_HOME/bin/java
    local home_java_version
    home_java_version=$("$JAVA_HOME/bin/java" -version 2>&1 | grep -i 'version' | head -1 | sed -E 's/.*version "([0-9]+).*/\1/')

    # Verify PATH java version
    if [[ "$path_java_version" != "$expected_version" ]]; then
        throw "'java' in PATH is version $path_java_version, expected $expected_version"
    fi

    # Verify JAVA_HOME java version
    if [[ "$home_java_version" != "$expected_version" ]]; then
        throw "\$JAVA_HOME/bin/java is version $home_java_version, expected $expected_version"
    fi
}
export -f java.verify_version_is