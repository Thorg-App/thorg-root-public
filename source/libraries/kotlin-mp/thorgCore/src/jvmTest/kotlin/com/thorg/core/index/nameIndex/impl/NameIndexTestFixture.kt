package com.thorg.core.index.nameIndex.impl

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.test.mock.Mocker
import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.data.core.vault.impl.VaultImpl
import com.thorg.core.index.NoteIdIndexImpl
import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.mutate.impl.NoteFileWriterImpl
import com.thorg.core.mutate.newNote.NewNoteFactory
import com.thorg.core.mutate.newNote.impl.NewNoteFactoryImpl
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import com.thorg.core.visitHistory.VisitHistoryCacheReader
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl

/**
 * Shared test fixture for Phase 3 name index logic tests.
 *
 * Constructs internal infrastructure (RawLogic, Logger, AdditionLogic, DeletionLogic, UpdateLogic)
 * and provides a [NewNoteFactoryImpl] for creating real [Note] objects without file IO.
 *
 * Follows the pattern established in [com.thorg.core.index.nameIndex.NoteNameIndexDirectTest].
 */
internal class NameIndexTestFixture(
  outFactory: OutFactory,
) {
  val testVault =
    VaultImpl(
      directory = directory(filePath("test", "vault").absoluteNormalizedPathStr),
      outFactory = outFactory,
    )

  private val out = outFactory.getOutForClass(NameIndexTestFixture::class)
  val logger = Logger(out)

  // We need a NoteNameIndex (even if it's separate from our rawLogic) so that
  // NoteSupportProviders can be created. StubNoteImpl.create requires it.
  private val noteIdIndex = NoteIdIndexImpl()
  private val linkIndexBundle =
    LinkIndexBundle(
      OutgoingLinksIndex.standard(noteIdIndex, outFactory),
      IncomingBacklinksIndex.standard(noteIdIndex, outFactory),
      UnresolvedLinksIndex.standard(),
    )
  private val linkIndex = LinkIndex.standard(linkIndexBundle, outFactory)
  private val contextResolver = ContextResolver.standard(outFactory)
  private val visitHistoryCacher: VisitHistoryCacheReader = Mocker.mock<VisitHistoryCacheReader>(relaxed = true)

  private val noteSupportProvidersWithoutNameIndex =
    NoteSupportProvidersWithoutNameIndex(
      contextResolver = contextResolver,
      linkIndex = linkIndex,
      visitHistoryCacher,
    )

  // A real NoteNameIndex to back the NoteSupportProviders (needed for stub creation).
  // Exposed for tests that verify the public NoteNameIndex API (e.g. updateIndexWithNotes).
  val noteNameIndex = NoteNameIndex.standard(outFactory, noteSupportProvidersWithoutNameIndex)

  val noteSupportProviders =
    NoteSupportProviders.create(
      noteNameIndex,
      noteSupportProvidersWithoutNameIndex,
    )

  // RawLogic: the central index data structure under test
  val nameToNoteListMap = NameToNoteListMapImpl()
  val childrenOfNoteNameIndex = NameToNoteListMapImpl()

  val rawLogic =
    RawLogic(
      nameToNoteListMap,
      childrenOfNoteNameIndex,
      logger,
      noteSupportProviders,
    )

  val unexpectedSignaller = NoteNameIndexUnexpectedSignaller(out)

  val additionLogic = AdditionLogic(rawLogic)
  val deletionLogic = DeletionLogic(rawLogic, unexpectedSignaller, outFactory)
  val updateLogic = UpdateLogic(rawLogic, logger)

  // NewNoteFactory for creating real Note objects without file IO
  private val yamlMapper = yamlMapper()
  private val noteFileWriter = NoteFileWriterImpl()
  private val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker = RecentlyCreatedNoteTrackerImpl.create()
  val newNoteFactory =
    NewNoteFactory.standard(
      outFactory,
      yamlMapper,
      noteFileWriter,
      noteSupportProviders,
      recentlyCreatedNoteTracker,
    ) as NewNoteFactoryImpl

  /** Create a real Note in memory (no file IO) within the test vault. */
  fun makeNote(noteName: String): Note =
    newNoteFactory.createNewNoteWithoutSavingToFile(
      noteName = noteName,
      rawNoteContent = "test-content",
      optionalFrontMatter = FrontMatter.empty(),
      vault = testVault,
    )

  /** Convenience: get the direct index entries for a lowercase note name. */
  fun directIndexFor(lowercaseNoteName: String): MutableList<Note>? =
    rawLogic.getFromDirectIndex(lowercaseNoteName)

  /** Convenience: get the children index entries for a lowercase parent name. */
  fun childrenIndexFor(lowercaseParentName: String): MutableList<Note>? =
    rawLogic.getFromChildIndex(lowercaseParentName)
}
