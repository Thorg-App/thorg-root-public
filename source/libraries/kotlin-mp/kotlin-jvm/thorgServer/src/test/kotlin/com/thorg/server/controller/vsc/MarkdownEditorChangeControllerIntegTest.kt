package com.thorg.server.controller.vsc

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.orchestration.events.data.MarkdownContentChangedEvent
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.server.MicronautAsgardDescribeSpec
import com.thorg.server.sse.MarkdownContentChangedSseTranslator
import com.thorg.server.sse.SseEventBroadcaster
import com.thorg.serverInterface.ThorgServerConstants
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Integration tests for [MarkdownEditorChangeController].
 *
 * Verifies:
 * - Controller is wired correctly in Micronaut context
 * - POST endpoints accept requests and return appropriate responses
 * - SSE events are emitted to the correct streams
 */
@OptIn(ExperimentalKotest::class)
class MarkdownEditorChangeControllerIntegTest : MicronautAsgardDescribeSpec({

    describe("MarkdownEditorChangeController").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN controller is registered in Micronaut context") {

            it("THEN MarkdownEditorChangeController is available") {
                val controller = applicationContext.findBean(MarkdownEditorChangeController::class.java)
                controller.isPresent shouldBe true
            }

            it("THEN MarkdownContentChangedSseTranslator is available") {
                val translator = applicationContext.findBean(MarkdownContentChangedSseTranslator::class.java)
                translator.isPresent shouldBe true
            }
        }

        describe("GIVEN URL constants are defined") {

            it("THEN ActiveMarkdownEditor base path follows expected pattern") {
                ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH shouldBe
                    "/vsc/api/per-view/active-markdown-editor"
            }

            it("THEN CHANGE_FROM_NATIVE suffix follows expected pattern") {
                ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_NATIVE shouldBe
                    "/change-from-native"
            }

            it("THEN CHANGE_FROM_WEBVIEW suffix follows expected pattern") {
                ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_WEBVIEW shouldBe
                    "/change-from-webview"
            }
        }

        describe("GIVEN a valid note file exists in the workspace") {
            val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
            val filePath = testNote.file.path.absoluteNormalizedPathStr

            describe("WHEN POST to change-from-native endpoint") {
                val request = MarkdownNativeEditorChangeApiRequest(
                    filePath = filePath,
                    fullDocument = "# Updated from native editor\n\nThis is updated content.",
                    timestampMillis = System.currentTimeMillis(),
                )

                it("THEN returns successful response") {
                    val fullPath = ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH +
                        ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_NATIVE
                    val httpRequest = HttpRequest.POST(fullPath, request)
                    val response = httpClient.toBlocking().exchange(httpRequest, String::class.java)

                    response.status shouldBe HttpStatus.OK
                    response.body().shouldNotBeNull()
                }
            }
        }

        describe("GIVEN a subscriber to ThorgMainWebview stream") {
            val broadcaster = applicationContext.getBean(SseEventBroadcaster::class.java)
            val received = mutableListOf<String>()
            val latch = CountDownLatch(1)

            val disposable = broadcaster.subscribe(SseStreamId.ThorgMainWebview)
                .subscribe {
                    if (it.eventType == SseEventTypes.MARKDOWN_CONTENT_CHANGED) {
                        received.add(it.eventType)
                        latch.countDown()
                    }
                }

            describe("WHEN MarkdownContentChangedEvent with NativeEditor origin is emitted via kernel") {

                it("THEN subscriber receives MarkdownContentChangedSseEvent") {
                    // NativeEditor origin routes to ThorgMainWebview
                    thorgKernel.emitEvent(
                        MarkdownContentChangedEvent(
                            filePath = "/test/path.md",
                            markdown = "# Test",
                            frontmatterJson = null,
                            origin = MarkdownChangeOrigin.NativeEditor,
                        )
                    )

                    // Wait for event to propagate through bridge
                    latch.await(5, TimeUnit.SECONDS)

                    received.firstOrNull() shouldBe SseEventTypes.MARKDOWN_CONTENT_CHANGED
                    disposable.dispose()
                }
            }
        }

        // NOTE: WebviewEditor -> ThorgExtHost SSE path is disabled by default.
        // Event emission is controlled at ThorgMarkdownEditorModelImpl level via MarkdownEditorConfig.
        // By default, emitEventsFromWebviewToNative = false (VSCode file-watching handles native editor refresh).
        // The core event emission logic is tested in ThorgMarkdownEditorModelImplTest.
        // To test the full SSE path would require custom kernel config through Micronaut context,
        // which adds complexity without significant test coverage benefit.

        describe("GIVEN a file path outside any registered vault") {
            val outsidePath = "/tmp/outside_vault_test_file.md"

            describe("WHEN POST to change-from-native endpoint with valid frontmatter") {
                // Must include valid frontmatter with 'id' field to pass parsing stage
                // and reach path validation (which occurs after parsing)
                val fullDocumentWithFrontmatter = """---
id: test123
---
# Outside vault"""

                val request = MarkdownNativeEditorChangeApiRequest(
                    filePath = outsidePath,
                    fullDocument = fullDocumentWithFrontmatter,
                    timestampMillis = System.currentTimeMillis(),
                )

                it("THEN returns response with validation_error status") {
                    val fullPath = ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH +
                        ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.CHANGE_FROM_NATIVE
                    val httpRequest = HttpRequest.POST(fullPath, request)
                    val response = httpClient.toBlocking().exchange(httpRequest, String::class.java)

                    response.status shouldBe HttpStatus.OK
                    val body = response.body()
                    body.shouldNotBeNull()
                    body.contains("validation_error") shouldBe true
                }
            }
        }
    }
})
