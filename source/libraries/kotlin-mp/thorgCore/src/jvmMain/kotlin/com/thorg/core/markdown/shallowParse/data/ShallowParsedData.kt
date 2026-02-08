package com.thorg.core.markdown.shallowParse.data

import com.asgard.core.serialization.yaml.InternalYamlMap
import kotlinx.serialization.Serializable

/**
 * Refer to [[com.thorg.core.markdown.shallowParse.NoteShallowParserL1]] for more info on shallow parsing. */
@Serializable
data class ShallowParsedData(
  val fileNameWithoutExtension: String,
  val fileNameWithExtension: String,
  val fullFilePath: String,
  /**
   * Raw Front matter string.
   *
   * TODO: Consider removing this completely. The downside of keeping this and the
   * [frontMatterMap] is that it increases the chance of only the map being updated
   * in case of copying this data.
   * */
  val frontMatterRaw: String,
  val frontMatterMap: InternalYamlMap,

  /** Front Matter title. */
  val fmTitle: String?,

  /** Front Matter 'desc' (description) field.
   *
   *  This is an optional field as we don't see 'description' in Front matter to be a required value.*/
  val fmDesc: String?,

  /** Front Matter id.
   *
   *  This is the main id of the note. It should be globally unique value.*/
  val fmId: String,

  /** OS filesystem last modified time as millis since epoch.
   *
   *  This is the actual file modification time from the filesystem.
   *  Used for determining when the note was last updated and for
   *  startup speed up to only re-index files that have changed since last
   *  startup.
   *
   *  Also note, this value in memory can easily go stale as a file can be modified
   *  underneath us without us knowing about it. So we must be careful fully expecting
   *  this value to be up to date.
   *  */
  val osUpdatedMillis: Long,
  val fileNameWithoutExtensionLowercase: String,

  /**
   *  Note name of parent note if parent exists.
   *
   *  When parent does not exist this value is null.
   *
   *  This value will be used to tie together parent and children notes.
   *
   *  Example:
   *  - h1.h2.h3 -> h1.h2
   *  - h1.h2 -> h1
   *  - h1 -> null
   *
   *  To be able to perform look up by titles:
   *  We want to extract the parent note name during our initial parsing since we
   *  need to know the parent notes prior to doing look up indexing. We want to know
   *  parent notes since to be able to add parent titles within the look-up index.
   *  So that look up can be performed by titles.
   *  */
  val parentNoteNameLowercase: String?,

  /**
   * NOTE: only use this through the [[com.thorg.core.data.Note]] interface, so that
   * we have flexibility to change how we read the file content later.
   *
   * #tag.optimization-candidate: We are reading the entire file instead of reading line by line
   * some initial benchmarking around this did not show much of a difference, further testing
   * will be required prior to optimizing this.
   *
   * For now will take the simplification to also get the content of the file from
   * shallow parsed data since we have read in the file text here already. We can revisit
   * how we get the raw content later as this implementation should be mostly abstracted
   * by the Note interface and hence we should have the flexibility to change this later. */
  val noteEntireTextRaw: String,

  /** Markdown content without FrontMatter */
  var markdownContentRaw: String,
)
