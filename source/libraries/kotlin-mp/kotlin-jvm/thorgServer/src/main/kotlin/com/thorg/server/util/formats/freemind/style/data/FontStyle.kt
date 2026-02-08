package com.thorg.server.util.formats.freemind.style.data

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty

data class FontStyle(
  @JacksonXmlProperty(isAttribute = true, localName = "NAME")
  val name: String,
  @JacksonXmlProperty(isAttribute = true, localName = "SIZE")
  val size: Int,
)
