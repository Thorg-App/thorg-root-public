# CLARIFIER - Public Context

## Feature: combined-logs-collection

### Requirements Clarification (RESOLVED)

#### 1. Log File Locations and Patterns
**Decision**: Scan ALL log directories with flexible pattern matching
- Pre-init logs: `$HOME/.thorg/not-under-scm/logs/<anyBasename>.<DATE>.log[.rotationSuffix]`
- Workspace logs: `$WORKSPACE/.thorg/tmp/logs/<anyBasename>.<DATE>.log[.rotationSuffix]`
- **Key**: Focus on the DATE portion, not the basename
- **Pattern**: `<anyBasename>.<YYYY_MM_DD>.log` with optional `.1`, `.2`, etc. rotation suffixes

#### 2. Date Range Filtering
- **Inclusive** on both start and end
- Timestamps matching exactly start or end time ARE included
- Example: Range `2025-11-14T10:00:00Z` to `2025-11-14T14:00:00Z` includes both boundary timestamps

#### 3. Output Format
- **KISS Approach**: Do NOT sort logs (avoid memory issues)
- **No metadata addition**: Preserve exact JSON structure from original logs
- Simply combine all matching log lines into single output file
- Post-processing/sorting can be done later during analysis

#### 4. File Basename Patterns
- **Any basename** followed by date pattern
- Don't hardcode specific basenames like `vsc_client`, `server_logs`
- Rotation suffixes: `.1`, `.2`, `.3`, etc.
- Focus on matching the date portion: `YYYY_MM_DD`

#### 5. Output Filename Format
- Pattern: `combined_logs_<startMillis>_<endMillis>.<UTC_DATE_COLLECTED>.log`
- `startMillis`: Start of requested range in milliseconds since epoch
- `endMillis`: End of requested range in milliseconds since epoch
- `UTC_DATE_COLLECTED`: Date when collection was performed in `YYYY_MM_DD` format
- Output location: `$HOME/.thorg/not-under-scm/combined_logs/`

#### 6. Error Handling Strategy
- **Partial success allowed**: Produce output with available logs even if some files are missing/unreadable
- **Error indication in filename**: Append `_HAD_ISSUES_COMBINING` to filename
- **Error details in file**: Append JSON object at end of file with error information
- Example error filename: `combined_logs_1234567890_1234567999_HAD_ISSUES_COMBINING.2025_11_14.log`

## Key Design Constraints

1. **Two separate classes** (per requirements):
   - File Finder: Identifies potential log files matching date range
   - File Processor: Reads and filters logs from identified files

2. **Configuration-based** for testing:
   - Accept log directories as configuration
   - Enables pre-creating test scenarios with different log layouts

3. **Memory-conscious**:
   - Process files one at a time
   - No cross-file sorting (KISS)

4. **UTC-based**:
   - All timestamps and dates in UTC
   - No local timezone conversions

## Status
✅ All clarifications resolved - Ready for DETAILED_PLANNING phase
