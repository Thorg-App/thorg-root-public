---
spec: "com.thorg.server.MicronautAsgardDescribeSpecSanityIntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- MicronautAsgardDescribeSpec sanity checks
  - GIVEN the spec has started up
    - [PASS] THEN appRuntime should be available
    - [PASS] THEN applicationContext should be available
    - [PASS] THEN embeddedServer should be started
    - [PASS] THEN httpClient should be available
    - [PASS] THEN micronautTestWorkspace should be available
    - [PASS] THEN outFactory should be available from AsgardDescribeSpec
    - [PASS] THEN thorgKernel should be available
  - WHEN making HTTP requests
    - [PASS] THEN can call the ping endpoint
  - WHEN using logging from AsgardDescribeSpec
    - [PASS] THEN can log using outFactory
  - WHEN using test workspace
    - [PASS] THEN copied test data should be available
