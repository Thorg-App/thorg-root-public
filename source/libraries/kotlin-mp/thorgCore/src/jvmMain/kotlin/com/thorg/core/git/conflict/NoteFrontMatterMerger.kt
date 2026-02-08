package com.thorg.core.git.conflict

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.util.verify
import com.asgard.git.exception.AsgardGitCouldNotResolveConflictsException

class NoteFrontMatterMerger(
  private val ours: InternalYamlMap,
  private val theirs: InternalYamlMap,
  private val combinedKeys: Set<InternalYamlElement>,
) {
  fun combine(): InternalYamlMap {
    val combinedMap = mutableMapOf<InternalYamlElement, InternalYamlElement>()

    val updatedKey = InternalYamlLiteral("updated")

    combinedKeys.forEach { key ->
      run {
        verifyAtLeastOneSideHasValueForKey(key)

        val oursValue = ours.value[key]
        val theirsValue = theirs.value[key]

        // @Suppress("KotlinConstantConditions"):
        // 'oursValue == null' is guaranteed to true at (oursValue == null && theirsValue != null)
        // However, for readability, and to make code more maintainable (changes to the code
        // that could remove such guarantee), we are keeping the 'oursValue == null' check.
        @Suppress("KotlinConstantConditions")
        if (oursValue != null && theirsValue != null) {
          // Both have values:

          if (oursValue == theirsValue) {
            combinedMap[key] = oursValue
          } else {
            if (key == updatedKey) {
              // Compare 'updated' fields as numbers
              val oursUpdated = (oursValue as? InternalYamlLiteral)?.value?.toLongOrNull()
              val theirsUpdated = (theirsValue as? InternalYamlLiteral)?.value?.toLongOrNull()

              if (oursUpdated != null && theirsUpdated != null) {
                if (oursUpdated > theirsUpdated) {
                  combinedMap[key] = oursValue
                } else {
                  combinedMap[key] = theirsValue
                }
              } else {
                // Handle cases where one or both 'updated' values are not valid numbers
                throw AsgardGitCouldNotResolveConflictsException(
                  "Could not resolve conflict for 'updated' key: values are not comparable numbers.",
                  Val(key.toString(), ValType.NOTE_FRONT_MATTER_KEY),
                  Val(oursValue?.toString() ?: "null", ValType.NOTE_FRONT_MATTER_YAML_STRING),
                  Val(theirsValue?.toString() ?: "null", ValType.NOTE_FRONT_MATTER_YAML_STRING),
                )
              }
            } else {
              throw AsgardGitCouldNotResolveConflictsException(
                "Could not resolve conflicts for front matter key.",
                Val(key.toString(), ValType.NOTE_FRONT_MATTER_KEY),
                Val(oursValue.toString(), ValType.NOTE_FRONT_MATTER_YAML_STRING),
                Val(theirsValue.toString(), ValType.NOTE_FRONT_MATTER_YAML_STRING),
              )
            }
          }
        } else if (oursValue != null && theirsValue == null) {
          combinedMap[key] = oursValue
        } else if (oursValue == null && theirsValue != null) {
          combinedMap[key] = theirsValue
        } else {
          throw IllegalStateException("Should not be unreachable")
        }
      }
    }

    return InternalYamlMap(combinedMap)
  }

  private fun verifyAtLeastOneSideHasValueForKey(key: InternalYamlElement) {
    verify(!(ours.value[key] == null && theirs.value[key] == null)) {
      MessageWithValues(
        "Both ours and their value are null for front matter key.",
        Val(key.toString(), ValType.NOTE_FRONT_MATTER_KEY),
      )
    }
  }
}
