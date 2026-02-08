package com.thorg.server.util.formats.freemind.format.data

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty

/**
 * Represents rich content in FreeMind node.
 *
 * Example of 'richcontent' tag when we export a simple note from mindnode.
 * ```
 * <richcontent TYPE="NOTE">
 *     <html>
 *         <head></head>
 *         <body>
 *             Node_1-content-text
 *         </body>
 *     </html>
 * </richcontent>
 * ```
 */
class RichContent(
  content: String,
) {
  @JacksonXmlProperty(isAttribute = true, localName = "TYPE")
  val type: String = "NOTE"

  val html = RichContentHtml(content)
}
