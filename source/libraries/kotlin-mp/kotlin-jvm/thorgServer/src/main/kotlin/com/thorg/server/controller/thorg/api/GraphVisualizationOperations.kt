package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.reply.GraphVisualizationApiReply
import com.thorg.serverInterface.data.request.GraphVisualizationRequest
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * Defines the operations for graph visualization API.
 * Both the server controller and the HTTP client can implement/extend this contract.
 */
interface GraphVisualizationOperations {
  @Post(
    uri = ThorgServerConstants.UrlPath.Graph.Visualization.Suffix.GET_VISUALIZATION,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getGraphVisualizationData(
    @Body request: GraphVisualizationRequest,
  ): GraphVisualizationApiReply
}
