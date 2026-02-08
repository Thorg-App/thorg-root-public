# CLARIFIER Private Context

## Analysis Summary

The project has successfully upgraded from custom Lucene 7.3.0 to official Apache Lucene 9.12.3 (completed in commits 9ba9f62f0, 87f2501d8, 41ee92ff3).

### Current Situation

1. **Git Submodule Status**: The lucene submodule still exists at `submodules/lucene` on branch `7.3.0_for_thorg_android_friendly`
   - Entry in `.gitmodules`: `url = git@gitlab.com:vintrin/lucene.git`
   - Physical directory exists with custom Lucene 7.3.0 build files

2. **Shell Scripts Still Referencing Lucene Build**:
   - `./source/libraries/kotlin-mp/build.sh` - Line 6: calls `_build_lucene_and_publish_to_local_if_not_there.sh`
   - `./source/libraries/kotlin-mp/nuclear_clean_build.sh` - Line 43: calls `_build_lucene_and_publish_to_local_if_not_there.sh`
   - `./source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh` - Entire file dedicated to building custom Lucene
   - `./shell/env/modules/thorg_dev.sh` - Lines 49-51: Pattern includes "lucene" for Maven cache clearing

3. **Dependencies Now Use Official Lucene 9.12.3**:
   - `gradle/libs.versions.toml` line 45: `lucene = "9.12.3"`
   - Build files reference official Apache Lucene artifacts

### Key Ambiguities Requiring Clarification

1. **Maven Cache Clearing**: The `thorg_dev.sh` script includes "lucene" in the patterns for clearing local Maven cache. Should this be:
   - Kept (to clear both old custom 7.3.0 AND new official 9.12.3 artifacts)?
   - Removed (only clear thorg/asgard artifacts)?
   - Modified to only target custom Lucene 7.3.0 artifacts?

2. **Documentation Files**: Several documentation files reference the custom Lucene build and upgrade process:
   - `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.lucene-9-upgrade-plan.md`
   - `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.md`
   - `.ai_out/lucene-upgrade-to-10.3.1/` directory (contains completed upgrade documentation)

   Should these be:
   - Kept as historical reference?
   - Updated to reflect completion?
   - Archived/moved to different location?
   - Deleted?

3. **Test Data Submodule**: File `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md` references the old version. Should this be handled?

4. **Java Version Script**: `shell/scripts/_verify_and_set_java_env_variables.sh` may have Java 8 checks for Lucene 7.3.0 building. Should these be reviewed/removed?

5. **Build Script Verification**: After removing `_build_lucene_and_publish_to_local_if_not_there.sh`, should we:
   - Add a verification step to ensure official Lucene 9.12.3 is available?
   - Just remove the call entirely (rely on Gradle to fetch from Maven Central)?

## Files Identified for Cleanup

### Definite Removal:
1. `./source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh` - Custom build script
2. Lucene submodule entry in `.gitmodules`
3. `./submodules/lucene/` directory

### Requires Human Decision:
1. References in other shell scripts (lines to remove)
2. Documentation files handling
3. Maven cache clearing pattern
4. Java version verification logic
