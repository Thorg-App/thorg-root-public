package com.asgard.core.file.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.*
import com.asgard.core.util.verify
import java.nio.file.Paths

class FilePathImpl
  constructor(
    override val rawPathStr: String,
  ) : AbstractFilePath(rawPathStr) {
    override fun parent(): FilePath? {
      val nullableParent = Paths.get(this.absoluteNormalizedPathStr).parent ?: return null
      return FilePathImpl(nullableParent.toString())
    }

    override val canonical: String by lazy {
      // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v)
      this.toFile().toJavaFile().canonicalPath
    }

    override fun resolveStrictlyPrefixed(subPath: FilePath): FilePath {
      verify(!subPath.isAbsolute) {
        MessageWithValues(
          "Sub path must be relative, but was absolute",
          subPath.toVal(),
        )
      }

      return FilePathImpl(Paths.get(this.absoluteNormalizedPathStr, subPath.relativeNormalizedPathStr).toString())
    }

    override fun exists(): Boolean = Paths.get(this.absoluteNormalizedPathStr).toFile().exists()

    override fun verifyExists(): FilePath {
      verify(this.exists()) {
        MessageWithValues(
          "Path does not exist",
          Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
        )
      }

      return this
    }

    override fun verifyDoesNotExists(): FilePath {
      verify(!this.exists()) {
        MessageWithValues(
          "Path already exists",
          Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
        )
      }

      return this
    }

    override fun contains(str: String): Boolean = this.absoluteNormalizedPathStr.contains(str)

    override fun toString(): String = this.absoluteNormalizedPathStr
  }
