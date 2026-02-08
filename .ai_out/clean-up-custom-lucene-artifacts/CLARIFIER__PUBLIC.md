# Clean Up Custom Lucene Build Artifacts - Clarification Summary

## Context

The project has successfully upgraded from custom Lucene 7.3.0 build to official Apache Lucene 9.12.3. The upgrade is complete and working (commits 9ba9f62f0, 87f2501d8, 41ee92ff3), but cleanup of the old custom build infrastructure is still needed.

## Current State

### Artifacts Still Present:
- **Git submodule**: `submodules/lucene` (branch: `7.3.0_for_thorg_android_friendly`)
- **Build script**: `_build_lucene_and_publish_to_local_if_not_there.sh`
- **References**: Multiple shell scripts still call the custom Lucene build script
- **Documentation**: Several docs reference the custom build and upgrade process

### Dependencies Now Using:
- Official Apache Lucene 9.12.3 from Maven Central
- No longer requires custom build process

## Questions Requiring Human Clarification

These questions have been output to the user for resolution before planning can proceed.

## Identified Cleanup Scope

See CLARIFIER__PRIVATE.md for detailed file-by-file analysis.
