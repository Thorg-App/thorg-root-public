# IMPLEMENTOR__PRIVATE.md

## Task: Create ThreadSafe Caffeine Cache Wrapper

**Goal**: Create a thread-safe TTL cache abstraction in asgard JVM that wraps Caffeine with mutex protection.

## Plan

**Steps**:
1. [x] Analyze existing patterns (MutableSynchronizedMap, ThreadSafe annotation)
2. [x] Analyze current MarkdownEchoCacheImpl usage
3. [x] Add Caffeine dependency to asgardCore jvmMain
4. [x] Create `asgardCore/src/jvmMain/kotlin/com/asgard/core/cache/` directory
5. [x] Create `ThreadSafeTtlCache<K, V>` interface with 4 operations
6. [x] Create `CaffeineTtlCache<K, V>` implementation with Mutex
7. [x] Update MarkdownEchoCacheImpl to use the new abstraction
8. [x] Add unit tests for CaffeineTtlCache
9. [x] Run existing MarkdownEchoCacheImplTest to verify no regression

**Files created/modified**:
- NEW: `asgardCore/src/jvmMain/kotlin/com/asgard/core/cache/ThreadSafeTtlCache.kt`
- NEW: `asgardCore/src/jvmMain/kotlin/com/asgard/core/cache/CaffeineTtlCache.kt`
- NEW: `asgardCore/src/jvmTest/kotlin/com/asgard/core/cache/CaffeineTtlCacheTest.kt`
- MODIFY: `asgardCore/asgardCore.build.gradle.kts` (add caffeine dependency)
- MODIFY: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/vsc/MarkdownEchoCacheImpl.kt`

## Current State

**COMPLETED**

All steps done, all tests passing.

## Notes

- Caffeine is JVM-only, so code goes in jvmMain
- Used pattern from MutableSynchronizedMap: Mutex with withLock
- Operations exposed: put, getIfPresent, invalidate, invalidateAll
- Used `kotlin.time.Duration` for TTL (idiomatic Kotlin)
- MarkdownEchoCacheImpl uses runBlocking because interface is non-suspend
