package com.asgardjvm.core.file

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardPathException
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.FilePathFactory
import java.net.URI

/**
 * Creates a [FilePath] from a [URI], ensuring it is a 'file' URI.
 *
 * This function checks if the URI scheme is 'file' (e.g., "file://...")
 * but does not verify if the file actually exists on the filesystem.
 *
 * @param uri The URI to convert.
 * @return A [FilePath] corresponding to the URI's path.
 * @throws AsgardPathException if the URI scheme is not 'file'.
 * */
fun filePath(uri: URI): FilePath {
  if (uri.scheme != "file") {
    throw AsgardPathException(
      MessageWithValues(
        "URI must be a file URI (start with 'file://') expected URI scheme=[file]",
        Val(uri.toString(), ValType.URI_USER_SPECIFIC, "invalid URI"),
        Val(uri.scheme, ValType.STRING_USER_AGNOSTIC, "actual_uri_scheme"),
      ),
    )
  }

  // The 'path' property of a file URI typically includes the leading slash,
  // which is handled correctly by the existing filePath factory.
  // Example: file:///tmp/foo.txt -> uri.path is "/tmp/foo.txt"
  return FilePathFactory.createPath(uri.path)
}
