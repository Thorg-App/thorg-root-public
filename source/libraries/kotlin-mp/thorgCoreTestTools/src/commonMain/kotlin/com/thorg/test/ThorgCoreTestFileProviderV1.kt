package com.thorg.test

import com.asgard.core.file.Directory
import com.asgard.core.file.File

/** Simple interface for providing test files that are committed
 *  to this repository directly for testing purposes.
 *
 *  Later iterations of test files will use GIT to be able to
 *  capture particular scenarios of before and after.
 *
 *  This interface in particular is focused to power test files for thorgCore
 *  module. We can extract some general functionality later if needed.
 *  */
interface ThorgCoreTestFileProviderV1 {
  /**
   * @param folderName to create some organization of test files by
   * roughly what they are used for, such as 'basic_note_parsing'.
   * @param fileName file name without full path.*/
  fun getTestFile(
    folderName: String,
    fileName: String,
  ): File

  fun getTestFolder(folderName: String): Directory
}
