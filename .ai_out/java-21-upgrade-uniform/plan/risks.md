# Risks & Mitigations

## Risk Assessment Overview

| Category | Risk Level | Likelihood | Impact | Mitigation Priority |
|----------|-----------|------------|---------|---------------------|
| Compatibility | LOW | Low | Medium | MEDIUM |
| Build System | LOW | Low | High | HIGH |
| Environment | MEDIUM | Medium | Medium | HIGH |
| Testing | LOW | Low | Low | LOW |
| Deployment | MEDIUM | Medium | High | HIGH |

---

## Technical Risks

### 1. Library Compatibility Issues

**Risk**: Dependencies may not be fully compatible with Java 21.

**Likelihood**: LOW
- Kotlin 2.1.20: ✅ Supports Java 21
- Gradle 8.12: ✅ Supports Java 21
- Micronaut 4.9.3: ✅ Supports Java 21
- Lucene 9.12.3: ✅ Supports Java 11+, works with Java 21

**Impact**: Medium
- Could cause runtime errors
- May require dependency upgrades

**Mitigation**:
1. **Pre-verify** all major dependencies support Java 21
2. **Test thoroughly** before merging
3. **Keep Java 17** available for rollback
4. **Check** Kotlin, Gradle, Micronaut, Lucene release notes for Java 21 compatibility

**Verification**:
```bash
# Check Kotlin compatibility
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew dependencies --configuration runtimeClasspath | grep -i kotlin

# Check Micronaut compatibility
./gradlew :thorgServer:dependencies | grep -i micronaut
```

---

### 2. JVM Internal API Changes

**Risk**: Java 21 may have changed internal APIs used by dependencies.

**Likelihood**: LOW
- Java 21 maintains backward compatibility
- LTS release means stable APIs

**Impact**: Medium
- Could break reflection-heavy code
- May affect Micronaut annotation processing

**Mitigation**:
1. **Run full test suite** before merging
2. **Test Micronaut** endpoints explicitly
3. **Check for deprecation warnings** during build
4. **Monitor JVM logs** for illegal access warnings

**Red Flags to Watch**:
```
WARNING: Illegal reflective access
WARNING: An illegal reflective access operation has occurred
```

**If found**:
```bash
# Add JVM flags to open required modules
--add-opens java.base/java.lang=ALL-UNNAMED
```

---

### 3. Bytecode Compatibility

**Risk**: Java 21 bytecode (version 65) may not be compatible with older JVMs.

**Likelihood**: LOW (Not a concern for our use case)
- Thorg Server is bundled with each VSCode extension release
- No need to support older JVMs in production

**Impact**: Low
- Only affects deployment to environments without Java 21

**Mitigation**:
1. **Document** Java 21 requirement clearly
2. **Bundle Java 21** with distributions (if needed)
3. **Check** VSCode extension already requires Java 21 (✅ Already done)

**Non-issue for Thorg**: Extension downloads and installs Java 21 automatically.

---

### 4. Gradle Build Issues

**Risk**: Gradle may not pick up Java 21 correctly.

**Likelihood**: LOW
- Gradle 8.12 has excellent Java 21 support

**Impact**: High
- Builds would fail
- CI/CD pipeline breaks

**Mitigation**:
1. **Test locally first** before pushing
2. **Verify toolchain** selection:
   ```bash
   ./gradlew -q javaToolchains
   ```
3. **Stop Gradle daemons** before first Java 21 build:
   ```bash
   ./gradlew --stop
   ```
4. **Use `--no-daemon`** for first build if issues occur

**Known Issue**: Gradle daemon started with Java 17 can't be used for Java 21 builds.

**Solution**: Stop all daemons before switching:
```bash
./gradlew --stop
./gradlew buildLibs --no-daemon  # First build
./gradlew buildLibs               # Subsequent builds OK
```

---

## Environment Risks

### 5. Jenkins Mac Environment

**Risk**: Java 21 not installed on Jenkins Mac machine.

**Likelihood**: MEDIUM
- Needs manual installation via Homebrew

**Impact**: High
- Jenkins builds fail completely
- Blocks all CI/CD

**Mitigation**:
1. **Pre-install Java 21** on Jenkins machine:
   ```bash
   brew install --cask temurin@21
   ```
2. **Verify installation** before merging:
   ```bash
   /Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home/bin/java -version
   ```
3. **Set JAVA_21_HOME** in Jenkins environment
4. **Test Jenkins build** with Java 21 before merging to master

**Rollback**: Easy - just change `JAVA_HOME` back to `JAVA_17_HOME` in `_jenkins_env_source.sh`.

---

### 6. Developer Environment Setup

**Risk**: Developers may not have Java 21 installed.

**Likelihood**: MEDIUM
- New requirement, may catch developers off guard

**Impact**: Medium
- Developers can't build locally
- Slows down development

**Mitigation**:
1. **Communicate early** about Java 21 requirement
2. **Provide installation instructions** in PR description
3. **Update onboarding docs** before merge
4. **Keep Java 17** environment available during transition
5. **Announce in team channel**:
   ```
   Heads up: We're upgrading to Java 21. Please install:
   Mac: brew install --cask temurin@21
   Linux: See [installation guide]
   ```

**Installation Guide**:
```markdown
## Install Java 21

### Mac
brew install --cask temurin@21
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME

### Linux (Ubuntu/Debian)
# Add Adoptium repository
wget -O - https://packages.adoptium.net/artifactory/api/gpg/key/public | sudo apt-key add -
echo "deb https://packages.adoptium.net/artifactory/deb $(lsb_release -sc) main" | sudo tee /etc/apt/sources.list.d/adoptium.list
sudo apt update
sudo apt install temurin-21-jdk

export JAVA_21_HOME=/usr/lib/jvm/temurin-21-jdk-amd64
export JAVA_HOME=$JAVA_21_HOME
```

---

### 7. Docker Environment Mismatch

**Risk**: Docker container might not use Java 21 by default.

**Likelihood**: LOW
- Java 21 already installed in Docker image

**Impact**: Medium
- Builds inside Docker use wrong Java version
- Confusion about environment consistency

**Mitigation**:
1. **Verify Docker has Java 21**:
   ```bash
   docker run -it thorg-dev:latest java -version
   ```
2. **Update docker-entrypoint.sh** to set `JAVA_HOME=/usr/lib/jvm/temurin-21-jdk-amd64`
3. **Rebuild Docker image** after changes
4. **Test builds inside Docker** before merging

**Current Status**: ✅ Docker Dockerfile already installs Java 21 (line 12).

---

## Testing Risks

### 8. Test Failures Due to JVM Behavior Changes

**Risk**: Tests may fail due to subtle JVM behavior changes in Java 21.

**Likelihood**: LOW
- Java 21 maintains backward compatibility
- LTS release is well-tested

**Impact**: Medium
- Tests fail unexpectedly
- May indicate real bugs

**Mitigation**:
1. **Run full test suite** with Java 21 before merging
2. **Compare results** with Java 17 baseline
3. **Investigate any new failures** carefully
4. **Don't ignore test failures** - they may reveal issues

**If tests fail**:
```bash
# Compare with Java 17
export JAVA_HOME=$JAVA_17_HOME
./gradlew cleanTest singleJvmTestAuto -PtestClass="FailingTest"

# Switch to Java 21
export JAVA_HOME=$JAVA_21_HOME
./gradlew cleanTest singleJvmTestAuto -PtestClass="FailingTest" --info

# Look for differences in behavior
```

---

### 9. Integration Test Timing Issues

**Risk**: Java 21 may have different GC or threading characteristics.

**Likelihood**: LOW
- Unlikely to affect correctness
- May affect timing-sensitive tests

**Impact**: Low
- Flaky tests may appear
- Performance characteristics may change

**Mitigation**:
1. **Follow "no blind delays" policy** (already in place)
2. **Use proper synchronization** primitives
3. **Monitor for flaky tests** after migration
4. **Don't use timing-based assertions** in tests

**Note**: Thorg already has good test practices (see `dont_use_blind_delays.md`).

---

## Deployment Risks

### 10. VSCode Extension Compatibility

**Risk**: VSCode extension may have issues with Java 21.

**Likelihood**: LOW
- Extension already requires Java 21 (MIN_JAVA_VERSION = 21)
- Java downloader already supports Java 21

**Impact**: Low
- Extension already handles Java 21

**Mitigation**:
1. **Verify** `ThorgCoreConstants.ts` has `MIN_JAVA_VERSION = 21` ✅
2. **Test** extension startup with Java 21
3. **Verify** Java version check works correctly

**Current Status**: ✅ Already done in previous work (`.ai_out/update-min-java-version-21/APPROVAL.md`).

---

### 11. Jenkins Pipeline Breakage

**Risk**: Jenkins pipeline may fail after Java 21 changes.

**Likelihood**: MEDIUM
- Requires environment setup on Jenkins machine
- Multiple scripts need coordination

**Impact**: High
- Blocks all automated builds
- Team productivity affected

**Mitigation**:
1. **Test Jenkins scripts locally first**:
   ```bash
   source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh
   ${THORG_ROOT}/source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh
   ```
2. **Have rollback plan ready** (single git revert)
3. **Coordinate with Jenkins admin** for Java 21 installation
4. **Test on Jenkins machine** before merging to master

**Rollback Steps**:
```bash
# Quick rollback if Jenkins breaks
git revert <commit-sha>
git push origin master

# On Jenkins machine
export JAVA_HOME=$JAVA_17_HOME
# Builds will work again
```

---

## Coordination Risks

### 12. Team Coordination

**Risk**: Team members may not be aware of Java 21 requirement.

**Likelihood**: MEDIUM
- Communication gap

**Impact**: Medium
- Developers can't build
- Confusion and questions

**Mitigation**:
1. **Announce in PR** with clear instructions
2. **Post in team chat** before merge
3. **Update README** with Java 21 requirement
4. **Provide installation guide**
5. **Offer help** for setup issues

**Sample Announcement**:
```
📢 Java 21 Upgrade Coming

We're upgrading to Java 21 this week. Action required:

1. Install Java 21:
   - Mac: brew install --cask temurin@21
   - Linux: [see guide]

2. Set environment:
   export JAVA_21_HOME=/path/to/temurin-21.jdk/Contents/Home
   export JAVA_HOME=$JAVA_21_HOME

3. After merge, pull and rebuild:
   git pull origin master
   cd source/libraries/kotlin-mp
   ./gradlew clean buildLibs

Need help? Check .ai_out/java-21-upgrade-uniform/ or ask in #dev
```

---

### 13. Documentation Lag

**Risk**: Documentation not updated in sync with code changes.

**Likelihood**: LOW
- Part of migration plan

**Impact**: Low
- New developers may get confused

**Mitigation**:
1. **Update docs in same PR** as code changes
2. **Include docs in migration checklist**
3. **Review docs as part of PR review**
4. **Test docs accuracy** (follow them as new developer would)

---

## Edge Cases & Gotchas

### 14. Gradle Daemon Caching

**Problem**: Gradle daemon started with Java 17 won't work with Java 21 builds.

**Solution**:
```bash
# Always stop daemon when switching Java versions
./gradlew --stop
```

**Include in migration docs**: "Run `./gradlew --stop` before first Java 21 build."

---

### 15. IDE Integration (IntelliJ IDEA)

**Problem**: IntelliJ may continue using Java 17 even after system Java is updated.

**Solution**:
1. **Set Project SDK** to Java 21 in IntelliJ
2. **Set Gradle JVM** to Java 21 in Settings → Gradle
3. **Invalidate caches** and restart IntelliJ

**Include in docs**: "IntelliJ users: Update Project SDK and Gradle JVM to Java 21."

---

### 16. Mixed Java Versions in PATH

**Problem**: Multiple Java versions in PATH can cause confusion.

**Solution**:
```bash
# Ensure JAVA_HOME/bin is first in PATH
export PATH=$JAVA_HOME/bin:$PATH

# Verify
which java
java -version
```

---

## Mitigation Summary

### High Priority Mitigations

1. ✅ **Pre-verify dependencies** support Java 21
2. ✅ **Install Java 21 on Jenkins** before merge
3. ✅ **Run full test suite** before merge
4. ✅ **Test Jenkins pipeline** locally
5. ✅ **Prepare rollback plan** (git revert)
6. ✅ **Communicate to team** before merge
7. ✅ **Update documentation** in same PR

### Medium Priority Mitigations

8. ✅ **Stop Gradle daemons** before first build
9. ✅ **Test Docker container** after changes
10. ✅ **Monitor for flaky tests** post-merge
11. ✅ **Provide installation guide** for developers

### Low Priority Mitigations

12. Monitor JVM warnings in logs
13. Check for reflection/access warnings
14. Watch build time changes

---

## Risk Acceptance

### Acceptable Risks

These risks are acceptable given the benefits:

1. **Short-term developer setup time** - One-time cost
2. **Minor documentation lag** - Easy to fix
3. **Potential IDE configuration** - Standard process

### Non-Acceptable Risks

These must be mitigated before merge:

1. ❌ Jenkins builds failing
2. ❌ Test suite regressions
3. ❌ Runtime errors in production

---

## Rollback Criteria

Rollback if any of these occur:

1. **More than 3 test failures** that passed with Java 17
2. **Jenkins builds fail** after Java 21 merge
3. **Critical runtime errors** in production
4. **Build time increases by >20%**
5. **Widespread developer environment issues** (>50% of team)

**Rollback is easy**: Single `git revert` command.

---

## Overall Risk Assessment

**Total Risk Level**: **LOW to MEDIUM**

**Justification**:
- Java 21 is LTS, well-tested
- All dependencies support Java 21
- VSCode extension already requires Java 21
- Docker already has Java 21
- Changes are reversible
- Good test coverage

**Recommendation**: **PROCEED** with migration following this plan.

---

## Post-Migration Monitoring

### Week 1: Close Monitoring
- Watch Jenkins builds daily
- Monitor for test failures
- Track build times
- Collect developer feedback

### Week 2-4: Normal Monitoring
- Check Jenkins builds
- Address any Java 21 specific issues
- Update docs based on feedback

### Month 2+: Stable
- Java 21 is the new normal
- Consider Lucene 10.x upgrade (future work)
- Remove Java 17 from some environments (optional)

---

## Success Indicators

Migration successful if:
- ✅ All tests pass for 1 week
- ✅ Jenkins builds stable for 1 week
- ✅ No Java 21 specific bugs reported
- ✅ Team adapted to Java 21
- ✅ Build times stable or improved
- ✅ Ready to upgrade Lucene to 10.x (future)
