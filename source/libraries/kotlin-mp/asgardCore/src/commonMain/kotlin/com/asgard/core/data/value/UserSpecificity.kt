package com.asgard.core.data.value

/**
 * This class also needs to match
 * $THORG_ROOT/source/app/thorg-vscode/src/logging/data/UserSpecificity.ts
 * If you make updates to this class, instead of manually updating the Typescript class,
 * please consider implementing automation via:
 * [Sync Enum from Kotlin](thorg://notes/ggtbi59j7jlggyndkm6j6ol)
 */
enum class UserSpecificity {
  USER_SPECIFIC,

  /** For information that is user specific but is identifier like,
   *  as in not plain data. */
  USER_SPECIFIC_GUID_LIKE,

  /** This level of specificity is to be used for things like identifiers
   *  that are open to be editable by user which in typical scenarios will
   *  be user agnostic, however, there are cases when user can manually add
   *  user specific information into note id.
   *
   *  Or keys within front matter.
   *  */
  USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN,

  USER_AGNOSTIC,

  /** TODO: consider remap USER_AGNOSTIC to USER_NON_IDENTIFYING */
  USER_NON_IDENTIFYING,

  /** For information such as number of notes, how much user uses the app.
   *  Something that doesn't contain direct personal data. */
  USER_NON_IDENTIFYING_METADATA,
}
