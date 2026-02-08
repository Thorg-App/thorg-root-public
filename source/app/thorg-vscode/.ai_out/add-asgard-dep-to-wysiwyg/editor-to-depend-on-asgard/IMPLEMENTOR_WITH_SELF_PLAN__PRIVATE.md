# PRIVATE: Add asgard dependency to wysiwyg

## Status: COMPLETE

## Plan (all steps done)
- [x] Add `@asgard/core-shared` to wysiwyg package.json with `file:` protocol
- [x] Add asgard project reference to wysiwyg tsconfig.json
- [x] Run npm install to create the symlink
- [x] Verify smart build (delete asgard dist/, rebuild from wysiwyg)
- [x] Verify root compile.sh still passes
- [x] Write PUBLIC/PRIVATE output files

## Files Modified
- `ui-libs/thorg-wysiwyg-editor-ts/package.json` - added dependency
- `ui-libs/thorg-wysiwyg-editor-ts/tsconfig.json` - added project reference

## Decisions
- Used `file:` protocol instead of workspace `*` because wysiwyg is not in npm workspaces
- Placed asgard reference first in tsconfig references array to make build order explicit
- Relative path `../../asgard-core-shared-ts` verified correct from `ui-libs/thorg-wysiwyg-editor-ts/`
