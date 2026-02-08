package com.asgard.testTools.extensionMethods

import com.asgard.core.file.File
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.verify
import java.nio.file.Files
import java.nio.file.Paths

/**
 * Sets the file as hidden in an OS-appropriate way.
 *
 * On Windows, sets the `dos:hidden` file attribute.
 * On Unix-like systems, this is a no-op since hidden files are determined by dot-prefix naming.
 */
fun File.setHiddenForCurrentOS() {
  when (SimplifiedOS.get()) {
    SimplifiedOS.Unixy -> {
      verify(
        name.startsWith("."),
        "On Unix-like systems, files are considered hidden if their names start with a dot ('.'). " +
          "Cannot set hidden attribute for file: $absoluteNormalizedPathStr",
      )
    }

    SimplifiedOS.Windows -> {
      Files.setAttribute(Paths.get(absoluteNormalizedPathStr), "dos:hidden", true)
    }
  }
}
