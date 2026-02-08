package com.thorg.core.markdown.impl.flexmark.data.definition

import com.thorg.core.markdown.parse.data.Anchor
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiLink
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiTag
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.reflect.KClass

data class ExpectedWikiLinkData(
  /**
   * [[link-1#header-1]] -> link-1#header-1
   * [[alias-1|link-1#header-1]] -> link-1#header-1
   * */
  val link: String = "",
  /**
   * [[link-1#header-1]] -> link-1 */
  val pageRef: String,
  /**
   *  [[link-1#header-1]] -> header-1 */
  val anchorRef: String = "",
  val anchorType: Anchor.Type = Anchor.Type.REGULAR,
  /**
   *  [[alias-1|link-1]] -> alias-1 */
  val alias: String = "",
  val nodeType: KClass<out WikiNode> = WikiLink::class,
) {
  fun assertMatches(actual: WikiNode) {
    if (actual::class != nodeType) {
      actual::class shouldBe nodeType
    }

    withClue("expected wiki-link.pageRef to match") {
      actual.pageRef.toString() shouldBe this.pageRef
    }

    withClue("expected wiki-link.anchorRef to match") {
      val actualAnchorRef = actual.anchorRef?.toString() ?: ""

      actualAnchorRef shouldBe this.anchorRef
    }

    if (this.anchorRef.isNotEmpty()) {
      withClue("expected wiki-link.anchorRef.type to match") {
        actual.anchorRef?.type shouldBe this.anchorType
      }
    }

    withClue("expected wiki-link.link to match") {
      actual.link.toString() shouldBe this.link
    }

    withClue("expected wiki-link.text (alias) to match") {
      actual.alias.toString() shouldBe this.alias
    }
  }

  companion object {
    fun tag(name: String): ExpectedWikiLinkData =
      ExpectedWikiLinkData(
        nodeType = WikiTag::class,
        alias = "#$name",
        link = "tags.$name",
        pageRef = "tags.$name",
      )

    fun wikiLink(name: String): ExpectedWikiLinkData =
      ExpectedWikiLinkData(
        nodeType = WikiLink::class,
        alias = "",
        link = name,
        pageRef = name,
      )
  }
}
