package com.thorg.core.kernel.impl.internalApi.vsc

import com.asgard.core.file.Directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.kernel.data.internalApi.vsc.MarkdownEditorChangeResult
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoCache
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.MarkdownContentChangedEvent
import com.thorg.core.orchestration.events.data.NativeEditorFrontmatterIssueEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueType
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import java.io.File

class ThorgMarkdownEditorModelImplTest : AsgardDescribeSpec({

    describe("ThorgMarkdownEditorModelImpl") {

        describe("GIVEN path outside registered vaults") {
            it("WHEN handleChangeFromNative is called THEN returns ValidationError") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    // Vault at /vault/path
                    val vault = mockk<Vault>()
                    val vaultDir = mockk<Directory>()
                    every { vault.directory } returns vaultDir
                    every { vaultDir.path } returns filePath("/vault/path")

                    coEvery { vaultRegistry.getAll() } returns listOf(vault)

                    val model = ThorgMarkdownEditorModelImpl(
                        echoCache = echoCache,
                        vaultRegistry = vaultRegistry,
                        eventEmitter = eventEmitter,
                        manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                        outFactory = NoOpOutFactory.INSTANCE,
                    )

                    // Full document with valid frontmatter (id field required)
                    val fullDocument = """---
id: test123
---
# Test"""

                    val request = MarkdownNativeEditorChangeApiRequest(
                        filePath = "/some/other/path/note.md",
                        fullDocument = fullDocument,
                        timestampMillis = System.currentTimeMillis(),
                    )

                    // WHEN
                    val result = model.handleChangeFromNative(request)

                    // THEN
                    result.shouldBeInstanceOf<MarkdownEditorChangeResult.ValidationError>()
                    (result as MarkdownEditorChangeResult.ValidationError).reason shouldBe
                        "File path is not within any registered vault: [/some/other/path/note.md]"
                }
            }
        }

        describe("GIVEN path within registered vault") {
            describe("AND content is same as previous (echo)") {
                it("WHEN handleChangeFromNative is called THEN returns DroppedAsEcho") {
                    runBlocking {
                        // GIVEN
                        val echoCache = mockk<MarkdownEchoCache>()
                        val vaultRegistry = mockk<VaultRegistry>()
                        val eventEmitter = mockk<EventEmitter>(relaxed = true)
                        val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                        // Set up vault
                        val tempDir = createTempDir("test-vault")
                        try {
                            val vault = mockk<Vault>()
                            val vaultDir = mockk<Directory>()
                            every { vault.directory } returns vaultDir
                            every { vaultDir.path } returns filePath(tempDir.absolutePath)

                            coEvery { vaultRegistry.getAll() } returns listOf(vault)

                            // Echo cache returns true for isIncomingEcho (this is an echo, should be dropped)
                            every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns true

                            val model = ThorgMarkdownEditorModelImpl(
                                echoCache = echoCache,
                                vaultRegistry = vaultRegistry,
                                eventEmitter = eventEmitter,
                                manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                                outFactory = NoOpOutFactory.INSTANCE,
                            )

                            val testFile = File(tempDir, "note.md")
                            testFile.writeText("# Old content")

                            // Full document with valid frontmatter (id field required)
                            val fullDocument = """---
id: test123
---
# Test"""

                            val request = MarkdownNativeEditorChangeApiRequest(
                                filePath = testFile.absolutePath,
                                fullDocument = fullDocument,
                                timestampMillis = System.currentTimeMillis(),
                            )

                            // WHEN
                            val result = model.handleChangeFromNative(request)

                            // THEN
                            result shouldBe MarkdownEditorChangeResult.DroppedAsEcho
                        } finally {
                            tempDir.deleteRecursively()
                        }
                    }
                }
            }

            describe("AND content is different (not echo)") {
                it("WHEN handleChangeFromNative is called THEN emits event but does NOT write file") {
                    // Native editor changes should NOT trigger file write - VSCode already wrote to disk
                    runBlocking {
                        // GIVEN
                        val echoCache = mockk<MarkdownEchoCache>()
                        val vaultRegistry = mockk<VaultRegistry>()
                        val eventEmitter = mockk<EventEmitter>(relaxed = true)
                        val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                        // Set up vault
                        val tempDir = createTempDir("test-vault")
                        try {
                            val vault = mockk<Vault>()
                            val vaultDir = mockk<Directory>()
                            every { vault.directory } returns vaultDir
                            every { vaultDir.path } returns filePath(tempDir.absolutePath)

                            coEvery { vaultRegistry.getAll() } returns listOf(vault)

                            // Echo cache returns false for isIncomingEcho (not an echo, should process)
                            every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns false
                            every { echoCache.recordOutgoing(any(), any(), any()) } returns Unit

                            val model = ThorgMarkdownEditorModelImpl(
                                echoCache = echoCache,
                                vaultRegistry = vaultRegistry,
                                eventEmitter = eventEmitter,
                                manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                                outFactory = NoOpOutFactory.INSTANCE,
                            )

                            val testFile = File(tempDir, "note.md")
                            val originalContent = "# Old content"
                            testFile.writeText(originalContent)

                            // Full document with valid frontmatter (id field required)
                            val newMarkdown = "# New content"
                            val fullDocument = """---
id: test123
---
$newMarkdown"""

                            val request = MarkdownNativeEditorChangeApiRequest(
                                filePath = testFile.absolutePath,
                                fullDocument = fullDocument,
                                timestampMillis = System.currentTimeMillis(),
                            )

                            // WHEN
                            val result = model.handleChangeFromNative(request)

                            // THEN - result is Processed
                            result shouldBe MarkdownEditorChangeResult.Processed

                            // THEN - file is NOT written (VSCode native editor handles writes)
                            // File should still have original content
                            testFile.readText() shouldBe originalContent

                            // THEN - MarkdownContentChangedEvent IS emitted (to broadcast to webview)
                            val eventSlot = slot<MarkdownContentChangedEvent>()
                            coVerify(exactly = 1) {
                                eventEmitter.enqueueEventForEmission(capture(eventSlot))
                            }
                            eventSlot.captured.filePath shouldBe testFile.absolutePath
                            eventSlot.captured.markdown shouldBe newMarkdown

                            // THEN - ManualFileChangesEventEmitter is NOT called (no file write happened)
                            coVerify(exactly = 0) {
                                manualFileChangesEventEmitter.emitFilesModified(any())
                            }
                        } finally {
                            tempDir.deleteRecursively()
                        }
                    }
                }

                it("WHEN handleChangeFromWebview is called with emitEventsFromWebviewToNative=true THEN writes file and emits event") {
                    // Webview changes MUST trigger file write - webview does not write to disk itself
                    // Event emission requires config.emitEventsFromWebviewToNative = true
                    runBlocking {
                        // GIVEN
                        val echoCache = mockk<MarkdownEchoCache>()
                        val vaultRegistry = mockk<VaultRegistry>()
                        val eventEmitter = mockk<EventEmitter>(relaxed = true)
                        val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                        // Set up vault
                        val tempDir = createTempDir("test-vault")
                        try {
                            val vault = mockk<Vault>()
                            val vaultDir = mockk<Directory>()
                            every { vault.directory } returns vaultDir
                            every { vaultDir.path } returns filePath(tempDir.absolutePath)

                            coEvery { vaultRegistry.getAll() } returns listOf(vault)

                            // Echo cache returns false for isIncomingEcho (not an echo, should process)
                            every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns false
                            every { echoCache.recordOutgoing(any(), any(), any()) } returns Unit

                            val model = ThorgMarkdownEditorModelImpl(
                                echoCache = echoCache,
                                vaultRegistry = vaultRegistry,
                                eventEmitter = eventEmitter,
                                manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                                outFactory = NoOpOutFactory.INSTANCE,
                                config = MarkdownEditorConfig(emitEventsFromWebviewToNative = true),
                            )

                            val testFile = File(tempDir, "note.md")
                            testFile.writeText("# Old content")

                            val newMarkdown = "# New content"
                            val request = MarkdownThorgWYSIWYGEditorChangeApiRequest(
                                filePath = testFile.absolutePath,
                                markdown = newMarkdown,
                                frontmatterJson = null,
                                timestampMillis = System.currentTimeMillis(),
                            )

                            // WHEN
                            val result = model.handleChangeFromWebview(request)

                            // THEN - result is Processed
                            result shouldBe MarkdownEditorChangeResult.Processed

                            // THEN - file IS written with new content (webview doesn't write itself)
                            testFile.readText() shouldBe newMarkdown

                            // THEN - MarkdownContentChangedEvent is emitted (to broadcast to native editor)
                            val eventSlot = slot<MarkdownContentChangedEvent>()
                            coVerify(exactly = 1) {
                                eventEmitter.enqueueEventForEmission(capture(eventSlot))
                            }
                            eventSlot.captured.filePath shouldBe testFile.absolutePath
                            eventSlot.captured.markdown shouldBe newMarkdown

                            // THEN - ManualFileChangesEventEmitter is called for re-indexing
                            coVerify(exactly = 1) {
                                manualFileChangesEventEmitter.emitFilesModified(any())
                            }
                        } finally {
                            tempDir.deleteRecursively()
                        }
                    }
                }

                it("WHEN handleChangeFromWebview is called with emitEventsFromWebviewToNative=false (default) THEN writes file but does NOT emit event") {
                    // Webview changes write to file but do NOT emit event when config is disabled
                    runBlocking {
                        // GIVEN
                        val echoCache = mockk<MarkdownEchoCache>()
                        val vaultRegistry = mockk<VaultRegistry>()
                        val eventEmitter = mockk<EventEmitter>(relaxed = true)
                        val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                        // Set up vault
                        val tempDir = createTempDir("test-vault")
                        try {
                            val vault = mockk<Vault>()
                            val vaultDir = mockk<Directory>()
                            every { vault.directory } returns vaultDir
                            every { vaultDir.path } returns filePath(tempDir.absolutePath)

                            coEvery { vaultRegistry.getAll() } returns listOf(vault)

                            every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns false
                            every { echoCache.recordOutgoing(any(), any(), any()) } returns Unit

                            // Default config: emitEventsFromWebviewToNative = false
                            val model = ThorgMarkdownEditorModelImpl(
                                echoCache = echoCache,
                                vaultRegistry = vaultRegistry,
                                eventEmitter = eventEmitter,
                                manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                                outFactory = NoOpOutFactory.INSTANCE,
                            )

                            val testFile = File(tempDir, "note.md")
                            testFile.writeText("# Old content")

                            val newMarkdown = "# New content"
                            val request = MarkdownThorgWYSIWYGEditorChangeApiRequest(
                                filePath = testFile.absolutePath,
                                markdown = newMarkdown,
                                frontmatterJson = null,
                                timestampMillis = System.currentTimeMillis(),
                            )

                            // WHEN
                            val result = model.handleChangeFromWebview(request)

                            // THEN - result is Processed
                            result shouldBe MarkdownEditorChangeResult.Processed

                            // THEN - file IS written with new content (webview doesn't write itself)
                            testFile.readText() shouldBe newMarkdown

                            // THEN - MarkdownContentChangedEvent is NOT emitted (config disabled)
                            coVerify(exactly = 0) {
                                eventEmitter.enqueueEventForEmission(any<MarkdownContentChangedEvent>())
                            }

                            // THEN - ManualFileChangesEventEmitter IS still called for re-indexing
                            coVerify(exactly = 1) {
                                manualFileChangesEventEmitter.emitFilesModified(any())
                            }
                        } finally {
                            tempDir.deleteRecursively()
                        }
                    }
                }
            }
        }

        describe("GIVEN change with frontmatter JSON") {
            it("WHEN handleChangeFromWebview is called THEN writes file with YAML frontmatter") {
                // Frontmatter should be converted from JSON to YAML when written to disk
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)
                        every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns false
                        every { echoCache.recordOutgoing(any(), any(), any()) } returns Unit

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                            config = MarkdownEditorConfig(emitEventsFromWebviewToNative = true),
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Old content")

                        val newMarkdown = "# New content"
                        val frontmatterJson = """{"title": "Test Title", "id": "abc123"}"""
                        val request = MarkdownThorgWYSIWYGEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            markdown = newMarkdown,
                            frontmatterJson = frontmatterJson,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN - use WebviewEditor origin (webview changes trigger file writes)
                        val result = model.handleChangeFromWebview(request)

                        // THEN
                        result shouldBe MarkdownEditorChangeResult.Processed

                        // File should contain frontmatter in YAML format
                        val fileContent = testFile.readText()
                        fileContent.startsWith("---") shouldBe true
                        fileContent.contains("title: Test Title") shouldBe true
                        fileContent.contains("id: abc123") shouldBe true
                        fileContent.contains("# New content") shouldBe true
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document with frontmatter from native editor") {
            it("WHEN handleChangeFromNative is called with valid YAML frontmatter THEN parses and processes successfully") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)
                        every { echoCache.isIncomingEchoConsumesIfItIs(any(), any(), any()) } returns false
                        every { echoCache.recordOutgoing(any(), any(), any()) } returns Unit

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Full document with frontmatter as native editor would send
                        val fullDocument = """---
title: My Note
id: xyz789
---
# Content here"""

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN
                        result shouldBe MarkdownEditorChangeResult.Processed

                        // THEN - event was emitted with parsed markdown (without frontmatter)
                        val eventSlot = slot<MarkdownContentChangedEvent>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        eventSlot.captured.markdown shouldBe "# Content here"
                        eventSlot.captured.frontmatterJson shouldBe """{"title":"My Note","id":"xyz789"}"""
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document with malformed YAML frontmatter from native editor") {
            it("WHEN handleChangeFromNative is called THEN returns Malformed result and emits frontmatter issue event") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Document with malformed YAML - unterminated array
                        val fullDocument = """---
title: [unclosed array
---
# Content"""

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN - returns Malformed
                        result.shouldBeInstanceOf<MarkdownEditorChangeResult.Malformed>()
                        (result as MarkdownEditorChangeResult.Malformed).reason.contains("Invalid YAML") shouldBe true

                        // THEN - NativeEditorFrontmatterIssueEvent was emitted (NOT MarkdownContentChangedEvent)
                        val eventSlot = slot<Event>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        val capturedEvent = eventSlot.captured
                        capturedEvent.shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()
                        val issueEvent = capturedEvent as NativeEditorFrontmatterIssueEvent
                        issueEvent.filePath shouldBe testFile.absolutePath
                        issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_MALFORMED
                        issueEvent.reason!!.contains("Invalid YAML") shouldBe true
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document without frontmatter from native editor") {
            it("WHEN handleChangeFromNative is called THEN returns FrontmatterNotPresent and emits frontmatter issue event") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Document without frontmatter
                        val fullDocument = "# Just markdown\n\nNo frontmatter here."

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN - returns FrontmatterNotPresent (not Processed)
                        result shouldBe MarkdownEditorChangeResult.FrontmatterNotPresent

                        // THEN - NativeEditorFrontmatterIssueEvent was emitted (NOT MarkdownContentChangedEvent)
                        val eventSlot = slot<Event>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        val capturedEvent = eventSlot.captured
                        capturedEvent.shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()
                        val issueEvent = capturedEvent as NativeEditorFrontmatterIssueEvent
                        issueEvent.filePath shouldBe testFile.absolutePath
                        issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_NOT_PRESENT
                        issueEvent.reason shouldBe null
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document with frontmatter missing 'id' field from native editor") {
            it("WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Document with frontmatter but missing 'id' field
                        val fullDocument = """---
title: Test Note
---
# Content here"""

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN
                        result shouldBe MarkdownEditorChangeResult.FrontmatterMissingId

                        // THEN - NativeEditorFrontmatterIssueEvent was emitted (NOT MarkdownContentChangedEvent)
                        val eventSlot = slot<Event>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        val capturedEvent = eventSlot.captured
                        capturedEvent.shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()
                        val issueEvent = capturedEvent as NativeEditorFrontmatterIssueEvent
                        issueEvent.filePath shouldBe testFile.absolutePath
                        issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_MISSING_ID
                        issueEvent.reason shouldBe null
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document with frontmatter containing blank 'id' field from native editor") {
            it("WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Document with frontmatter containing blank 'id' field
                        val fullDocument = """---
id:
title: Test Note
---
# Content here"""

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN
                        result shouldBe MarkdownEditorChangeResult.FrontmatterMissingId

                        // THEN - NativeEditorFrontmatterIssueEvent was emitted (NOT MarkdownContentChangedEvent)
                        val eventSlot = slot<Event>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        val capturedEvent = eventSlot.captured
                        capturedEvent.shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()
                        val issueEvent = capturedEvent as NativeEditorFrontmatterIssueEvent
                        issueEvent.filePath shouldBe testFile.absolutePath
                        issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_MISSING_ID
                        issueEvent.reason shouldBe null
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }

        describe("GIVEN document with frontmatter containing whitespace-only 'id' field from native editor") {
            it("WHEN handleChangeFromNative is called THEN returns FrontmatterMissingId and emits frontmatter issue event") {
                runBlocking {
                    // GIVEN
                    val echoCache = mockk<MarkdownEchoCache>()
                    val vaultRegistry = mockk<VaultRegistry>()
                    val eventEmitter = mockk<EventEmitter>(relaxed = true)
                    val manualFileChangesEventEmitter = mockk<ManualFileChangesEventEmitter>(relaxed = true)

                    val tempDir = createTempDir("test-vault")
                    try {
                        val vault = mockk<Vault>()
                        val vaultDir = mockk<Directory>()
                        every { vault.directory } returns vaultDir
                        every { vaultDir.path } returns filePath(tempDir.absolutePath)

                        coEvery { vaultRegistry.getAll() } returns listOf(vault)

                        val model = ThorgMarkdownEditorModelImpl(
                            echoCache = echoCache,
                            vaultRegistry = vaultRegistry,
                            eventEmitter = eventEmitter,
                            manualFileChangesEventEmitter = manualFileChangesEventEmitter,
                            outFactory = NoOpOutFactory.INSTANCE,
                        )

                        val testFile = File(tempDir, "note.md")
                        testFile.writeText("# Placeholder")

                        // Document with frontmatter containing whitespace-only 'id' field
                        val fullDocument = """---
id: "   "
title: Test Note
---
# Content here"""

                        val request = MarkdownNativeEditorChangeApiRequest(
                            filePath = testFile.absolutePath,
                            fullDocument = fullDocument,
                            timestampMillis = System.currentTimeMillis(),
                        )

                        // WHEN
                        val result = model.handleChangeFromNative(request)

                        // THEN
                        result shouldBe MarkdownEditorChangeResult.FrontmatterMissingId

                        // THEN - NativeEditorFrontmatterIssueEvent was emitted (NOT MarkdownContentChangedEvent)
                        val eventSlot = slot<Event>()
                        coVerify(exactly = 1) {
                            eventEmitter.enqueueEventForEmission(capture(eventSlot))
                        }
                        val capturedEvent = eventSlot.captured
                        capturedEvent.shouldBeInstanceOf<NativeEditorFrontmatterIssueEvent>()
                        val issueEvent = capturedEvent as NativeEditorFrontmatterIssueEvent
                        issueEvent.filePath shouldBe testFile.absolutePath
                        issueEvent.issueType shouldBe NativeEditorFrontmatterIssueType.FRONTMATTER_MISSING_ID
                        issueEvent.reason shouldBe null
                    } finally {
                        tempDir.deleteRecursively()
                    }
                }
            }
        }
    }
})
