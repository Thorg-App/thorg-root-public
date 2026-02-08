---
spec: "com.asgard.core.encoding.AsgardBase64UrlEncoderTest"
status: PASSED
total: 48
passed: 48
failed: 0
skipped: 0
---

- AsgardBase64UrlEncoder
  - decode
    - [PASS] decodes [55So5oi3] back to [用户]
    - [PASS] decodes [5pel5pys6KqeL-2VnOq1reyWtC_Yp9mE2LnYsdio2YrYqQ] back to [日本語/한국어/العربية]
    - [PASS] decodes [L2hvbWUv55So5oi3L-aWh-ahow] back to [/home/用户/文档]
    - [PASS] decodes [L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw] back to [/home/nickolay/projects/thorg/src/main/kotlin/com/thorg]
    - [PASS] decodes [L2hvbWUvdXNlcg] back to [/home/user]
    - [PASS] decodes [Lw] back to [/]
    - [PASS] decodes [Pj4-Pj4-] back to [>>>>>>]
    - [PASS] decodes [Pz8_Pw] back to [????]
    - [PASS] decodes [QzpcVXNlcnNcTmFtZQ] back to [C:\Users\Name]
    - [PASS] decodes [YQ] back to [a]
    - [PASS] decodes [YWI] back to [ab]
    - [PASS] decodes [YWJj] back to [abc]
    - [PASS] decodes [ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4] back to [file:name*with?special<chars>]
    - [PASS] decodes [] back to []
    - [PASS] decodes [cGF0aAl3aXRoCXRhYnM] back to [path with tabs]
    - [PASS] decodes [cGF0aCB3aXRoIHNwYWNlcw] back to [path with spaces]
  - encode
    - [PASS] encodes [/] to [Lw]
    - [PASS] encodes [/home/nickolay/projects/thorg/src/main/kotlin/com/thorg] to [L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw]
    - [PASS] encodes [/home/user] to [L2hvbWUvdXNlcg]
    - [PASS] encodes [/home/用户/文档] to [L2hvbWUv55So5oi3L-aWh-ahow]
    - [PASS] encodes [>>>>>>] to [Pj4-Pj4-]
    - [PASS] encodes [????] to [Pz8_Pw]
    - [PASS] encodes [C:\Users\Name] to [QzpcVXNlcnNcTmFtZQ]
    - [PASS] encodes [] to []
    - [PASS] encodes [a] to [YQ]
    - [PASS] encodes [ab] to [YWI]
    - [PASS] encodes [abc] to [YWJj]
    - [PASS] encodes [file:name*with?special<chars>] to [ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4]
    - [PASS] encodes [path with spaces] to [cGF0aCB3aXRoIHNwYWNlcw]
    - [PASS] encodes [path with tabs] to [cGF0aAl3aXRoCXRhYnM]
    - [PASS] encodes [日本語/한국어/العربية] to [5pel5pys6KqeL-2VnOq1reyWtC_Yp9mE2LnYsdio2YrYqQ]
    - [PASS] encodes [用户] to [55So5oi3]
  - round-trip
    - [PASS] round-trips [/]
    - [PASS] round-trips [/home/nickolay/projects/thorg/src/main/kotlin/com/thorg]
    - [PASS] round-trips [/home/user]
    - [PASS] round-trips [/home/用户/文档]
    - [PASS] round-trips [>>>>>>]
    - [PASS] round-trips [????]
    - [PASS] round-trips [C:\Users\Name]
    - [PASS] round-trips []
    - [PASS] round-trips [a]
    - [PASS] round-trips [ab]
    - [PASS] round-trips [abc]
    - [PASS] round-trips [file:name*with?special<chars>]
    - [PASS] round-trips [path with spaces]
    - [PASS] round-trips [path with tabs]
    - [PASS] round-trips [日本語/한국어/العربية]
    - [PASS] round-trips [用户]
