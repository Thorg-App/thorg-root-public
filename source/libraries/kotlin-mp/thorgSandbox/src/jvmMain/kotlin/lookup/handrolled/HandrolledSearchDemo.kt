package lookup.handrolled

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant
import kotlin.system.measureTimeMillis

data class NoteHolder(
  val filePath: Path,
  val content: String,
  val lastUpdated: Long,
)

val timingList = mutableListOf<String>()

fun indexProject(rootPath: Path): List<NoteHolder> {
  val notes = mutableListOf<NoteHolder>()

  Files.walk(rootPath).forEach { filePath ->
    if (Files.isRegularFile(filePath) && filePath.toString().endsWith(".md")) {
      val content = String(Files.readAllBytes(filePath))
      val lastModifiedTime = Files.getLastModifiedTime(filePath).toMillis()

      notes.add(NoteHolder(filePath, content, lastModifiedTime))
    }
  }

  return notes
}

private fun indexExample(dirToIndex: String): List<NoteHolder> {
  val rootPath = Paths.get(dirToIndex)

  val notes: List<NoteHolder>
  val indexingTime =
    measureTimeMillis {
      notes = indexProject(rootPath)
    }
  val msg = "Indexing took $indexingTime milliseconds to index ${notes.size} files"
  println(msg)
  timingList.add(msg)

  return notes
}

private fun query(
  notes: List<NoteHolder>,
  keyword: String,
): List<NoteHolder> = notes.filter { it.content.contains(keyword, ignoreCase = true) }

private fun queryWithDateRange(
  notes: List<NoteHolder>,
  keyword: String,
  startTime: Long,
  endTime: Long,
): List<NoteHolder> =
  notes.filter {
    it.lastUpdated in startTime..endTime &&
      it.content.contains(keyword, ignoreCase = true)
  }

private fun queryExample(notes: List<NoteHolder>) {
  val keyword = "java"
  val results: List<NoteHolder>
  val queryTime =
    measureTimeMillis {
      results = query(notes, keyword)
    }
  println("--------------------------------------------------------------------------------")
  println("Querying by keyword '$keyword' took $queryTime milliseconds")
  println("Found ${results.size} markdown files containing the keyword '$keyword'.")
  timingList.add("Querying by keyword took $queryTime milliseconds")
}

private fun queryExampleWithDateRanges(notes: List<NoteHolder>) {
  val gteStamp = Instant.parse("2023-08-01T05:16:09.047Z").toEpochMilli()
  val lteStamp = Instant.parse("2024-08-01T05:16:09.047Z").toEpochMilli()
  val keyword = "java"

  val results: List<NoteHolder>
  val queryTime =
    measureTimeMillis {
      results = queryWithDateRange(notes, keyword, gteStamp, lteStamp)
    }
  println("--------------------------------------------------------------------------------")
  val msg = "Querying by date range and keyword '$keyword' took $queryTime milliseconds"
  println(msg)
  println("Found ${results.size} files modified after ${Instant.ofEpochMilli(gteStamp)}.")
  timingList.add(msg)
}

fun defaultMain() {
  val notes = indexExample("/Users/nkondrat/dendron_ws/public")

  queryExample(notes)
  queryExampleWithDateRanges(notes)

  println("--------------------------------------------------------------------------------")
  timingList.forEach { println(it) }
}

fun main() {
  defaultMain()
}
