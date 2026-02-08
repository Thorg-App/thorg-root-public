package com.thorg.core.testutil.debug

import com.fasterxml.jackson.annotation.JsonAutoDetect
import com.fasterxml.jackson.annotation.PropertyAccessor
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper

private val mapper: ObjectMapper =
  jacksonObjectMapper()
    .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY) // Serialize all fields (including private)

/** [asjson](thorg://notes/28jzw48ox4qkpg04wziqfy2) */
fun asjson(obj: Any): String = mapper.writeValueAsString(obj)
