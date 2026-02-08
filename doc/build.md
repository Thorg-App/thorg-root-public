## Building with dependencies
Each project in this repo (including both gradle and npm libraries, apps) includes a
`build.sh` file. This file is expected to build both the project and all of its dependencies.

A build.sh file will likely call `build.sh` files of its dependencies. For example, executing `build.sh` from
`ThorgReactNativeApp` will execute `build.sh` files from (at the time of writing) four dependencies deep:

```shell
- ThorgReactNativeApp/build.sh
---> thorgReactNativeModule/build.sh
-----> kotlin-mp/build.sh
-------> lucene/build.sh
```

Also, to note while the `build.sh` are configured to build the dependencies. Not all build.sh are configured to rebuild the dependencies if the dependencies are already there. For example `thorg-server` will rebuild/release kotlin-mp only if the user wants to (asking the user for an answer). And kotlin-mp will only rebuild lucene if the lucene is not already in the local maven repo.

As mentioned above we use local maven repo which is typically located at "$HOME/.m2/repository" to share the dependencies between the projects.

## Build configs

We may want to apply configuration flags to some or all of these builds.
For example, we may want to disable unit tests for all builds, or clean some/all build folders.

Because we use multiple build systems (gradle, maven, npm), each needs to handle such configs independently, and so
each `build.sh` needs to be aware of configs set at the top level.

To avoid flag drilling, i.e. passing repetitive flags down through an arbitrary number of dependencies, we can use
global config variables with intuitive aliases. See `shell/env/modules/build_config.sh for a list.
These may be set at the time of running any build script,
which will be visible to dependency build scripts without explicitly passing arguments.

### Setting configs
Using the aliases in `shell/env/modules/build_config.sh`, set flags before or inline with any build script call.

Example:
```shell
asgard.build.config.test_enable; ./build.sh
```

```shell
asgard.build.config.test_disable; ./build.sh
```

These flags will be set for the lifetime of the shell session unless explicitly unset.

### Consuming configs
Scripts wishing to honor these configs should check the set value (if any) of the corresponding variables
in the session using the functions exported in `shell/env/modules/build_config.sh`.

For example (from `source/libraries/kotlin-mp/gradle_with_config.sh`:
```shell
_gradle_with_global_config() {
  COMMAND="./gradlew ${*}"
  # add `-x jvmTest` to exclude tests if tests should be skipped, else run as normal.
  # See $THORG_ROOT/shell/env/modules/build_config.sh
  asgard.build.should_skip_tests && COMMAND="$COMMAND -x jvmTest"
  echo.green "Running $COMMAND"
  eval "$COMMAND"
}

_main() {
  _gradle_with_global_config "$@"
}

_main "$@"
```

### Adding configs
To add a new config, add aliases to `shell/env/modules/build_config.sh` to set the desired flag, and an accompanying check
function which other scripts may use to check the value of the flag. Add a comment in `shell/env/modules/build_config.sh`
explaining expected behavior.
