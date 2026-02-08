package com.asgard.core.thorgSpecific.data

import com.asgard.core.AsgardConstants
import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.text.parse.wordsplitter.splitWord
import com.asgard.core.text.parse.wordsplitter.toSpaceSeparatedSentence
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * This class is to contain THORG documentation note ids.
 *
 * The main reason for this enumeration rather than using the note ids directly
 * is to be able to easily validate that we actually have the expected referenced notes
 * accessible. (Such as protection from misspellings of ids or missing publishing notes).
 *
 * The enumeration name should not matter, but is nice to give some reasonable name.
 *
 * Related note: thorg://notes/5vg4nixa5w5r1cgw93m8czx/
 * */
enum class ThorgDocNoteId(
  val noteId: String,
) : AsgardSerializable {
  NoteNameMustHaveMarkdownExtension("2em4b4u06nb3sb979653kz0"),
  NoteMustHaveFrontMatter("ezbbhbn8i8thheiak1ng2vq"),
  NoteFrontMatterMustHaveValidId("638jn1w6ns8ptmqzkqvycmg"),
  NoteFrontMatterMustHaveRequiredDates("rxwo7pbp9hc91p97s3a930t"),
  NoteFrontMatterMustHaveDatesInMillisSinceEpoch("ggp4sgqb41rij5hksimi31k"),
  NoteDoc("fbwwxkfauliirpv2lngiztg"),

  /** [[ tm.doc.note.name ]] */
  NoteName("0j9jbeegeekkgh3facwp5tq"),

  /** [[ tm.doc.note.children ]] */
  NoteChildren("yipo2qru40ug8bsmnc8svzq"),

  /** [[ tm.doc.note.parents ]] */
  NoteParents("3md78ksd9svi0d0eqde310y"),

  /** [[ tm.doc.note.stub ]] */
  NoteStub("dnlltvp0top7xbckks6bikx"),

  /**
   * Note connector in Bundle.
   *
   * What are note connectors in bundle? Let's say we have the
   * following notes in the bundle:
   * ```
   * a1
   * a1.a2.A3-1
   * a1.a2.A3-2
   * ```
   *
   * The `a1.a2` is the connector note. Connector could be a stub or a real note.
   * The most important distinctions are that the connector note:
   * 1) is not part of the original notes that are bundled.
   * 2) does connect the original notes that are bundled.
   * */
  NoteConnectorInBundle("ixsw1r23lg9pc4lkr19f94s"),

  Vault("3l69532jaroa8rtzdquul3l"),

  Workspace("37fx82rdmgup4t2m3bdz145"),

  ThorgServerPortFile("b707frllp0tl4z1k4s03h2z"),
  AnchorPointFrontmatterFormat("wvmsb1n61d92qychfjdy8y3"),
  IncreaseInotifyLimitOnLinux("t9e0crt9sqcmwd5gprn802d"),

  VisitHistoryFileLocation("cqgcad6pqaiwysbesyijq4n"),

  /** [Thorg - Submit Git Hub Issue](https://notes.thorg.app/notes/fsiqfbxjwrby10oh77rnkbb) */
  SubmitAnIssue("fsiqfbxjwrby10oh77rnkbb"),
  ;

  override fun toJson(): String =
    ThorgDocNoteIdSerializable(
      conciseTitle(),
      noteId,
    ).toJson()

  override fun toString(): String = "${this.name}(noteId='$noteId')"

  fun formatAsMarkdownLink(): String = "[${conciseTitle()}](${AsgardConstants.Documentation.WEB_NOTE_ID_PREFIX}$noteId)"

  private fun conciseTitle(): String = this.name.splitWord().toSpaceSeparatedSentence()
}

/**
 * Note the following fields. Should be taken with CARE and must serialize
 * into [conciseTitle] and [noteId] exactly. As the client code that reads
 * logs will expect them to be so.
 *  - [ThorgDocNoteIdSerializable.conciseTitle]
 *  - [ThorgDocNoteIdSerializable.noteId]
 *
 * See [SERVER_DOC_NOTE_ID (ValType)](thorg://notes/2eezkrybzpjize3tij0uf5s)
 * for more info.
 *  */
@AnchorPoint("anchor_point.E6b1qfIcbbbyWZVMlhcuDuTh.E")
@Serializable
data class ThorgDocNoteIdSerializable(
  @SerialName("conciseTitle")
  val conciseTitle: String,
  @SerialName("noteId")
  val noteId: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}

fun ThorgDocNoteId.toVal(description: String? = null): Val =
  Val(
    this,
    ValType.SERVER_DOC_NOTE_ID,
    description,
  )
