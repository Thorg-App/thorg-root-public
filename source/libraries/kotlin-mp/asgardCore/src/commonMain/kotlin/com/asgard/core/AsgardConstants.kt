package com.asgard.core

object AsgardConstants {
  object Documentation {
    val WEB_NOTE_ID_PREFIX = "https://notes.thorg.app/notes/"
  }

  /** These get rendered in typical console output.
   *
   *  Don't overdo Emoji's, but they could be helpful to bring attention to particular messages. */
  object Emojis {
    /** Symbol: 👍.
     *
     *  Note don't overdo happy emojis in logs, but they can be helpful to bring
     *  attention to some key checkpoints.
     * */
    const val THUMB_UP = "\uD83D\uDC4D"

    /** Symbol: ⚠️ */
    const val WARNING_SIGN = "⚠\uFE0F"

    /** Symbol: ✅ */
    const val GREEN_CHECKMARK = "✅"

    /** Symbol: ❌
     *
     *  This should really be blocking like ERROR level signal.*/
    const val RED_CROSS_MARK = "❌"
  }
}
