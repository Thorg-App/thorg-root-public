---
spec: "com.thorg.server.setup.startup.factory.nonMicronaut.ArgsParserTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- ArgsParser with JSON configuration
  - [PASS] WHEN both config-json and config-file are specified THEN throw
  - [PASS] WHEN config-file contains invalid JSON THEN throw
  - [PASS] WHEN config-file does not exist THEN throw
  - [PASS] WHEN config-file is provided with valid configuration THEN parse it
  - [PASS] WHEN config-json is invalid JSON THEN throw
  - [PASS] WHEN config-json is provided with valid config THEN parse it.
  - [PASS] WHEN config-json uses default values THEN parse with defaults
  - [PASS] WHEN neither config option is specified THEN throw
  - [PASS] WHEN workspace does not exist THEN throw
