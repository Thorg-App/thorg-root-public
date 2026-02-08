package com.asgard.core.annotation

/**
 * [Anchor Point](thorg://notes/2qsy1nd578d1e9np9wmptxe)
 * */
@Target(
  AnnotationTarget.FUNCTION,
  AnnotationTarget.CLASS,
  AnnotationTarget.FILE,
  AnnotationTarget.PROPERTY,
  AnnotationTarget.CONSTRUCTOR,
  AnnotationTarget.EXPRESSION,
)
@Retention(AnnotationRetention.SOURCE)
annotation class AnchorPoint(
  val id: String,
) {
  companion object {
    /** Prefix that anchor point identifiers are expected to have
     * anchor_point.<GUID> */
    const val ANCHOR_POINT_ID_PREFIX = "anchor_point"
  }
}
