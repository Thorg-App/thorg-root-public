package com.thorg.core.testutil.debug

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/**
 * Serialize object to JSON and copy to clipboard.
 *
 * [copy](thorg://notes/q3sgpz28c1j9s66osy7wep9)
 * */
fun copy(obj: Any): String {
  val str = asjson(obj)

  val clipboard = Toolkit.getDefaultToolkit().systemClipboard
  val selection = StringSelection(str)
  clipboard.setContents(selection, null)

  return "Copied to clipboard: $str" // Return the string after copying
}
