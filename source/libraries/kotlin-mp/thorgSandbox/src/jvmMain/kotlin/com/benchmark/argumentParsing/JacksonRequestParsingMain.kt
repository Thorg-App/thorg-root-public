package com.benchmark.argumentParsing

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.ObjectMapper
import com.thorg.core.data.core.NoteId

data class BenchmarkJourneyDepthsRequest
  @JsonCreator
  constructor(
    @JsonProperty("embed") val embed: Int? = null,
    @JsonProperty("hierarchyDown") val hierarchyDown: Int? = null,
    @JsonProperty("hierarchyUpForOrigins") val hierarchyUpForOrigins: Int? = null,
    @JsonProperty("namedWikiLink") val namedWikiLink: Int? = null,
    @JsonProperty("unnamedWikiLink") val unnamedWikiLink: Int? = null,
    @JsonProperty("incomingEmbed") val incomingEmbed: Int? = null,
    @JsonProperty("incomingNamedWikiLink") val incomingNamedWikiLink: Int? = null,
    @JsonProperty("incomingUnnamedWikiLink") val incomingUnnamedWikiLink: Int? = null,
  )

data class BenchmarkOriginWithDepth
  @JsonCreator
  constructor(
    @JsonProperty("noteId") val noteId: NoteId,
    @JsonProperty("journeyDepths") val journeyDepths: BenchmarkJourneyDepthsRequest,
  )

data class BenchmarkGraphVisualizationRequest
  @JsonCreator
  constructor(
    @JsonProperty("origins") val origins: List<BenchmarkOriginWithDepth>,
  )

suspend fun main(args: Array<String>) {
  val request = request()

  val objectMapper = ObjectMapper()
  val requestString = objectMapper.writeValueAsString(request)

  val result =
    BenchMarkerJVM.benchMark {
      objectMapper.readValue(requestString, BenchmarkGraphVisualizationRequest::class.java)
    }

  result.printFormattedTable()
}

private fun request(): BenchmarkGraphVisualizationRequest =
  BenchmarkGraphVisualizationRequest(
    origins =
      listOf(
        BenchmarkOriginWithDepth(
          noteId = "kjkssdfsdfsdfdsfdf111" as NoteId,
          journeyDepths =
            BenchmarkJourneyDepthsRequest(
              embed = 2,
              hierarchyDown = 3,
              hierarchyUpForOrigins = 1,
              namedWikiLink = 1,
              unnamedWikiLink = 1,
              incomingEmbed = 2,
              incomingNamedWikiLink = 1,
              incomingUnnamedWikiLink = 1,
            ),
        ),
        BenchmarkOriginWithDepth(
          noteId = "kjkssdfsdfsdfdsfdf222" as NoteId,
          journeyDepths =
            BenchmarkJourneyDepthsRequest(
              embed = 2,
              hierarchyDown = 3,
              hierarchyUpForOrigins = 1,
              namedWikiLink = 1,
              unnamedWikiLink = 1,
              incomingEmbed = 2,
              incomingNamedWikiLink = 1,
              incomingUnnamedWikiLink = 1,
            ),
        ),
        BenchmarkOriginWithDepth(
          noteId = "kjkssdfsdfsdfdsfdf333" as NoteId,
          journeyDepths =
            BenchmarkJourneyDepthsRequest(
              embed = 2,
              hierarchyDown = 3,
              hierarchyUpForOrigins = 1,
              namedWikiLink = 1,
              unnamedWikiLink = 1,
              incomingEmbed = 2,
              incomingNamedWikiLink = 1,
              incomingUnnamedWikiLink = 1,
            ),
        ),
        BenchmarkOriginWithDepth(
          noteId = "kjkssdfsdfsdfdsfdf4444" as NoteId,
          journeyDepths =
            BenchmarkJourneyDepthsRequest(
              embed = 2,
              hierarchyDown = 3,
              hierarchyUpForOrigins = 1,
              namedWikiLink = 1,
              unnamedWikiLink = 1,
              incomingEmbed = 2,
              incomingNamedWikiLink = 1,
              incomingUnnamedWikiLink = 1,
            ),
        ),
        BenchmarkOriginWithDepth(
          noteId = "kjkssdfsdfsdfdsfdf5555" as NoteId,
          journeyDepths =
            BenchmarkJourneyDepthsRequest(
              embed = 2,
              hierarchyDown = 3,
              hierarchyUpForOrigins = 1,
              namedWikiLink = 1,
              unnamedWikiLink = 1,
              incomingEmbed = 2,
              incomingNamedWikiLink = 1,
              incomingUnnamedWikiLink = 1,
            ),
        ),
      ),
  )
