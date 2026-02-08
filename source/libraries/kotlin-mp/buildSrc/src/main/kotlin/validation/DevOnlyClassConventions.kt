package validation

/**
 * See diagram of how dev-only files are validated:
 * [dev_only](thorg://notes/ev3z4v8v2rcy9geqbx0ke68)
 *
 * Note reference:
 * [Dev-Only syntax in code](thorg://notes/s01irsox4lqcqo3il4sojl4)
 *
 * Kotlin files used for development/testing only are allowed to live in the `thorg-root` repository so long as they
 * meet the conventions outlined in this class.
 *
 * We expect to have some classes throughout the project which should only be included in debug builds. These classes
 * assist as stepping-stones towards a complete build. For example, if I create an `EncryptedReadWriter` interface to
 * pass into a module handling private SSH key storage, I might initially implement only a `PlaintextReadWriter` to
 * implement the interface and test the module. This plaintext implementation should never be included in
 * a release build.
 *
 * Such a class as `PlaintextReadWriter` should follow the package conventions outlined in this class.
 */

class DevOnlyClassConventions {
  companion object {
    /**
     * Classes which should only be included in debug builds must include ".dev_only." in their package name.
     * This can be neither the first nor the last part of the package name.
     * For example, `com.asgard.dev_only.utils.DebugUtils` is valid (assuming DebugUtils is a class).
     *
     * `dev_only.com.asgard.utils.DebugUtils` is not valid.
     */
    val devOnlyPackageRegex = Regex(".*dev_only.*")

    /**
     * Classes which should only be included in debug builds must be in a directory named "dev_only",
     * or a subdirectory of a directory named dev_only. Matching the [devOnlyPackageRegex] convention should
     * naturally follow this directory structure.
     */
    val devOnlySubDir = "dev_only"
  }
}
