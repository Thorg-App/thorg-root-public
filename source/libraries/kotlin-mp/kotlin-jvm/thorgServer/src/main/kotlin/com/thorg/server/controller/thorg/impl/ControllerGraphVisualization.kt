package com.thorg.server.controller.thorg.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.graph.api.impl.GraphApiResultMakerImpl
import com.thorg.core.graph.apiPrep.GraphApiResultMaker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.GraphVisualizationOperations
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.reply.GraphVisualizationApiReply
import com.thorg.serverInterface.data.request.GraphVisualizationRequest
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller

@AnchorPoint("anchor_point.graph_visualization_controller")
@Controller(ThorgServerConstants.UrlPath.Graph.PATH)
class ControllerGraphVisualization(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : GraphVisualizationOperations {
  private val out: Out = outFactory.getOutForClass(ControllerGraphVisualization::class)
  private val graphApiResultMaker: GraphApiResultMaker by lazy {
    GraphApiResultMakerImpl(thorgKernel.workspace().noteIdIndex)
  }

  override suspend fun getGraphVisualizationData(
    @Body request: GraphVisualizationRequest,
  ): GraphVisualizationApiReply =
    withRequestContext(out) {
      out.info(
        "Processing graph visualization request",
        Val(request.origins.size, ValType.NUMBER_OF_NOTES),
      )

      // Convert API request to internal format
      val graphNeighborhoodRequest = request.toGraphNeighborhoodRequest()

      out.info(
        "Converted to graph neighborhood request with origins",
        Val(graphNeighborhoodRequest.originNoteIds.joinToString(", "), ValType.NOTE_ID),
      )

      // Get traversal data using TraverserL2
      val bundledResult = thorgKernel.workspace().traverserL2.traverseBundled(graphNeighborhoodRequest)

      out.info(
        "Traversal completed, found nodes",
        Val(bundledResult.nodes.size, ValType.NUMBER_OF_NOTES),
      )

      // Convert to API format
      val graphApiResult = graphApiResultMaker.makeGraphApiResult(bundledResult)

      out.info(
        "Graph API result created with nodes and edges",
        Val(graphApiResult.nodes.size, ValType.NUMBER_OF_NOTES),
        Val(graphApiResult.edges.size, ValType.COUNT),
      )

      // Convert to API reply format
      GraphVisualizationApiReply.fromGraphApiResult(graphApiResult)
    }
}
