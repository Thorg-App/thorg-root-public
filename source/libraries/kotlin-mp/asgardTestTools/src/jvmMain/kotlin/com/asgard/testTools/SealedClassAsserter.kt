package com.asgard.testTools

import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

class SealedClassAsserter {
  companion object {
    fun assertAllChildClassesAreSerializable(sealedClass: KClass<*>) {
      require(sealedClass.isSealed) {
        "Class [${sealedClass.simpleName}] is not a sealed class"
      }

      val childClasses = sealedClass.sealedSubclasses

      val nonSerializableClasses =
        childClasses.filterNot {
          it.isAnnotatedWith(Serializable::class)
        }

      if (nonSerializableClasses.isNotEmpty()) {
        val nonSerializableNames =
          nonSerializableClasses.joinToString(", ") { it.simpleName ?: "Unnamed class" }

        throw AssertionError(
          "The following subclasses of ${sealedClass.simpleName} are not @Serializable: [$nonSerializableNames]",
        )
      }
    }

    private fun KClass<*>.isAnnotatedWith(annotationClass: KClass<Serializable>): Boolean {
      // Check if the class is annotated with annotationClass
      return this.annotations.any { it.annotationClass == annotationClass }
    }
  }
}
