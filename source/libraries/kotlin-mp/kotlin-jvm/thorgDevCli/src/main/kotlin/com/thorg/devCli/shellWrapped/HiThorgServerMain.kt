package com.thorg.devCli.shellWrapped

import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.thorgServerClient.GetNotesClientFactory
import com.thorg.serverInterface.data.request.ByExactNameApiRequest
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

class HiThorgServerMain

// Use the OutFactory from DevCliFactory
val outFactory = DevCliFactory.outFactory
val out = outFactory.getOutForClass(HiThorgServerMain::class)

fun main(args: Array<String>) {
  // Create the client through the factory
  val notesClient = GetNotesClientFactory(outFactory).noteGetClient()

  // Execute the search request for 'root' note
  runBlocking {
    out.info("Searching for 'root' note...")
    val response = notesClient.byExactName(ByExactNameApiRequest(noteName = "root"))

    out.info("Found ${response.notes.size} notes")

    response.notes.forEach { note ->
      out.info("Note: ${note.note.name}, ID: ${note.note.id}")
    }

    out.infoHighlight("DONE")

    exitProcess(0)
  }
}
