## Goal

To be able to regenerate shell wrappers for Main functions in `./shellWrapped` directory on each build.

## High level Approach

Create a bash function wrappers around the calls to `java -cp "${THORG_DEV_CLI_UBER_JAR:?}"`. These bash wrappers will be
sourced from `.bashrc` file.

## Implementation

### Which files to wrap in shell function

Files to wrap in shell will need to meet 2 conditions:

- It should live somewhere under the `./src/main/kotlin/com/thorg/devCli/shellWrapped` directory (does not have to be
  directly under this directory, but needs to be a descendant of this directory)
- The file should be named `*Main.kt`

### Naming on how to wrap.

The wrapper shell function will be named as follows:

- Prefix `thorg_dev.`
- If subdirectory is present
    - THEN: Prefix subdirectory name (snake case subdirectory name)
        - Example `shellWrapped/dogAndPony/circus/HiShowMain.kt` would become: `thorg_dev.dog_and_pony.circus.hi_show.kt`
    - ELSE: No prefix
- Remove the `Main.kt` suffix
- Convert name of file from PascalCase/camelCase to snake_case.
    - If there is an acronym (multiple capital letters in a row) then lowercase them.
        - Example SendUDP should become `send_udp`
- Suffix `.kt`

Example:

- `./src/main/kotlin/com/thorg/devCli/shellWrapped/HiThorgMain.kt` should become shell function name: `thorg_dev.hi_thorg.kt`
- `./src/main/kotlin/com/thorg/devCli/shellWrapped/dogAndPony/circus/HiShowMain.kt` should become shell function name:
  `thorg_dev.dog_and_pony.circus.hi_show.kt`

### Wrapping

The wrapped bash functions should use `_thorg_dev.kotlin_wrapper_run` that will handle the actual call to jar file.

Example `./src/main/kotlin/com/thorg/devCli/shellWrapped/HiThorgMain.kt` should become:

```bash
thorg_dev.hi_thorg.kt() {
  _thorg_dev.kotlin_wrapper_run com.thorg.devCli.shellWrapped.HiThorgMainKt "$@"
}
export -f thorg_dev.hi_thorg.kt
```

#### The wrapped

The wrappers file with bash functions like `thorg_dev.hi_thorg.kt` will be placed in
`./to_source/wrappers.sh`

### _thorg_dev.kotlin_wrapper_run

This function will be placed in `./to_source/runner.sh`

```bash
_thorg_dev.kotlin_wrapper_run(){
  # Check that THORG_ROOT is set 'throw' otherwise
  # Check that THORG_DEV_CLI_UBER_JAR is set 'throw' otherwise
  # - If the JAR (`$THORG_DEV_CLI_UBER_JAR`) does not exist it will responsible for running the build command to create the jar. 
  # - It will be responsible for calling the actual call to the jar file. Using  `$THORG_DEV_CLI_UBER_JAR`
}
```

#### How to build:

- Go to `${THORG_KOTLIN_JVM_ROOT:?}/thorgDevCli`
- Run `./gradlew build`.

### Path resolution

We want to be able to call our functions from anywhere in the system.

Hence, we will want to use environment variables within the wrappers.

Here are the environment variables that will be present:

Note: if the following environment variables are not set you can set them in your shell to allow for testing, below you will
find valid values that would work for setting the variables.

#### THORG_ROOT

This is the root of our mono repo. This can be used to navigate to the code base to rebuild.

```bash
export THORG_ROOT=/usr/local/workplace/thorg-root
```

#### Path of thorgDevCli

Path of 'thorgDevCli' code can be resolved as follows:

```bash
${THORG_KOTLIN_JVM_ROOT:?}/thorgDevCli
```

#### THORG_DEV_CLI_UBER_JAR

`THORG_DEV_CLI_UBER_JAR` which will point to the full path of:

```txt
thorgDevCli-1.0.0-uberJar.jar
``` 

```bash
export THORG_DEV_CLI_UBER_JAR=/usr/local/workplace/thorg-root/source/libraries/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar
```

We should use this `THORG_DEV_CLI_UBER_JAR` env variable when we are creating wrappers as follows

```bash
java -cp "${THORG_DEV_CLI_UBER_JAR:?}" com.thorg.devCli.shellWrapped.HiThorgMainKt "$@"
```

