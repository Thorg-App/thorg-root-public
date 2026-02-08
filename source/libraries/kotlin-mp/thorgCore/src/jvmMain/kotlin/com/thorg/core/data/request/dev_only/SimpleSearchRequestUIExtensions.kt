package com.thorg.core.data.request.dev_only

import com.thorg.core.data.core.dev_only.ThorgServerPort
import com.thorg.core.data.request.SimpleSearchRequestUI

/** Use case isolate some test case search request for troubleshooting
 *
 * Example code:
 *
 * ```
 * fun main(args: Array<String>) {
 *   println(SimpleSearchRequestUI("wedsddfxc").toCurl())
 * }
 * ```
 *
 * Assigning the port to test data server by default as when we are transferring
 * SimpleSearchRequestUI to curl command, we are likely troubleshooting tests
 * and want to use test data server instance.
 * */
fun SimpleSearchRequestUI.toCurl(port: ThorgServerPort = ThorgServerPort.TEST_DATA): String {
  val json = this.toJson()

  // TODO: document DRY violation/OR refactor.
  // low risk as this is dev_only extension method.
  return "curl --request POST http://localhost:${port.port}/notes/get/by-search --header \"Content-Type: application/json\" --silent --data '$json'"
}
