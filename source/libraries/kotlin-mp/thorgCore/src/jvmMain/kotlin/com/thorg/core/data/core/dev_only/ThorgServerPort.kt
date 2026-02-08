package com.thorg.core.data.core.dev_only

enum class ThorgServerPort(
  val port: Int,
) {
  /**
   * [Default Thorg server port: 7567](thorg://notes/dug20uvoey7v436pjrjj43n)
   * */
  DEFAULT(7567),

  /** [port: 9289 (submodule test data port)](thorg://notes/1ypz2ilm72c8inq7h0sr81f) */
  TEST_DATA(9289),
}
