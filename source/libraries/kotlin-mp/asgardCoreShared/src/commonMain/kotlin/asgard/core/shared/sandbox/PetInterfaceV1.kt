package asgard.core.shared.sandbox

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@OptIn(ExperimentalJsExport::class)
@JsExport
interface PetInterfaceV1 {
  fun makeSound(): String
}
