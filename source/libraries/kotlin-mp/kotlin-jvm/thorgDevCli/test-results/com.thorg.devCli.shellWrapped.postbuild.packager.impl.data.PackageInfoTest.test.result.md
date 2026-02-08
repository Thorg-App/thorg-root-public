---
spec: "com.thorg.devCli.shellWrapped.postbuild.packager.impl.data.PackageInfoTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- PackageInfoTest
  - getParsedVersion
    - handles invalid version components
      - [PASS] throws exception for invalid major version
      - [PASS] throws exception for invalid minor version
      - [PASS] throws exception for invalid patch version
    - [PASS] parses standard semver versions correctly
    - [PASS] parses versions with build metadata correctly
    - [PASS] throws exception for version with fewer than 3 components
