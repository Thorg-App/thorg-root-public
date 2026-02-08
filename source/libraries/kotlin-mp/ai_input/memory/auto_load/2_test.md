
### Testing

#### Turning on console out from tests (println to work)

```bash
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
```

#### Output to tmp file from test (to keep debug output more focused than println)

```kt
val file = com.asgard.core.file.file("./.tmp/<name-tmp-file>")

file.appendText("text to append")
```

#### Finding log output of last failed test

When test fails all the output from `Out` that was accumulated will be dumped:

1) To unique file (see failed test output) AND 2) to cached location at
   `$PWD/.out/tmp/last_dumped_out_lines_from_test.jsonl`.

#### Running Tests

Run all unit tests:

```bash
# Output of tests is quite verbose so pipe it to a file instead of console
# 
# [eai2_capture_out] will redirect STDOUT/STDERR to files
eai2_capture_out ./gradlew jvmTest
```

Run a single test class:

```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="<fullClassName>"

# Example:
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.shallowParse.impl.NoteNameUtilTest"
```

Note: `singleJvmTestAuto` automatically finds which module contains the test class, so you don't need to specify
`<libName>:`.

### Integration Tests

Enable integration tests by setting environment variables:

```bash
export ASGARD_RUN_INTEG_TESTS=true
export ASGARD_RUN_LOAD_INTEG_TESTS=true
export ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS=true

./gradlew jvmTest
```

