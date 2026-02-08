package com.thorg.serverClient.graphClient

import com.thorg.server.controller.thorg.api.GraphVisualizationOperations
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.client.annotation.Client

/**
 * HTTP client for graph visualization operations.
 * Makes actual HTTP calls to the server, ensuring proper request context.
 */
@Client(ThorgServerConstants.UrlPath.Graph.PATH)
interface GraphVisualizationClient : GraphVisualizationOperations
