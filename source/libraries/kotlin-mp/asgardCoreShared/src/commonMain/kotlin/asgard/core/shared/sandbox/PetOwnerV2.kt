package asgard.core.shared.sandbox

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@OptIn(ExperimentalJsExport::class)
@JsExport
class PetOwnerV2(
  private val pet: PetInterfaceV2,
) {
  fun playWithPet(): String = "KOTLIN code, calling: " + pet.makeSound()
}
