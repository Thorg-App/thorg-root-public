package lookup.tinkergraph

import org.apache.tinkerpop.gremlin.process.traversal.P
import org.apache.tinkerpop.gremlin.structure.T
import org.apache.tinkerpop.gremlin.structure.Vertex
import org.apache.tinkerpop.gremlin.tinkergraph.structure.TinkerGraph
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant
import kotlin.system.measureTimeMillis

val timingList = mutableListOf<String>()

fun indexProjectWithTinkerGraph(rootPath: Path): TinkerGraph {
  val graph = TinkerGraph.open()

  // Store a reference to all vertices by their paths to aid in creating edges
  val verticesByPath = mutableMapOf<String, Vertex>()

  // Walk the root path recursively and create vertices for all markdown files
  Files.walk(rootPath).forEach { filePath ->
    if (Files.isRegularFile(filePath) && filePath.toString().endsWith(".md")) {
      val content = String(Files.readAllBytes(filePath))
      val lastModifiedTime = Files.getLastModifiedTime(filePath).toMillis()

      if (filePath.toAbsolutePath().endsWith("tech.lang.java.jvm.md")) {
        // 1691354180516
        println(filePath)
      }
      // Create a vertex for this markdown file
      val vertex =
        graph.addVertex(
          T.label,
          "markdownFile",
          "path",
          filePath.toString(),
          "content",
          content,
          "lastModified",
          lastModifiedTime,
        )

      verticesByPath[filePath.parent.toString()]?.let { parentVertex ->
        // Create an edge if a vertex for the parent folder already exists
        vertex.addEdge("inSameFolder", parentVertex)
      } ?: run {
        // Store the vertex by its parent folder path
        verticesByPath[filePath.parent.toString()] = vertex
      }
    }
  }

  return graph
}

private fun indexExample(dirToIndex: String): TinkerGraph {
  val rootPath = Paths.get(dirToIndex)

  val graph: TinkerGraph
  val indexingTime =
    measureTimeMillis {
      graph = indexProjectWithTinkerGraph(rootPath)
    }
  println("Indexing with TinkerGraph took $indexingTime milliseconds")
  timingList.add("Indexing with TinkerGraph took $indexingTime milliseconds")

  return graph
}

private fun queryTinkerGraph(
  graph: TinkerGraph,
  keyword: String,
): List<Vertex> {
  val g = graph.traversal()
  return g
    .V()
    .hasLabel("markdownFile")
    .filter { it.get().value<String>("content").contains(keyword) }
    .toList()
}

private fun queryTinkerGraphWithDateRange(
  graph: TinkerGraph,
  keyword: String,
  startTime: Long,
  endTime: Long,
): List<Vertex> {
  val g = graph.traversal()
  var traversal =
    g
      .V()
      .hasLabel("markdownFile")
      .filter { it.get().value<String>("content").contains(keyword) }

  traversal = traversal.has("lastModified", P.gte(startTime))

  traversal = traversal.has("lastModified", P.lte(endTime))

  return traversal.toList()
}

private fun queryExample(graph: TinkerGraph) {
  val keyword = "java"
  val results: List<Vertex>
  val queryTime =
    measureTimeMillis {
      results = queryTinkerGraph(graph, keyword)
    }
  println("--------------------------------------------------------------------------------")
  println("Querying by keyword '$keyword' took $queryTime milliseconds")
  println("Found ${results.size} markdown files containing the keyword '$keyword'.")
  timingList.add("Querying with TinkerGraph by keyword took $queryTime milliseconds")
}

private fun queryExampleWithDateRanges(graph: TinkerGraph) {
  val gteStamp = Instant.parse("2023-08-01T05:16:09.047Z").toEpochMilli()
  val lteStamp = Instant.parse("2024-08-01T05:16:09.047Z").toEpochMilli()
  val keyword = "java"

  val debugResults: MutableList<Vertex>
  val queryTime =
    measureTimeMillis {
      debugResults =
        graph
          .traversal()
          .V()
          .hasLabel("markdownFile")
          .has("lastModified", P.gte(gteStamp))
          .has("lastModified", P.lte(lteStamp))
          .filter { it.get().value<String>("content").contains(keyword, ignoreCase = true) } // Add this line
          .toList()
    }
  println("--------------------------------------------------------------------------------")
  val msg = "Querying by date range and keyword '$keyword' took $queryTime milliseconds"
  println(msg)
  println("Found ${debugResults.size} files modified after ${Instant.ofEpochMilli(gteStamp)}.")
  timingList.add(msg)
}

fun defaultMain() {
  val graph = indexExample("/Users/nkondrat/dendron_ws/public")

  queryExample(graph)
  queryExampleWithDateRanges(graph)

  println("--------------------------------------------------------------------------------")
  timingList.forEach { println(it) }
}

fun main() {
  defaultMain()
}
