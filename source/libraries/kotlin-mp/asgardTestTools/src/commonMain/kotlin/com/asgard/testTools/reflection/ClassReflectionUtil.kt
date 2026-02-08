package com.asgard.testTools.reflection

import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties

data class Field<T>(
  val name: String,
  val value: T?,
)

inline fun <reified T> Any.getFieldsOfType(): List<Field<T>> =
  this::class
    .memberProperties
    .filter { prop -> prop.returnType.classifier == T::class }
    .map { prop ->
      @Suppress("UNCHECKED_CAST")
      Field(
        name = prop.name,
        value = (prop as KProperty1<Any, T?>).get(this),
      )
    }
