# Public Context: Fix build due to npm install in editor lib

## What was done

Added a new Gradle `Exec` task `npmInstallEditorLib` that runs `npm install` in `libs/ui/thorg-wysiwyg-editor-ts/`. This library is not part of the npm workspaces, so the root `npm install` does not install its dependencies. After a clean build, this caused a missing module error (`eslint-plugin-react-hooks`).

## Changes

**File**: `source/app/thorg-vscode/build.gradle.kts`

- Added `npmInstallEditorLib` task (runs `npm install` in editor lib directory)
- Set `mustRunAfter(npmInstall)` to ensure root install runs first (editor lib has `file:` dependency)
- Wired as dependency of `npmBuild` via `dependsOn`
- Wired as dependency of `prepareBuild` via `dependsOn`
- Updated `prepareBuild` KDoc to include new step

## Decisions

- Used `mustRunAfter` (not `dependsOn`) for ordering relative to `npmInstall` to match the existing pattern in the file.
- Placed the new task definition immediately after `npmInstall` for logical grouping.
