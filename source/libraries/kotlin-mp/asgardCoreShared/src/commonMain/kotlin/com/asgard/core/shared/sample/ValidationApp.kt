package com.asgard.core.shared.sample

import asgard.core.shared.annotation.OmniExport
import com.asgard.core.shared.JsValidationHelper

/**
 * Exported functions from asgardCoreShared that can be called from external JavaScript/TypeScript.
 *
 * This demonstrates:
 * 1. Kotlin/JS can export functions for use in HTML/JavaScript/TypeScript
 * 2. CommonMain code is accessible from exported functions
 * 3. TypeScript definitions are automatically generated for all @OmniExport functions
 *
 * To run:
 *   ./gradlew asgardCoreShared:jsBrowserDevelopmentRun
 *
 * Then open http://localhost:8081 in your browser.
 *
 * TypeScript definitions are generated at:
 * - ${THORG_KOTLIN_MP_ROOT:?}/build/js/packages/ThorgKotlinMP-asgardCoreShared/kotlin/ThorgKotlinMP-asgardCoreShared.d.ts
 */

/**
 * DO NOT REMOVE THIS FILE WITHOUT CHECKING that the sample script
 * [validate_jsBrowserDevelopmentRun_sh](thorg://notes/p5tv3zd0i7n9zs0l7j79b5i)
 * continues to work fine.
 *
 * Get validation message from commonMain code.
 * This function is exported via @OmniExport and can be called from external JavaScript/TypeScript.
 *
 * @return Validation message demonstrating that shared Kotlin code is working
 */
@OmniExport
fun getValidationMessage(): String = JsValidationHelper.getValidationMessage()

// PetOwner.kt
@OmniExport
data class PetOwner(
  val ownerName: String,
  val petV2s: Array<PetV2>,
) {
  fun feedAllPets(): String =
    petV2s.joinToString("\n") { pet ->
      "I am in kotlin Feeding pet=[${pet.name}] [${pet.makeSound()}]"
    }
}
