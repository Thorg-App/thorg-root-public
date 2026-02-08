package com.thorg.devCli.shellWrapped

import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.thorgServerClient.GetNotesClientFactory
import com.thorg.serverInterface.data.request.GetDescendentsByIdApiRequest
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

class HiGetDescendentsMain

fun main(args: Array<String>) {
  // Use the OutFactory from DevCliFactory
  val outFactory = DevCliFactory.outFactory
  val out = outFactory.getOutForClass(HiGetDescendentsMain::class)

  val notesClient = GetNotesClientFactory(outFactory).noteGetClient()

  runBlocking {
    val response =
      notesClient.getDescendentsById(
        GetDescendentsByIdApiRequest(
          id = "kylwufw1nph00po4f83wzn5",
        ),
      )

    println(response)

    exitProcess(0)
  }
}
