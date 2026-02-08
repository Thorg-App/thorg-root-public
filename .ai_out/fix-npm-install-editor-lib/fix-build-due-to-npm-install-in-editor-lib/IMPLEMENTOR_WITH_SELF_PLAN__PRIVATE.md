# Private Context: Fix build due to npm install in editor lib

## Plan

**Goal**: Add Gradle task to ensure `npm install` runs for `thorg-wysiwyg-editor-ts` before build.

**Steps**:
1. [x] Add `npmInstallEditorLib` Exec task in `build.gradle.kts` after `npmInstall`
2. [x] Set `mustRunAfter(npmInstall)` because editor lib has `file:` dependency on `asgard-core-shared-ts`
3. [x] Add `dependsOn(npmInstallEditorLib)` to `npmBuild`
4. [x] Add `dependsOn(npmInstallEditorLib)` to `prepareBuild`
5. [x] Update `prepareBuild` KDoc to reflect new step
6. [x] Verify task appears in `./gradlew tasks --all`
7. [x] Verify build group is intact with `./gradlew tasks --group build`

## Current State
All steps complete. Task verified in Gradle output.
