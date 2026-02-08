package com.thorg.server.util.formats.freemind.style.data

import com.thorg.server.util.formats.freemind.format.data.EdgeStyle

data class NodeStyle(
  val backgroundColor: String,
  val textColor: String,
  val edgeStyle: EdgeStyle,
  val fontStyle: FontStyle,
)
