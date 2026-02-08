---
spec: "com.asgard.core.cache.CaffeineTtlCacheTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- CaffeineTtlCache
  - GIVEN cache entry
    - [PASS] WHEN invalidate called THEN entry is removed
    - [PASS] WHEN invalidate called with non-existing key THEN no error
  - GIVEN cache with entry
    - [PASS] WHEN getIfPresent called with existing key THEN returns value
    - [PASS] WHEN getIfPresent called with non-existing key THEN returns null
    - [PASS] WHEN put called with same key THEN value is replaced
  - GIVEN cache with multiple entries
    - [PASS] WHEN invalidateAll called THEN all entries removed
  - GIVEN cache with short TTL
    - [PASS] WHEN entry expires THEN getIfPresent returns null
  - GIVEN data class keys
    - [PASS] WHEN using data class as key THEN equality works correctly
  - GIVEN empty cache
    - [PASS] WHEN getIfPresent called THEN returns null
