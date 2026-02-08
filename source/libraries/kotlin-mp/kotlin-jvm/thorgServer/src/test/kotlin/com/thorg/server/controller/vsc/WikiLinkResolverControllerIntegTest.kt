package com.thorg.server.controller.vsc

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.server.MicronautAsgardDescribeSpec
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.vsc.WikiLinkResolverApiRequest
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus

/**
 * Integration tests for [WikiLinkResolverController].
 *
 * Verifies:
 * - Controller is wired correctly in Micronaut context
 * - URL constants match expected paths
 * - POST endpoints accept requests and return appropriate responses
 */
@OptIn(ExperimentalKotest::class)
class WikiLinkResolverControllerIntegTest : MicronautAsgardDescribeSpec({

    describe("WikiLinkResolverController").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN controller is registered in Micronaut context") {

            it("THEN WikiLinkResolverController bean is present") {
                val controller = applicationContext.findBean(WikiLinkResolverController::class.java)
                controller.isPresent shouldBe true
            }
        }

        describe("GIVEN URL constants are defined") {

            it("THEN METADATA suffix is /metadata") {
                ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA shouldBe "/metadata"
            }

            it("THEN full metadata endpoint path is correct") {
                val fullPath = ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH +
                    ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA
                fullPath shouldBe "/vsc/api/per-view/wiki-link-resolver/metadata"
            }

            it("THEN TRANSCLUSION_CONTENT suffix is /transclusion-content") {
                ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT shouldBe
                    "/transclusion-content"
            }

            it("THEN full transclusion endpoint path is correct") {
                val fullPath = ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH +
                    ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT
                fullPath shouldBe "/vsc/api/per-view/wiki-link-resolver/transclusion-content"
            }
        }

        describe("GIVEN notes exist in test workspace") {

            describe("WHEN POST to metadata endpoint with matching target") {

                it("THEN returns successful response with items") {
                    val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
                    val request = WikiLinkResolverApiRequest(
                        target = testNote.noteName,
                    )
                    val fullPath = ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH +
                        ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA
                    val httpRequest = HttpRequest.POST(fullPath, request)
                    val response = httpClient.toBlocking().exchange(httpRequest, String::class.java)

                    response.status shouldBe HttpStatus.OK
                    val body = response.body()
                    body.shouldNotBeNull()
                    body shouldContain "items"
                }
            }

            describe("WHEN POST to transclusion-content endpoint with matching target") {

                it("THEN returns successful response with items") {
                    val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
                    val request = WikiLinkResolverApiRequest(
                        target = testNote.noteName,
                    )
                    val fullPath = ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH +
                        ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT
                    val httpRequest = HttpRequest.POST(fullPath, request)
                    val response = httpClient.toBlocking().exchange(httpRequest, String::class.java)

                    response.status shouldBe HttpStatus.OK
                    val body = response.body()
                    body.shouldNotBeNull()
                    body shouldContain "items"
                }
            }
        }

        describe("GIVEN test notes in workspace have expected fields") {

            it("THEN metadata response contains expected fields when querying by test note name") {
                val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
                val request = WikiLinkResolverApiRequest(
                    target = testNote.noteName,
                )
                val fullPath = ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH +
                    ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA
                val httpRequest = HttpRequest.POST(fullPath, request)
                val response = httpClient.toBlocking().exchange(httpRequest, String::class.java)

                response.status shouldBe HttpStatus.OK
                val body = response.body()
                body.shouldNotBeNull()

                // Verify all expected fields are present in response
                body shouldContain "title"
                body shouldContain "id"
                body shouldContain "vaultName"
                body shouldContain "path"
            }
        }
    }
})
