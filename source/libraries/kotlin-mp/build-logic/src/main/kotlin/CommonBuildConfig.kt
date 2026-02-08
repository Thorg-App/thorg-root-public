object CommonBuildConfig {
  object Coverage {
    /**
     * This field will contain patterns of classes that are excluded from
     * the coverage report.
     *
     * Relevant documentation at
     * https://github.com/Kotlin/kotlinx-kover/blob/v0.7.0-Alpha/docs/migration-to-0.7.0.md
     */
    val EXCLUDED_CLASSES = listOf("*Constants*")
  }

  object Os {
    private val osName: String = System.getProperty("os.name").lowercase()

    val isWindows: Boolean = osName.contains("win")
    val isUnix: Boolean = !isWindows
  }
}
