package com.thorg.buildtime.event

import kotlin.reflect.KClass

interface TSFileWriterFactory {
  fun getTSFileWriterForClass(clazz: KClass<*>): TSFileWriter<*>
}
