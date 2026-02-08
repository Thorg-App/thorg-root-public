package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.util.verifyInNonReleaseIsLowercase

/** Utility class for [Fully Qualified Note Name](thorg://notes/bciwunu0tizpfjz7y661o1l) */
object FullyQualifiedNameUtil {
  // TODO: [Support Windows Path Files](thorg://notes/zbh6q5q1ur5x7fwugeze5kj)
  fun combine(
    vaultNameLowercase: String,
    noteNameLowercase: String,
  ): String {
    verifyInNonReleaseIsLowercase(vaultNameLowercase)
    verifyInNonReleaseIsLowercase(noteNameLowercase)

    return "$vaultNameLowercase/$noteNameLowercase"
  }
}
