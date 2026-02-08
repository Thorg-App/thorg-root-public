package com.thorg.server.util.formats.freemind.format.data

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty

data class EdgeStyle(
  @JacksonXmlProperty(isAttribute = true, localName = "COLOR")
  val color: String,
  @JacksonXmlProperty(isAttribute = true, localName = "WIDTH")
  val width: Int,
)
