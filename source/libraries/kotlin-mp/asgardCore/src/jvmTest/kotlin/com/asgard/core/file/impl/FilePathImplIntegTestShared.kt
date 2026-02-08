package com.asgard.core.file.impl

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.AsgardPathException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.FileExtension
import com.asgard.core.file.FilePath
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.system
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.file.iDontExist
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CancellationException
import java.nio.file.Files
import java.nio.file.Paths

/**
 * Data class containing OS-specific path values for FilePathImpl tests.
 *
 * By parameterizing these values, we can run the same test logic for both
 * Unix-like and Windows environments without duplicating test code.
 */
data class OsPathTestData(
  /** The OS this test data is for */
  val os: SimplifiedOS,
  /** Path separator for this OS (e.g., "/" or "\") */
  val sep: String,
  /** Root path for this OS (e.g., "/" or "C:\") */
  val root: String,
  /** A temp directory path that exists on this OS */
  val tmpDir: String,
  /** Example absolute path with a file (e.g., "/tmp/foo.txt" or "C:\temp\foo.txt") */
  val absFilePath: String,
  /** Example absolute path with a directory (e.g., "/tmp/foo" or "C:\temp\foo") */
  val absDirPath: String,
  /** Non-parent path for relativeTo() test (e.g., "/hi" or "C:\hi") */
  val nonParentPath: String,
  /** Path that escapes base during resolve (e.g., "$tmpDir/../outside" result) */
  val escapeResolvePath: String,
  /** A second root for Windows (e.g., "D:\") or same as root for Unix */
  val altRoot: String = root,
) {
  /** Join paths using this OS's separator */
  fun join(vararg parts: String): String = parts.joinToString(sep)

  /** Create absolute path from tmpDir + relative parts */
  fun tmpPath(vararg parts: String): String = if (parts.isEmpty()) tmpDir else "$tmpDir$sep${parts.joinToString(sep)}"
}

/**
 * Creates Unix-like OS test data.
 *
 * @param tmpDir The actual temp directory to use (typically from getTmpDirRootCanonical())
 */
fun createUnixyTestData(tmpDir: String): OsPathTestData {
  val parentOfTmp = tmpDir.substringBeforeLast("/")
  return OsPathTestData(
    os = SimplifiedOS.Unixy,
    sep = "/",
    root = "/",
    tmpDir = tmpDir,
    absFilePath = "$tmpDir/foo.txt",
    absDirPath = "$tmpDir/foo",
    nonParentPath = "/hi",
    escapeResolvePath = "$parentOfTmp/outside",
  )
}

/**
 * Creates Windows OS test data.
 */
fun createWindowsTestData(): OsPathTestData =
  OsPathTestData(
    os = SimplifiedOS.Windows,
    sep = "\\",
    root = "C:\\",
    tmpDir = "C:\\temp",
    absFilePath = "C:\\temp\\foo.txt",
    absDirPath = "C:\\temp\\foo",
    nonParentPath = "C:\\hi",
    escapeResolvePath = "C:\\outside",
    altRoot = "D:\\",
  )

/**
 * Shared test definitions for FilePathImpl.
 *
 * This function contains all the test logic parameterized by OS-specific path values.
 * It should be called from OS-specific test classes.
 */
@OptIn(ExperimentalKotest::class)
suspend fun DescribeSpecContainerScope.filePathImplSharedTests(data: OsPathTestData) {
  val sep = data.sep
  val root = data.root
  val tmpDir = data.tmpDir

  describe("resolveStrictlyPrefixed() tests") {
    it("WHEN path is tmpDir and resolve is foo${sep}bar.txt THEN returns tmpDir${sep}foo${sep}bar.txt") {
      val rootPath = filePath(tmpDir)
      val result = rootPath.resolveStrictlyPrefixed(filePath("foo${sep}bar.txt"))
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo${sep}bar.txt"
    }

    if (data.os == SimplifiedOS.Windows) {
      it("WHEN path is C:\\temp and resolve is an absolute path D:\\etc\\hosts THEN returns path prefixed under C:\\temp") {
        val rootPath = filePath("C:\\temp")
        val subPath = filePath("D:\\etc\\hosts")

        shouldThrow<Exception> {
          rootPath.resolveStrictlyPrefixed(subPath)
        }.message shouldContain "Sub path must be relative"
      }
    } else {
      it("WHEN path is tmpDir and resolve is etc/hosts THEN returns tmpDir/etc/hosts") {
        val rootPath = filePath(tmpDir)
        val result = rootPath.resolveStrictlyPrefixed(filePath("etc/hosts"))
        result.absoluteNormalizedPathStr shouldBe "$tmpDir/etc/hosts"
      }
    }

    it("WHEN path is tmpDir and resolve is '.' THEN returns tmpDir") {
      val rootPath = filePath(tmpDir)
      val result = rootPath.resolveStrictlyPrefixed(filePath("."))
      result.absoluteNormalizedPathStr shouldBe tmpDir
    }

    it("WHEN path is tmpDir${sep}foo and resolve is '..' THEN returns tmpDir") {
      val rootPath = filePath("${tmpDir}${sep}foo")
      val result = rootPath.resolveStrictlyPrefixed(filePath(".."))
      result.absoluteNormalizedPathStr shouldBe tmpDir
    }

    it("WHEN path is root and resolve is 'foo' THEN returns root${sep}foo") {
      val rootPath = filePath(root)
      val result = rootPath.resolveStrictlyPrefixed(filePath("foo"))
      val expected = if (root.endsWith(sep)) "${root}foo" else "${root}${sep}foo"
      result.absoluteNormalizedPathStr shouldBe expected
    }

    it("WHEN path is tmpDir and resolve is '..${sep}outside' THEN escapes base path") {
      val rootPath = filePath(tmpDir)
      val result = rootPath.resolveStrictlyPrefixed(filePath("..${sep}outside"))
      result.absoluteNormalizedPathStr shouldBe data.escapeResolvePath
    }

    it("WHEN resolving with a String subPath THEN behaves same as FilePath subPath") {
      val rootPath = filePath(tmpDir)
      val result = rootPath.resolveStrictlyPrefixed("foo${sep}bar.txt")
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo${sep}bar.txt"
    }

    if (data.os == SimplifiedOS.Windows) {
      it("WHEN resolving with forward slashes THEN normalizes to backslashes") {
        val rootPath = filePath("C:\\temp")
        val result = rootPath.resolveStrictlyPrefixed("foo/bar.txt")
        result.absoluteNormalizedPathStr shouldBe "C:\\temp\\foo\\bar.txt"
      }

      it("WHEN path is C:\\temp and resolve (string) is an absolute path C:\\etc\\hosts THEN throw") {
        val rootPath = filePath("C:\\temp")
        shouldThrow<Exception> {
          rootPath.resolveStrictlyPrefixed("C:\\etc\\hosts")
        }.message shouldContain "Sub path must be relative"
      }
    } else {
      it("WHEN path is tmpDir and resolve (string) is etc/hosts THEN returns tmpDir/etc/hosts") {
        val rootPath = filePath(tmpDir)
        val result = rootPath.resolveStrictlyPrefixed("etc/hosts")
        result.absoluteNormalizedPathStr shouldBe "$tmpDir/etc/hosts"
      }
    }

    it("WHEN subPath contains spaces THEN returns path with spaces preserved") {
      val rootPath = filePath(tmpDir)
      val result = rootPath.resolveStrictlyPrefixed(filePath("my file.txt"))
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}my file.txt"
    }
  }

  describe("relativeTo() tests") {
    it("WHEN path is tmpDir${sep}foo.txt AND parentPath is tmpDir THEN returns foo.txt") {
      val path = "${tmpDir}${sep}foo.txt"
      val fp = filePath(path)
      val result = fp.relativeTo(filePath(tmpDir))
      result.relativeNormalizedPathStr shouldBe "foo.txt"
    }

    it("WHEN path is tmpDir${sep}foo.txt AND parentPath is tmpDir$sep THEN returns foo.txt") {
      val path = "${tmpDir}${sep}foo.txt"
      val fp = filePath(path)
      val result = fp.relativeTo(filePath("${tmpDir}$sep"))
      result.relativeNormalizedPathStr shouldBe "foo.txt"
    }

    it("WHEN parent path is not parent path THEN throw") {
      val path = "${data.nonParentPath}${sep}foo.txt"
      val fp = filePath(path)

      val exception =
        shouldThrow<Exception> {
          fp.relativeTo(filePath(tmpDir))
        }

      exception.message shouldContain "does not start with parent path"
    }

    it("WHEN path is identical to parentPath THEN throws") {
      val path = "${tmpDir}${sep}foo"
      val filePathInstance = filePath(path)
      shouldThrow<AsgardPathException> {
        filePathInstance.relativeTo(filePath(path))
      }.message shouldContain ("parent path is identical")
    }

    it("WHEN parentPath is root THEN returns path without leading separator") {
      val path = "${tmpDir}${sep}foo.txt"
      val filePathInstance = filePath(path)
      val result = filePathInstance.relativeTo(filePath(root))
      val expected =
        if (data.os == SimplifiedOS.Windows) {
          "temp${sep}foo.txt"
        } else {
          tmpDir.removePrefix("/") + "/foo.txt"
        }
      result.relativeNormalizedPathStr shouldBe expected
    }

    it("WHEN path is ${root}foo and parentPath is root THEN returns foo") {
      val pathStr = if (root.endsWith(sep)) "${root}foo" else "${root}${sep}foo"
      filePath(pathStr).relativeTo(filePath(root)).relativeNormalizedPathStr shouldBe "foo"
    }

    it("WHEN path and parentPath both have trailing separators and are otherwise identical THEN throws") {
      shouldThrow<AsgardPathException> {
        filePath("${tmpDir}${sep}foo$sep").relativeTo(filePath("${tmpDir}${sep}foo$sep")).relativeNormalizedPathStr
      }.message shouldContain ("parent path is identical")
    }

    it("WHEN path has trailing separator and parentPath does not, and are otherwise identical THEN throws") {
      shouldThrow<AsgardPathException> {
        filePath("${tmpDir}${sep}foo$sep").relativeTo(filePath("${tmpDir}${sep}foo")).relativeNormalizedPathStr
      }.message shouldContain ("parent path is identical")
    }
  }

  describe("parent() tests") {
    it("WHEN path is tmpDir${sep}foo.txt THEN returns tmpDir") {
      val fp = filePath("${tmpDir}${sep}foo.txt")
      val result = fp.parent()
      result!!.absoluteNormalizedPathStr shouldBe tmpDir
    }

    it("WHEN path is tmpDir${sep}foo THEN returns tmpDir") {
      val fp = filePath("${tmpDir}${sep}foo")
      val result = fp.parent()
      result!!.absoluteNormalizedPathStr shouldBe tmpDir
    }

    it("WHEN path is tmpDir THEN returns its parent") {
      val fp = filePath(tmpDir)
      val result = fp.parent()
      if (data.os == SimplifiedOS.Windows) {
        result!!.absoluteNormalizedPathStr shouldBe root
      } else {
        val expectedParent =
          java.nio.file.Paths
            .get(tmpDir)
            .parent
            ?.toString() ?: "/"
        result!!.absoluteNormalizedPathStr shouldBe expectedParent
      }
    }

    it("WHEN path is root THEN returns null") {
      val fp = filePath(root)
      val result = fp.parent()
      result shouldBe null
    }

    it("WHEN path has trailing separator THEN returns parent without trailing separator") {
      val fp = filePath("${tmpDir}${sep}foo$sep")
      val result = fp.parent()
      result!!.absoluteNormalizedPathStr shouldBe tmpDir
    }
  }

  describe("absolutePath") {
    describe("WHEN constructed with relative path") {
      val currentWorkingDir = system().getPropertyOrThrow("user.dir")

      it("THEN return absolute path with no dots") {
        val fp = filePath("foo")
        fp.absoluteNormalizedPathStr shouldBe "${currentWorkingDir}${sep}foo"
      }

      it("THEN return absolute path for single dot") {
        val fp = filePath(".${sep}foo")
        fp.absoluteNormalizedPathStr shouldBe "${currentWorkingDir}${sep}foo"
      }

      it("THEN return absolute path for single set of double dots") {
        val fp = filePath(".${sep}foo$sep..${sep}foo")
        fp.absoluteNormalizedPathStr shouldBe "${currentWorkingDir}${sep}foo"
      }
    }

    describe("WHEN constructed with absolute path") {
      it("THEN return absolute path") {
        val path = "${tmpDir}${sep}foo"
        val fp = filePath(path)
        fp.absoluteNormalizedPathStr shouldBe path
      }

      it("THEN return absolute path with single dot normalized") {
        val fp = filePath("${tmpDir}$sep.${sep}foo")
        fp.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
      }

      it("THEN return absolute path with double dots normalized") {
        val fp = filePath("${tmpDir}${sep}foo$sep..${sep}foo")
        fp.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
      }
    }
  }

  describe("contains()") {
    it("WHEN path contains str THEN return true") {
      val fp = filePath("${tmpDir}${sep}foo")
      fp.contains("foo") shouldBe true
    }

    it("WHEN path does not contain str THEN return false") {
      val fp = filePath("${tmpDir}${sep}foo")
      fp.contains("bar") shouldBe false
    }

    it("WHEN search string is empty THEN return true (as per String.contains behavior)") {
      filePath("${tmpDir}${sep}foo").contains("") shouldBe true
    }

    it("WHEN path is current dir (normalized to '.') AND search string is not empty THEN return false") {
      filePath(".").contains("bar") shouldBe false
    }

    it("WHEN search string is longer than path THEN return false") {
      filePath(tmpDir).contains("${tmpDir}${sep}foo") shouldBe false
    }

    it("WHEN path is root and search string is root THEN return true") {
      filePath(root).contains(root) shouldBe true
    }

    it("WHEN path is root and search string is 'a' THEN return false") {
      filePath(root).contains("a") shouldBe false
    }

    it("contains() should be case-sensitive") {
      val fp = filePath("${tmpDir}${sep}FooBar")
      fp.contains("foobar") shouldBe false
      fp.contains("FooBar") shouldBe true
    }

    if (data.os == SimplifiedOS.Windows) {
      it("WHEN path contains backslash THEN can search for it") {
        val fp = filePath("C:\\temp\\foo")
        fp.contains("\\") shouldBe true
      }
    }
  }

  describe("name() tests") {
    it("when not root") {
      val fp = filePath("${tmpDir}${sep}foo.txt")
      fp.name shouldBe "foo.txt"
    }

    it("When ends with trailing separator") {
      val fp = filePath("${tmpDir}${sep}foo$sep")
      fp.name shouldBe "foo"
    }

    it("when root") {
      val fp = filePath(root)
      fp.name shouldBe root
    }

    it("WHEN path is relative without directory THEN returns file name") {
      val fp = filePath("foo.txt")
      fp.name shouldBe "foo.txt"
    }

    it("WHEN path has multiple consecutive dots THEN returns name with dots") {
      val fp = filePath("${tmpDir}${sep}file...txt")
      fp.name shouldBe "file...txt"
    }
  }

  describe("stripOutermostExtension() tests") {
    it("WHEN path is tmpDir${sep}foo.txt THEN returns tmpDir${sep}foo") {
      val fp = filePath("${tmpDir}${sep}foo.txt")
      val result = fp.stripOutermostExtension()
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
    }

    it("WHEN path is tmpDir${sep}foo.txt.bar THEN returns tmpDir${sep}foo.txt") {
      val fp = filePath("${tmpDir}${sep}foo.txt.bar")
      val result = fp.stripOutermostExtension()
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo.txt"
    }

    it("WHEN path is tmpDir${sep}foo THEN return tmpDir${sep}foo") {
      val fp = filePath("${tmpDir}${sep}foo")
      val result = fp.stripOutermostExtension()
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
    }

    describe("hidden files and stripOutermostExtension()") {
      describe("GIVEN file WITHOUT extra extension") {
        it("[Fully resolved] tmpDir$sep.bashrc -> tmpDir$sep.bashrc") {
          filePath("${tmpDir}$sep.bashrc").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "${tmpDir}$sep.bashrc"
        }

        it("[Relative only] .bashrc -> .bashrc") {
          filePath(".bashrc").stripOutermostExtension().relativeNormalizedPathStr shouldBe ".bashrc"
        }
      }

      describe("GIVEN file WITH extra extension") {
        it("[Fully resolved] tmpDir$sep.bashrc.sh -> tmpDir$sep.bashrc") {
          filePath("${tmpDir}$sep.bashrc.sh").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "${tmpDir}$sep.bashrc"
        }

        it("[Relative only] .bashrc.sh -> .bashrc") {
          filePath(".bashrc.sh").stripOutermostExtension().relativeNormalizedPathStr shouldBe ".bashrc"
        }
      }
    }

    it("WHEN path ends with a dot (e.g. tmpDir${sep}foo.) THEN returns path without the trailing dot") {
      filePath("${tmpDir}${sep}foo.").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
    }

    it("WHEN path is root THEN returns root") {
      filePath(root).stripOutermostExtension().absoluteNormalizedPathStr shouldBe root
    }

    it("WHEN path is tmpDir${sep}file..txt THEN stripOutermostExtension returns tmpDir${sep}file.") {
      filePath("${tmpDir}${sep}file..txt").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}file."
    }

    it("WHEN directory has dot but filename does not THEN returns path unchanged") {
      filePath("$tmpDir.dir${sep}file").stripOutermostExtension().absoluteNormalizedPathStr shouldBe "$tmpDir.dir${sep}file"
    }
  }

  describe("toFile() tests") {
    it("return a file with expected path") {
      val path = "${tmpDir}${sep}foo.txt"
      val fp = filePath(path)
      val result = fp.toFile()
      result.absoluteNormalizedPathStr shouldBe path
    }
  }

  describe("addExtension() tests") {
    it("WHEN path is tmpDir${sep}foo.txt AND extensionToAdd is bar THEN returns tmpDir${sep}foo.txt.bar") {
      val fp = filePath("${tmpDir}${sep}foo.txt")
      val result = fp.addExtension("bar")
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo.txt.bar"
    }

    it("WHEN extension starts with . THEN throw") {
      val fp = filePath("${tmpDir}${sep}foo")

      val exception =
        shouldThrow<Exception> {
          fp.addExtension(".txt")
        }

      exception.message shouldContain "extensionToAdd cannot start with dot"
    }

    it("WHEN extension empty THEN throw") {
      val fp = filePath("${tmpDir}${sep}foo.txt")

      val exception =
        shouldThrow<Exception> {
          fp.addExtension("")
        }

      exception.message shouldContain "extensionToAdd cannot be empty"
    }

    it("WHEN path has no extension (e.g. tmpDir${sep}foo) AND extensionToAdd is txt THEN returns tmpDir${sep}foo.txt") {
      val fp = filePath("${tmpDir}${sep}foo")
      val result = fp.addExtension("txt")
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo.txt"
    }

    it("WHEN path ends with a dot (e.g. tmpDir${sep}foo.) AND extensionToAdd is txt THEN returns tmpDir${sep}foo..txt") {
      filePath("${tmpDir}${sep}foo.").addExtension("txt").absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo..txt"
    }

    it("WHEN path is root AND extensionToAdd is txt THEN throws exception") {
      val exception =
        shouldThrow<AsgardVerifyException> {
          filePath(root).addExtension("txt")
        }
      exception.message shouldContain "Cannot add extension to root path"
    }

    it("WHEN adding extension using FileExtension object THEN behaves the same as String extension") {
      val fp = filePath("${tmpDir}${sep}file")
      val fileExtension = FileExtension.TXT
      val result = fp.addExtension(fileExtension)
      result.absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}file.txt"
    }

    it("WHEN adding extension using FileExtension THEN original stays unchanged") {
      val baseDir = if (data.os == SimplifiedOS.Windows) "C:\\a" else "/a"
      val orig = FilePathFactory.createPath(baseDir, "b")
      val updated = orig.addExtension(FileExtension.TXT)
      orig.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
      updated.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b.txt"
    }
  }

  describe("isRoot property tests") {
    it("WHEN path is root THEN isRoot should be true") {
      filePath(root).isRoot shouldBe true
    }
    if (data.os == SimplifiedOS.Windows) {
      it("WHEN path is D:\\ THEN isRoot should be true") {
        filePath("D:\\").isRoot shouldBe true
      }
    }
    it("WHEN path is tmpDir THEN isRoot should be false") {
      filePath(tmpDir).isRoot shouldBe false
    }
    it("WHEN path is relative (foo) THEN isRoot should be false") {
      filePath("foo").isRoot shouldBe false
    }
  }

  describe("isAbsolute property tests") {
    it("WHEN path is root THEN isAbsolute should be true") {
      filePath(root).isAbsolute shouldBe true
    }
    it("WHEN path is tmpDir THEN isAbsolute should be true") {
      filePath(tmpDir).isAbsolute shouldBe true
    }
    it("WHEN path is tmpDir${sep}foo.txt THEN isAbsolute should be true") {
      filePath("${tmpDir}${sep}foo.txt").isAbsolute shouldBe true
    }
    it("WHEN path is relative (foo) THEN isAbsolute should be false") {
      filePath("foo").isAbsolute shouldBe false
    }
    it("WHEN path is relative (foo${sep}bar) THEN isAbsolute should be false") {
      filePath("foo${sep}bar").isAbsolute shouldBe false
    }
    it("WHEN path is relative with .$sep (.${sep}foo) THEN isAbsolute should be false") {
      filePath(".${sep}foo").isAbsolute shouldBe false
    }
    it("WHEN path is relative with ..$sep (..${sep}foo) THEN isAbsolute should be false") {
      filePath("..${sep}foo").isAbsolute shouldBe false
    }
    it("WHEN path is . THEN isAbsolute should be false") {
      filePath(".").isAbsolute shouldBe false
    }
    it("WHEN path is .. THEN isAbsolute should be false") {
      filePath("..").isAbsolute shouldBe false
    }

    if (data.os == SimplifiedOS.Windows) {
      it("WHEN path is C:/ THEN isAbsolute should be true") {
        filePath("C:/").isAbsolute shouldBe true
      }
      it("WHEN path is D:\\ THEN isAbsolute should be true") {
        filePath("D:\\").isAbsolute shouldBe true
      }
      it("WHEN path is D:/temp THEN isAbsolute should be true") {
        filePath("D:/temp").isAbsolute shouldBe true
      }
      it("WHEN path is E:\\users\\document.txt THEN isAbsolute should be true") {
        filePath("E:\\users\\document.txt").isAbsolute shouldBe true
      }
      it("WHEN path is C: (drive letter with colon but no separator) THEN isAbsolute should be false") {
        filePath("C:").isAbsolute shouldBe false
      }
      it("WHEN path is c:/ (lowercase drive letter with forward slash) THEN isAbsolute should be true") {
        filePath("c:/").isAbsolute shouldBe true
      }
      it("WHEN path is c:\\ (lowercase drive letter with backslash) THEN isAbsolute should be true") {
        filePath("c:\\").isAbsolute shouldBe true
      }
      it("WHEN path is c:/temp (lowercase drive letter with path) THEN isAbsolute should be true") {
        filePath("c:/temp").isAbsolute shouldBe true
      }
    }
  }

  describe("equality tests") {
    it("WHEN path strings are equal THEN return true") {
      val path1 = "${tmpDir}${sep}foo.txt"
      val path2 = "${tmpDir}${sep}foo.txt"
      val filePath1 = filePath(path1)
      val filePath2 = filePath(path2)
      filePath1 shouldBe filePath2
    }

    it("WHEN path strings are not equal THEN return false") {
      val path1 = "${tmpDir}${sep}foo.txt"
      val path2 = "${tmpDir}${sep}bar.txt"
      val filePath1 = filePath(path1)
      val filePath2 = filePath(path2)
      filePath1 shouldNotBe filePath2
    }

    it("WHEN path objects are equal THEN return true") {
      val path1 = "${tmpDir}${sep}foo.txt"
      val filePath1 = filePath(path1)
      val filePath2 = filePath1
      filePath1 shouldBe filePath2
    }
  }

  describe("verifyExists() tests") {
    it("WHEN path exists THEN return path") {
      val tempDir = Files.createTempDirectory("verifyExistsTest").toString()
      val fp = filePath(tempDir)
      try {
        val result = fp.verifyExists()
        result shouldBe fp
      } finally {
        Paths.get(tempDir).toFile().deleteRecursively()
      }
    }

    it("WHEN path does not exist THEN throw") {
      val path =
        if (data.os == SimplifiedOS.Windows) {
          "C:\\temp\\i-definitely-dont-exist-12345"
        } else {
          FilePath.iDontExist().absoluteNormalizedPathStr
        }
      val fp = filePath(path)

      val exception =
        shouldThrow<Exception> {
          fp.verifyExists()
        }

      exception.message shouldContain "Path does not exist"
    }

    it("WHEN path points to an existing file THEN returns path") {
      val tempDirForVerify = Files.createTempDirectory("filePathVerifyExists").toString()
      try {
        val existingFileForVerify =
          filePath(Files.createTempFile(Paths.get(tempDirForVerify), "verifyFile", ".txt").toString())
        val result = existingFileForVerify.verifyExists()
        result shouldBe existingFileForVerify
      } finally {
        Paths.get(tempDirForVerify).toFile().deleteRecursively()
      }
    }
  }

  describe("isHidden property tests") {
    val homePath = if (data.os == SimplifiedOS.Windows) "C:\\Users\\user" else "/home/user"

    it("WHEN path name starts with a dot (e.g. .bashrc) THEN isHidden should be true") {
      filePath("${homePath}$sep.bashrc").isHidden shouldBe true
      filePath(".config").isHidden shouldBe true
    }

    it("WHEN path name does not start with a dot THEN isHidden should be false") {
      filePath("${homePath}${sep}document.txt").isHidden shouldBe false
      filePath("myFile").isHidden shouldBe false
    }

    it("WHEN path name is a dot THEN isHidden should be false") {
      filePath(".").isHidden shouldBe false
      filePath("${homePath}$sep.").isHidden shouldBe false
    }

    it("WHEN path name is two dots THEN isHidden should be false") {
      filePath("..").isHidden shouldBe false
      filePath("${homePath}$sep..").isHidden shouldBe false
    }

    it("WHEN a directory component starts with a dot but not the file name THEN isHidden should be false") {
      filePath("${homePath}$sep.config${sep}file.txt").isHidden shouldBe false
    }

    it("WHEN path is root THEN isHidden should be false") {
      filePath(root).isHidden shouldBe false
    }

    it("WHEN path name starts with multiple dots (e.g. ..file) THEN isHidden should be true") {
      filePath("..file").isHidden shouldBe true
      filePath("${tmpDir}$sep..file").isHidden shouldBe true
    }
  }

  describe("relativeNormalizedPathStr property tests") {
    val currentWorkingDir = system().getPropertyOrThrow("user.dir")

    it("WHEN constructed with a simple relative path THEN return normalized relative path") {
      filePath("foo${sep}bar.txt").relativeNormalizedPathStr shouldBe "foo${sep}bar.txt"
    }

    it("WHEN constructed with a relative path needing normalization (..$sep) THEN return normalized relative path") {
      filePath("foo${sep}baz$sep..${sep}bar.txt").relativeNormalizedPathStr shouldBe "foo${sep}bar.txt"
    }

    it("WHEN constructed with an absolute path THEN return the absolute path") {
      filePath("${tmpDir}${sep}foo.txt").relativeNormalizedPathStr shouldBe "${tmpDir}${sep}foo.txt"
    }

    it("WHEN constructed with an absolute path needing normalization THEN return normalized absolute path") {
      filePath("${tmpDir}$sep.${sep}foo$sep..${sep}bar.txt").relativeNormalizedPathStr shouldBe "${tmpDir}${sep}bar.txt"
    }

    it("WHEN constructed with '..' THEN return '..'") {
      filePath("..").relativeNormalizedPathStr shouldBe ".."
    }

    it("WHEN path is root THEN relativeNormalizedPathStr should be root") {
      filePath(root).relativeNormalizedPathStr shouldBe root
    }

    if (data.os == SimplifiedOS.Unixy) {
      it("WHEN path is '.' THEN relativeNormalizedPathStr should be '.'") {
        filePath(".").relativeNormalizedPathStr shouldBe "."
      }
    }
  }

  describe("toDirectory() tests") {
    it("return a Directory with expected path") {
      val pathStr = "${tmpDir}${sep}someDir"
      val fp = filePath(pathStr)
      val result = fp.toDirectory()
      result.absoluteNormalizedPathStr shouldBe pathStr
    }

    it("WHEN path represents a file THEN toDirectory() still returns a Directory object with that path") {
      val pathStr = "${tmpDir}${sep}someFile.txt"
      val fp = filePath(pathStr)
      val result = fp.toDirectory()
      result.absoluteNormalizedPathStr shouldBe pathStr
    }
  }

  describe("exists() tests") {
    it("WHEN path points to an existing file THEN returns true") {
      val tempDir = Files.createTempDirectory("filePathTestExists").toString()
      try {
        val existingFilePath = filePath(Files.createTempFile(Paths.get(tempDir), "existingFile", ".txt").toString())
        existingFilePath.exists() shouldBe true
      } finally {
        Paths.get(tempDir).toFile().deleteRecursively()
      }
    }

    it("WHEN path points to an existing directory THEN returns true") {
      val tempDir = Files.createTempDirectory("filePathTestExists").toString()
      try {
        val existingDirPath = filePath(Files.createTempDirectory(Paths.get(tempDir), "existingDir").toString())
        existingDirPath.exists() shouldBe true
      } finally {
        Paths.get(tempDir).toFile().deleteRecursively()
      }
    }

    it("WHEN path does not exist THEN returns false") {
      val tempDir = Files.createTempDirectory("filePathTestExists").toString()
      try {
        val nonExistingPath = filePath("$tempDir${sep}nonExistingFile.txt")
        nonExistingPath.exists() shouldBe false
      } finally {
        Paths.get(tempDir).toFile().deleteRecursively()
      }
    }

    it("WHEN path is root (which usually exists) THEN returns true") {
      filePath(root).exists() shouldBe true
    }
  }

  describe("verifyDoesNotExists() tests") {
    it("WHEN path does not exist THEN returns path") {
      val tempDirVerifyNotExist = Files.createTempDirectory("filePathVerifyNotExist").toString()
      try {
        val nonExistingPath = filePath("$tempDirVerifyNotExist${sep}i-really-dont-exist.dat")
        val result = nonExistingPath.verifyDoesNotExists()
        result shouldBe nonExistingPath
      } finally {
        Paths.get(tempDirVerifyNotExist).toFile().deleteRecursively()
      }
    }

    it("WHEN path points to an existing file THEN throw") {
      val tempDirVerifyNotExist = Files.createTempDirectory("filePathVerifyNotExist").toString()
      try {
        val existingFile = filePath(Files.createTempFile(Paths.get(tempDirVerifyNotExist), "existing", ".txt").toString())
        val exception =
          shouldThrow<AsgardBaseException> {
            existingFile.verifyDoesNotExists()
          }
        exception.message shouldBe "Path already exists"
        exception.values.any { it.value == existingFile.absoluteNormalizedPathStr } shouldBe true
      } finally {
        Paths.get(tempDirVerifyNotExist).toFile().deleteRecursively()
      }
    }

    it("WHEN path points to an existing directory THEN throw") {
      val tempDirVerifyNotExist = Files.createTempDirectory("filePathVerifyNotExist").toString()
      try {
        val existingDir = filePath(Files.createTempDirectory(Paths.get(tempDirVerifyNotExist), "existingDir").toString())
        val exception =
          shouldThrow<AsgardBaseException> {
            existingDir.verifyDoesNotExists()
          }
        exception.message shouldBe "Path already exists"
        exception.values.any { it.value == existingDir.absoluteNormalizedPathStr } shouldBe true
      } finally {
        Paths.get(tempDirVerifyNotExist).toFile().deleteRecursively()
      }
    }
  }

  describe("FilePathImpl constructor and normalization edge cases") {
    val currentWorkingDir = system().getPropertyOrThrow("user.dir")

    it("WHEN constructed with multiple separators THEN they are normalized to a single separator") {
      filePath("${tmpDir}${sep}${sep}${sep}foo${sep}${sep}bar.txt").absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo${sep}bar.txt"
      filePath("foo${sep}${sep}${sep}bar").absoluteNormalizedPathStr shouldBe "${currentWorkingDir}${sep}foo${sep}bar"
    }

    it("WHEN constructed with trailing separators (and not root) THEN they are removed from absoluteNormalizedPathStr") {
      filePath("${tmpDir}${sep}foo$sep").absoluteNormalizedPathStr shouldBe "${tmpDir}${sep}foo"
      filePath(root).absoluteNormalizedPathStr shouldBe root
    }

    if (data.os == SimplifiedOS.Windows) {
      it("WHEN constructed with forward slashes THEN they are normalized to backslashes") {
        filePath("C:/temp/foo.txt").absoluteNormalizedPathStr shouldBe "C:\\temp\\foo.txt"
      }

      it("WHEN constructed with mixed slashes THEN they are normalized to backslashes") {
        filePath("C:\\temp/foo\\bar.txt").absoluteNormalizedPathStr shouldBe "C:\\temp\\foo\\bar.txt"
      }
    }
  }

  describe("FilePathFactory.createPath() tests") {
    val baseDir = if (data.os == SimplifiedOS.Windows) "C:\\a" else "/a"

    it("WHEN single path THEN returns expected path") {
      val fp = FilePathFactory.createPath(baseDir)
      fp.absoluteNormalizedPathStr shouldBe baseDir
    }

    it("WHEN multiple paths THEN joins them correctly") {
      val fp = FilePathFactory.createPath(baseDir, "b")
      fp.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
    }

    it("WHEN suffixed and prefixed THEN normalizes slashes") {
      val fp = FilePathFactory.createPath("${baseDir}$sep", "${sep}b")
      fp.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
    }

    it("WHEN current directory THEN strip the current dir") {
      val baseDirB = if (data.os == SimplifiedOS.Windows) "C:\\b" else "/b"
      val fp = FilePathFactory.createPath(baseDirB, ".${sep}a")
      fp.absoluteNormalizedPathStr shouldBe "${baseDirB}${sep}a"
    }
  }

  describe("filePath() with multiple paths tests") {
    val baseDir = if (data.os == SimplifiedOS.Windows) "C:\\a" else "/a"
    val baseDirB = if (data.os == SimplifiedOS.Windows) "C:\\b" else "/b"

    it("WHEN single path with .$sep THEN place it into current working dir") {
      val fp = filePath(".${sep}a")
      fp.absoluteNormalizedPathStr shouldBe system().getPropertyOrThrow("user.dir") + "${sep}a"
    }

    it("WHEN single path without slash THEN make it a relative path") {
      val fp = filePath("a")
      fp.relativeNormalizedPathStr shouldBe "a"
    }

    it("WHEN single absolute path THEN returns as is") {
      val fp = filePath(baseDir)
      fp.absoluteNormalizedPathStr shouldBe baseDir
    }

    it("WHEN multiple paths THEN joins them") {
      val fp = filePath(baseDir, "b")
      fp.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
    }

    it("WHEN suffixed and prefixed THEN normalizes") {
      val fp = filePath("${baseDir}$sep", "${sep}b")
      fp.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
    }

    it("WHEN has trailing slash on single path THEN clean it up") {
      val fp = filePath("${baseDir}$sep")
      fp.absoluteNormalizedPathStr shouldBe baseDir
    }

    it("WHEN has trailing slash on second arg THEN clean it up") {
      val fp = filePath(baseDir, "b$sep")
      fp.absoluteNormalizedPathStr shouldBe "${baseDir}${sep}b"
    }

    it("WHEN current directory with multiple args THEN strip the current dir") {
      val fp = filePath(baseDirB, ".${sep}a")
      fp.absoluteNormalizedPathStr shouldBe "${baseDirB}${sep}a"
    }
  }

  describe("hashCode() tests") {
    it("WHEN two FilePath objects are equal THEN their hashCodes must be equal") {
      val pathStr = "${tmpDir}${sep}foo" + "${sep}bar.txt"
      val filePath1 = filePath(pathStr)
      val filePath2 = filePath("${tmpDir}${sep}foo${sep}bar.txt")

      (filePath1 == filePath2) shouldBe true
      filePath1.hashCode() shouldBe filePath2.hashCode()
    }

    describe("WHEN raw paths are different but normalize to the same absolute path") {
      val currentWorkingDir = system().getPropertyOrThrow("user.dir")
      val filePath1 = filePath("some${sep}dir$sep..${sep}file.txt")
      val filePath2 = filePath("${currentWorkingDir}${sep}some${sep}file.txt")

      it("Absolute paths should be equal") {
        filePath1.absoluteNormalizedPathStr shouldBe filePath2.absoluteNormalizedPathStr
      }

      it("Hash codes should be equal") {
        filePath1.hashCode() shouldBe filePath2.hashCode()
      }

      it("Equality should be true") {
        (filePath1 == filePath2) shouldBe true
      }
    }

    it("WHEN two FilePath objects are not equal THEN their hashCodes might be different (though not guaranteed)") {
      val filePath1 = filePath("${tmpDir}${sep}foo.txt")
      val filePath2 = filePath("${tmpDir}${sep}bar.txt")

      (filePath1 == filePath2) shouldBe false
      filePath1.hashCode() shouldNotBe filePath2.hashCode()
    }
  }

  if (data.os == SimplifiedOS.Windows) {
    describe("Windows-specific: different drive letters") {
      it("WHEN paths are on different drives THEN they are not equal") {
        val filePath1 = filePath("C:\\temp\\foo.txt")
        val filePath2 = filePath("D:\\temp\\foo.txt")
        filePath1 shouldNotBe filePath2
      }

      it("WHEN path is on D:\\ drive THEN parent of D:\\ is null") {
        filePath("D:\\").parent() shouldBe null
      }

      it("WHEN path is on D:\\ drive THEN name returns D:\\") {
        filePath("D:\\").name shouldBe "D:\\"
      }
    }
  }
}
