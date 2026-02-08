---
spec: "com.thorg.core.kernel.impl.internalApi.vsc.ThorgMarkdownEditorModelImplTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- ThorgMarkdownEditorModelImpl
  - GIVEN change with frontmatter JSON
    - [PASS] WHEN handleChangeFromWebview is called THEN writes file with YAML frontmatter
  - GIVEN document with frontmatter containing blank 'id' field from native editor
    - [PASS] WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event
  - GIVEN document with frontmatter containing whitespace-only 'id' field from native editor
    - [PASS] WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event
  - GIVEN document with frontmatter from native editor
    - [PASS] WHEN handleChangeFromNative is called with valid YAML frontmatter THEN parses and processes successfully
  - GIVEN document with frontmatter missing 'id' field from native editor
    - [PASS] WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event
  - GIVEN document with malformed YAML frontmatter from native editor
    - [PASS] WHEN handleChangeFromNative is called THEN returns Malformed result and emits frontmatter issue event
  - GIVEN document without frontmatter from native editor
    - [PASS] WHEN handleChangeFromNative is called THEN returns FrontmatterNotPresent and emits frontmatter issue event
  - GIVEN path outside registered vaults
    - [PASS] WHEN handleChangeFromNative is called THEN returns ValidationError
  - GIVEN path within registered vault
    - AND content is different (not echo)
      - [PASS] WHEN handleChangeFromNative is called THEN emits event but does NOT write file
      - [PASS] WHEN handleChangeFromWebview is called with emitEventsFromWebviewToNative=false (default) THEN writes file but does NOT emit event
      - [PASS] WHEN handleChangeFromWebview is called with emitEventsFromWebviewToNative=true THEN writes file and emits event
    - AND content is same as previous (echo)
      - [PASS] WHEN handleChangeFromNative is called THEN returns DroppedAsEcho
