# Testing Plan: NewNoteOperations

## Testing Strategy Overview

### Test Types
1. **Unit Test**: Mock kernel, verify controller logic
2. **Integration Test**: Real kernel with ThorgKernelDescribeSpec

### Test Locations
```
kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/thorg/impl/
├── ControllerNewNoteTest.kt (unit test)
└── ControllerNewNoteIntegTest.kt (integration test)
```

## Unit Test

### File Location
```
kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNoteTest.kt
```

### Implementation
```kotlin
package com.thorg.server.controller.thorg.impl

import com.asgard.core.file.impl.directory
import com.asgard.core.out.OutFactory
import com.asgard.test.AsgardDescribeSpec
import com.thorg.core.data.core.Vault
import com.thorg.core.mutate.newNote.NewNoteLogic
import com.thorg.core.orchestration.InternalObjects
import com.thorg.core.orchestration.ThorgKernel
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

class ControllerNewNoteTest : AsgardDescribeSpec({
  describe("getVaultChoicesForNoteCreation") {
    it("SHOULD map vault list to API reply objects") {
      // GIVEN: Mock kernel with vault choices
      val mockVault1 = mockk<Vault> {
        every { name } returns "vault-one"
        every { directory } returns directory("/path/to/vault-one")
      }
      val mockVault2 = mockk<Vault> {
        every { name } returns "vault-two"
        every { directory } returns directory("/path/to/vault-two")
      }

      val mockNewNoteLogic = mockk<NewNoteLogic> {
        coEvery { getVaultChoicesForNoteCreation("test.note") } returns listOf(
          mockVault1,
          mockVault2
        )
      }

      val mockInternalObjects = mockk<InternalObjects> {
        every { newNoteLogic } returns mockNewNoteLogic
      }

      val mockKernel = mockk<ThorgKernel> {
        every { internalObjects() } returns mockInternalObjects
      }

      val mockOutFactory = mockk<OutFactory>(relaxed = true)

      val controller = ControllerNewNote(mockKernel, mockOutFactory)

      // WHEN: Call endpoint
      val request = GetVaultChoicesForNewNoteApiRequest(noteName = "test.note")
      val result = controller.getVaultChoicesForNoteCreation(request)

      // THEN: Should return mapped vault choices
      result shouldHaveSize 2
      result[0].name shouldBe "vault-one"
      result[0].path shouldBe "/path/to/vault-one"
      result[1].name shouldBe "vault-two"
      result[1].path shouldBe "/path/to/vault-two"
    }

    it("SHOULD return empty list when no vaults available") {
      // GIVEN: Mock kernel with no vault choices
      val mockNewNoteLogic = mockk<NewNoteLogic> {
        coEvery { getVaultChoicesForNoteCreation("test.note") } returns emptyList()
      }

      val mockInternalObjects = mockk<InternalObjects> {
        every { newNoteLogic } returns mockNewNoteLogic
      }

      val mockKernel = mockk<ThorgKernel> {
        every { internalObjects() } returns mockInternalObjects
      }

      val mockOutFactory = mockk<OutFactory>(relaxed = true)

      val controller = ControllerNewNote(mockKernel, mockOutFactory)

      // WHEN: Call endpoint
      val request = GetVaultChoicesForNewNoteApiRequest(noteName = "test.note")
      val result = controller.getVaultChoicesForNoteCreation(request)

      // THEN: Should return empty list
      result shouldHaveSize 0
    }
  }
})
```

### Unit Test Key Points
- **Extends**: `AsgardDescribeSpec` (standard for JVM tests)
- **Test Structure**: GIVEN/WHEN/THEN pattern
- **Mocking**: Use MockK for all dependencies
- **Focus**: Controller logic only (mapping Vault to VaultChoiceApiReply)
- **Fast**: No real kernel, no I/O

## Integration Test

### File Location
```
kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNoteIntegTest.kt
```

### Implementation
```kotlin
package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.OutFactory
import com.asgard.test.isIntegTestEnabled
import com.thorg.test.ThorgKernelDescribeSpec
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import io.kotest.experimental.ExperimentalKotest
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class ControllerNewNoteIntegTest : ThorgKernelDescribeSpec({

  describe("getVaultChoicesForNoteCreation integration")
    .config(enabledIf = { isIntegTestEnabled() }) {

    it("SHOULD return vault choices for a new note") {
      // GIVEN: Controller with real kernel
      val controller = ControllerNewNote(
        thorgKernel = kernel,
        outFactory = OutFactory.default()
      )

      // Create a test note to establish vault context
      val testNote = kernel.testNoteFactory.createTestNote(
        name = "existing.note"
      )

      // Wait for all events to process
      kernel.awaitZeroOutstandingEventsWithoutDelay()

      // WHEN: Request vault choices for a new note
      val request = GetVaultChoicesForNewNoteApiRequest(
        noteName = "new.note.name"
      )
      val result = controller.getVaultChoicesForNoteCreation(request)

      // THEN: Should return at least one vault choice
      result.shouldNotBeEmpty()
      result.forEach { vaultChoice ->
        vaultChoice.name.shouldNotBeEmpty()
        vaultChoice.path.shouldNotBeEmpty()
      }
    }
  }
})
```

### Integration Test Key Points
- **Extends**: `ThorgKernelDescribeSpec` (provides real kernel)
- **Guard**: `config(enabledIf = { isIntegTestEnabled() })`
- **Kernel Access**: Use `kernel` property
- **Test Data**: Use `kernel.testNoteFactory` for setup
- **Synchronization**: Call `kernel.awaitZeroOutstandingEventsWithoutDelay()` after mutations
- **Focus**: End-to-end flow with real backend logic

### Integration Test Environment Setup
```bash
# Enable integration tests
export ASGARD_RUN_INTEG_TESTS=true

# Run integration tests
./gradlew thorgServer:jvmTest --tests "*ControllerNewNoteIntegTest"
```

## Running Tests

### Run All Tests
```bash
# All tests (unit only, unless ASGARD_RUN_INTEG_TESTS=true)
./gradlew thorgServer:jvmTest
```

### Run Specific Test Class
```bash
# Unit test
./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.thorg.impl.ControllerNewNoteTest"

# Integration test (requires env var)
export ASGARD_RUN_INTEG_TESTS=true && \
  ./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.thorg.impl.ControllerNewNoteIntegTest"
```

### Run with Console Output
```bash
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
./gradlew thorgServer:jvmTest
```

## Test Coverage

### What We're Testing
1. ✅ Controller correctly calls backend logic
2. ✅ Vault to VaultChoiceApiReply mapping works
3. ✅ Empty vault list handling
4. ✅ Integration with real ThorgKernel
5. ✅ Request/Response serialization (implicit in integration test)

### What We're NOT Testing (Intentionally)
- Backend logic (covered by NewNoteLogic tests)
- HTTP routing (covered by Micronaut framework)
- JSON serialization details (covered by Serdeable annotation)

## Test Dependencies

### Required Imports
```kotlin
// Unit test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

// Integration test
import com.asgard.test.isIntegTestEnabled
import com.thorg.test.ThorgKernelDescribeSpec
import io.kotest.experimental.ExperimentalKotest
```

All dependencies already present in thorgServer test configuration.

## Success Criteria

### Unit Tests Pass When:
- ✅ Vault list correctly mapped to API reply objects
- ✅ Empty list handled correctly
- ✅ All fields populated correctly (name, path)

### Integration Tests Pass When:
- ✅ Real kernel returns vault choices
- ✅ Controller successfully processes request
- ✅ Response objects have valid data
- ✅ No exceptions thrown

## Next Steps After Tests Pass
1. Manual HTTP testing (curl or Postman)
2. Client integration (VSCode extension, etc.)
3. Documentation updates if needed
