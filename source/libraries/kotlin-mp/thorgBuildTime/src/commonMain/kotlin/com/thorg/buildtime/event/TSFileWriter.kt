package com.thorg.buildtime.event

import com.asgard.core.file.FilePath

/**
 * Note ref: [TSFileWriter-ref](thorg://notes/q49v36ns6s35728rdg6vtvi)'
 *
 * See diagram of intended usage:
 * [Sync Enum from Kotlin](thorg://notes/ggtbi59j7jlggyndkm6j6ol)
 */
interface TSFileWriter<T> {
  fun writeToFile(filePath: FilePath)

  fun addMembers(members: List<T>)
}
