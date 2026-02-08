# Private Context: Consolidate Mark Schema Tests

## Task Understanding

**Goal**: Consolidate 5 duplicate mark schema test files into a single data-driven test file.

**What "done" looks like**:
1. Single `markSchemas.test.ts` file with parameterized tests
2. All 5 original test files deleted
3. All tests pass
4. Same test coverage maintained

## Codebase Recon

**Files consolidated**:
- `highlightMark.test.ts` - 193 lines, tests highlight mark (<mark>)
- `insertMark.test.ts` - 232 lines, tests insert mark (<ins>, <u>)
- `kbdMark.test.ts` - 193 lines, tests kbd mark (<kbd>)
- `subMark.test.ts` - 193 lines, tests subscript mark (<sub>)
- `supMark.test.ts` - 193 lines, tests superscript mark (<sup>)

**Common patterns extracted**:
1. `MockState` interface
2. `createParseMarkdownMatch` - factory for match functions
3. `parseMarkdownRunner` - identical across all marks
4. `createToMarkdownMatch` - factory for match functions
5. `createToMarkdownRunner` - factory for runner functions with HTML tags
6. `createMockState` - helper to create mock state objects

**Differences handled via test case data**:
| Mark       | MDAST Type   | HTML Open | HTML Close | DOM Tag | Notes |
|------------|--------------|-----------|------------|---------|-------|
| highlight  | highlight    | <mark>    | </mark>    | mark    |       |
| insert     | insert       | <ins>     | </ins>     | ins     | Also parses <u>, style text-decoration=underline |
| kbd        | kbd          | <kbd>     | </kbd>     | kbd     |       |
| subscript  | subscript    | <sub>     | </sub>     | sub     |       |
| superscript| superscript  | <sup>     | </sup>     | sup     |       |

## Plan

**Steps**:
1. [x] Read all 5 test files to understand patterns
2. [x] Create `markSchemas.test.ts` with shared helpers and parameterized tests
3. [x] Verify all tests pass with the new file
4. [x] Delete the 5 original test files
5. [x] Verify tests still pass after deletion
6. [x] Update CLAUDE.md in html-elements directory
7. [x] Update context files

## Progress - COMPLETED

- [x] Read analysis document
- [x] Read all 5 test files
- [x] Created plan
- [x] Created consolidated test file (markSchemas.test.ts)
- [x] Verified tests pass (63 tests)
- [x] Deleted original 5 files
- [x] Final verification (all 701 project tests pass)
- [x] Updated CLAUDE.md in html-elements directory
- [x] Written public summary

## Metrics

- **Before**: 5 files, ~1,004 lines total, 62 tests
- **After**: 1 file, ~242 lines, 63 tests
- **Reduction**: ~76% fewer lines of code
- **Coverage**: Maintained (actually +1 test from parameterization)
