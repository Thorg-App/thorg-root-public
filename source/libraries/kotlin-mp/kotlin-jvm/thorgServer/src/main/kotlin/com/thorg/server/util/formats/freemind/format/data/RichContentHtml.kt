package com.thorg.server.util.formats.freemind.format.data

class RichContentHtml(
  content: String,
) {
  val html: String

  init {
    html =
      """
      <html>
          <head></head>
          <body>
              $content
          </body>
      </html>
      """.trimIndent()
  }
}
