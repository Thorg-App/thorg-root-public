package asgard.core.shared.annotation

// TODO: MOVE out of asgardCoreShared into com.asgard... namespace

/**
 * [OmniExport](thorg://notes/0waam5yo866s6xgnyq5do8g)
 *
 * Omni: Something that can is meant to run on JS and the typical
 * kotlin-mp targets: JVM, IOS.
 *
 * Marks a declaration as exported for JS targets.
 * On non-JS platforms, this annotation has no effect.
 *
 * This annotation allows using JS export functionality in commonMain code.
 * On JS targets, it's a typealias to @JsExport. On other platforms, it's a no-op annotation.
 *
 * This is a workaround because @JsExport from kotlin.js was having issue
 * being used in kotlin commonMain and this also allows us avoid having to
 * put kotlin.js.ExperimentalJsExport to make intellij happy (even though
 * we have it in gradle already)
 *
 * Posted [stackoverflow question](https://stackoverflow.com/questions/79782181/why-cant-i-use-jsexport-in-commonmain-workaround-with-expect-actual-seems-to) on this.
 *
 * @AnchorPoint("anchor_point.VISPcuC6b2UBXaKvbG2vUpt5")
 */
@Retention(AnnotationRetention.BINARY)
expect annotation class OmniExport()
