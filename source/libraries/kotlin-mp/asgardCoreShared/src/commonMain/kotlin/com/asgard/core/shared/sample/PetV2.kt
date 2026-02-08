package com.asgard.core.shared.sample

import asgard.core.shared.annotation.OmniExport

/** This is doc of petv2 */
@OmniExport
abstract class PetV2 {
  abstract val name: String

  /** this is doc of make sound defined in kotlin */
  abstract fun makeSound(): String
}
