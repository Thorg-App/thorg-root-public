# PLANNER: Private Planning Notes

## Planning Session: 2025-11-15

## Research Conducted

### Existing Codebase Patterns

**Logging Infrastructure**:
- ✅ Reviewed WinstonDailyRotatingFileSinkImpl.ts - Confirmed log file naming pattern
- ✅ Pattern: `<basename>.<YYYY_MM_DD>.log[.rotationSuffix]`
- ✅ Example: `app.2025_10_14.log`, `app.2025_10_14.log.1`
- ✅ Uses Winston with DailyRotateFile transport
- ✅ ISO8601 timestamps in JSON format

**File Infrastructure**:
- ✅ Reviewed Directory, FilePath, AsgardFile classes
- ✅ Uses branded FilePath type
- ✅ Standard patterns: mkdirs(), resolve(), readText(), appendLine()
- ✅ No built-in streaming line reading (need to use Node.js readline)

**Error Handling**:
- ✅ Reviewed FileError - extends ThorgBaseError
- ✅ Pattern: Include filePath in error, use Val for structured data
- ✅ Set prototype explicitly for instanceof checks

**Testing Patterns**:
- ✅ Reviewed JsonFile.integtest.ts - Standard structure
- ✅ Uses vitest with GIVEN/WHEN/THEN
- ✅ Tmp directories with unique names (timestamp + random)
- ✅ beforeAll/afterAll for cleanup
- ✅ Integration tests use real fs, unit tests mock

## Design Alternatives Considered

### Alternative 1: Single Class
**Considered**: One class doing both finding and processing
**Rejected**: Violates SRP, harder to test, less flexible

### Alternative 2: Sorted Output
**Considered**: Sort all log entries by timestamp
**Rejected**: 
- PARETO violation (complex solution for marginal benefit)
- Memory issues (need to load all entries)
- Performance cost (O(n log n))
- Users can post-process if needed

### Alternative 3: Database/Index Approach
**Considered**: Build index of log files, query by timestamp
**Rejected**: Over-engineering, unnecessary complexity

### Alternative 4: Compressed Output
**Considered**: Gzip output file
**Rejected**: YAGNI - can add later if needed

## Research Questions Answered

### Q: How to read large files without memory issues?
**A**: Use Node.js readline interface with createReadStream
- Streams line-by-line
- O(1) memory per line
- Built-in to Node.js (no dependencies)

### Q: How to handle timezone in timestamps?
**A**: Use UTC everywhere
- ISO8601 timestamps from logs are in UTC
- Branded UtcMillis type prevents mixing with local time
- Date.parse() handles ISO8601 correctly

### Q: How to handle file rotation suffixes?
**A**: Regex pattern matching
- Pattern: `basename.YYYY_MM_DD.log(.N)?`
- Matches both base file and rotated files
- Simple regex, tested in integration tests

### Q: Where to place code in thorg-core-ts?
**A**: `thorg-core-ts/src/core/logging/combinedLogs/`
- Logical grouping with other logging code
- No VSCode dependencies
- Can be tested independently

## Trade-offs Analysis

### Trade-off 1: No Sorting
**Pro**: Simple, fast, no memory issues
**Con**: Output not chronologically sorted
**Decision**: Accept - PARETO principle, users can post-process

### Trade-off 2: Line-by-Line Processing
**Pro**: Handles large files, streaming, low memory
**Con**: Slightly slower than bulk read for small files
**Decision**: Accept - Scalability more important than micro-optimization

### Trade-off 3: Partial Success Pattern
**Pro**: Resilient, get some data even with errors
**Con**: More complex error handling
**Decision**: Accept - Better UX, aligns with production readiness

### Trade-off 4: Configuration-Based Directories
**Pro**: Testable, flexible, no hardcoded paths
**Con**: Caller must provide configuration
**Decision**: Accept - Aligns with dependency injection pattern

## Risk Assessment

### High Risk Items ✅ Mitigated
1. **Performance with large files** → Streaming approach
2. **Timezone confusion** → UTC everywhere with branded types
3. **Memory issues** → Line-by-line processing

### Medium Risk Items ✅ Addressed
1. **Complex error handling** → Clear partial success pattern
2. **Testing complexity** → Split unit/integration, use tmp dirs
3. **API usability** → Factory pattern for easy instantiation

### Low Risk Items ✅ Acknowledged
1. **Unclear server log requirements** → Focus on client logs first
2. **Future extensibility** → Clean interfaces allow evolution

## Implementation Complexity Estimate

### Simple Components (< 100 lines)
- DateRangeUTC data type
- Error classes
- Result types
- Factory class

### Medium Components (100-300 lines)
- LogFileFinder (pattern matching, directory scanning)
- CombinedLogsCollector (orchestration)

### Complex Components (300+ lines)
- LogFileProcessor (streaming, error handling, filtering)
- Test files (comprehensive coverage)

**Overall Complexity**: Medium
- No novel algorithms
- Standard TypeScript patterns
- Well-defined requirements
- Clear acceptance criteria

## Questions Deferred to BUILDER

None - all design decisions made and documented.

## Notes for Future Phases

### If Server Logs Added Later
1. Add server log directories to configuration
2. May need to handle different timestamp formats
3. Test with actual server log files
4. Update documentation

### If Sorting Required Later
1. Add optional parameter to enable sorting
2. Implement in-memory sort for small collections
3. Implement external sort for large collections
4. Document memory requirements

### If Performance Issues Arise
1. Consider parallel file processing
2. Optimize regex patterns
3. Add progress callbacks for large operations
4. Consider Worker threads for CPU-intensive tasks

## Lessons from Research

### What Worked Well
- Existing Thorg patterns are well-documented in code
- File infrastructure is solid and reusable
- Testing patterns are consistent and clear
- Winston integration is clean

### Potential Improvements (Not in Scope)
- Could add streaming utilities to AsgardFile
- Could add date/time utility functions to thorg-core-shared-ts
- Could add more ValType constants for common cases

## Plan Quality Self-Assessment

### Strengths ✅
- Clear separation of concerns (SRP)
- PARETO-aligned (simple solution)
- KISS principle (no unnecessary complexity)
- Comprehensive testing strategy
- Realistic timeline estimates
- Well-documented trade-offs

### Potential Weaknesses ⚠️
- Assumes requirements won't change significantly
- No sorting may surprise some users
- Configuration-based approach requires caller knowledge

### Confidence Level
**High** - Plan is thorough, well-researched, and aligned with Thorg patterns.

## Checklist: Plan Completeness

- ✅ Architecture documented
- ✅ Class responsibilities defined
- ✅ Data structures designed
- ✅ Algorithms specified
- ✅ Error handling strategy defined
- ✅ Testing strategy complete
- ✅ Implementation steps ordered
- ✅ Timeline estimated
- ✅ Dependencies identified
- ✅ Risks assessed and mitigated
- ✅ Trade-offs analyzed
- ✅ Code examples provided
- ✅ Alignment with Thorg patterns verified

## Final Notes

This plan is ready for implementation. The BUILDER can start with Phase 1 (Foundation) and work through the ordered steps. Each phase has clear checkpoints for commits and testing.

The design is KISS-aligned, follows PARETO principle, and respects SRP throughout. No hacks, no fragile code, no over-engineering.

**Plan Status**: COMPLETE AND APPROVED ✅
