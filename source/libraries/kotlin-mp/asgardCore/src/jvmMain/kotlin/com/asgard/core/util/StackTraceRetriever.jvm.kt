package com.asgard.core.util

private var stackTraceRetriever: StackTraceRetriever? = null

/**
 * Expect declaration for platform-specific implementation.
 */
actual fun getStackTraceRetriever(): StackTraceRetriever {
  if (stackTraceRetriever == null) {
    stackTraceRetriever = StackTraceRetrieverImpl()
  }

  return stackTraceRetriever!!
}

class StackTraceRetrieverImpl : StackTraceRetriever {
  override fun getStackTrace(): List<StackTraceElementInfo> {
    val allStackTrace = Throwable().stackTrace

    // Filter out the retriever class itself
    val filteredStackTrace =
      allStackTrace.dropWhile {
        it.className == this::class.java.name || it.methodName == "getStackTrace"
      }

    return filteredStackTrace.map { element ->
      StackTraceElementInfo(
        className = element.className,
        methodName = element.methodName,
        fileName = element.fileName,
        lineNumber = element.lineNumber,
      )
    }
  }
}
