# Visit History Documentation Update Summary

## Overview
Updated thorg documentation notes to reflect the visit history code changes from commit `4158c0a94`.

## Key Changes Made

### 1. External Notes (Primary Focus)

#### `t.ext.feature.visit-history.file.content-format.md`
**Status: Updated**

Changes:
- Updated format from individual events (`F:<timestamp>` / `U:<timestamp>`) to VisitPair format (`<focusTimestampMillis>:<durationOfVisitMillis>`)
- Updated examples to show new format
- Updated documentation to explain that each line represents a complete visit
- Updated future-proof parsing guidance for the new format

#### `t.ext.feature.visit-history.file.location.md`
**Status: Updated**

Changes:
- Changed directory from `v/` to `vh/` (visit history)
- Updated explanation from "v/ - Folder stands for visit" to "vh/ - Folder stands for visit history"
- Minor wording adjustment: "events" to "visits"

### 2. Internal Notes (Secondary)

#### `t.int.vsc.feature.visit-history._.recovery-after-SIGKILL.md`
**Status: Deprecated**

Changes:
- Added deprecation notice at the top explaining the scenario is no longer applicable
- Removed the `recovery` anchor point (no longer in code)
- Retained `consumption_of_events_is_disabled_at_start` anchor point (still referenced)
- Kept historical context for reference
- Added note that delayed consumption pattern is still relevant

#### `t.int.vsc.feature.visit-history.reading-events.md`
**Status: Updated**

Changes:
- Updated description to reference VisitPair format
- Simplified functional requirements (removed "open FOCUS window" references)
- Updated algorithm description to read last VisitPair instead of "first FOCUS event from end"

### 3. Notes Not Requiring Changes

The following notes were reviewed but did not need updates:
- `t.int.vsc.feature.visit-history.File.md` - Transcludes updated notes, no direct changes needed
- `t.int.vsc.feature.visit-history.File.modification.md` - Generic write semantics, still valid
- `t.int.kotlin.libs.our.mp.thorg.Core.class.visit-history.VisitHistoryFile.md` - Transcludes external file note
- `t.int.vsc.feature.visit-history.why-individual-events-and-not-time-aggregation.md` - Conceptual (still valid)
- `t.int.vsc.feature.visit-history.auto-unfocus.due-to-idle.md` - Describes behavior, not format
- Archive notes (`t.int.vsc.feature.visit-history.archive.*`) - Historical records, kept as-is

## Files Modified

| File | Path |
|------|------|
| Content format | `/usr/local/workplace/mirror/thorg-root-mirror-3/dendron_notes/thorg-vault/t.ext.feature.visit-history.file.content-format.md` |
| File location | `/usr/local/workplace/mirror/thorg-root-mirror-3/dendron_notes/thorg-vault/t.ext.feature.visit-history.file.location.md` |
| Recovery SIGKILL | `/usr/local/workplace/mirror/thorg-root-mirror-3/dendron_notes/thorg-vault/t.int.vsc.feature.visit-history._.recovery-after-SIGKILL.md` |
| Reading events | `/usr/local/workplace/mirror/thorg-root-mirror-3/dendron_notes/thorg-vault/t.int.vsc.feature.visit-history.reading-events.md` |

## Code Alignment

The documentation now aligns with:
- `VisitPair.kt` - Data class for completed visits
- `VisitHistoryFileLocator.kt` - Uses `vh/` directory path
- New VisitPair serialization format: `<focusTimestampMillis>:<durationOfVisitMillis>`
