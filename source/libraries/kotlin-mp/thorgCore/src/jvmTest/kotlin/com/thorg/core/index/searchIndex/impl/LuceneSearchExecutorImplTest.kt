package com.thorg.core.index.searchIndex.impl

import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.test.mock.Mocker.Companion.verify
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.response.MatchType
import com.thorg.core.index.searchIndex.impl.data.IdAndScorePair
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.data.InnerSearchQuery
import com.thorg.core.index.searchIndex.impl.data.QueryWithMetadata
import com.thorg.core.testutil.TF
import io.kotest.matchers.collections.shouldContainExactly
import org.apache.lucene.document.Document
import org.apache.lucene.index.StoredFields
import org.apache.lucene.search.*
import org.apache.lucene.search.TotalHits.Relation
import kotlin.math.roundToInt

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(LuceneSearchExecutorImplTest::class)
}

data class MockDocInfo(
  val docId: Int,
  val noteId: String,
  val score: Float,
)

data class SearcherTestCase(
  val description: String,
  val info: List<MockDocInfo>,
  val expected: List<IdAndScorePair>,
)

class LuceneSearchExecutorImplTest :
  AsgardDescribeSpec({

    val testCases =
      listOf(
        SearcherTestCase(
          "Empty hits list returns empty result",
          emptyList(),
          emptyList(),
        ),
        SearcherTestCase(
          "Single hit returns single result",
          listOf(
            MockDocInfo(0, "note1", 0.5f),
          ),
          listOf(
            IdAndScorePair("note1", 0.5),
          ),
        ),
        SearcherTestCase(
          "Multiple search results",
          listOf(
            MockDocInfo(0, "note1", 0.5f),
            MockDocInfo(1, "note2", 0.6f),
            MockDocInfo(2, "note3", 0.7f),
          ),
          listOf(
            IdAndScorePair("note1", 0.5),
            IdAndScorePair("note2", 0.6),
            IdAndScorePair("note3", 0.7),
          ),
        ),
      )

    fun mockDocsForScoreDocs(
      mockDocInfo: List<MockDocInfo>,
      mockSearcher: IndexSearcher,
    ): List<ScoreDoc> {
      // Mock the new storedFields() API - create once for all documents
      val mockStoredFields = mock<StoredFields>()
      every { mockSearcher.storedFields() } returns mockStoredFields

      return mockDocInfo.map { info ->
        val mockDoc = mock<Document>()
        every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
        every { mockStoredFields.document(info.docId) } returns mockDoc

        ScoreDoc(info.docId, info.score)
      }
    }

    val mockSearcherManager = mock<SearcherManager>()
    val searcherUnderTest =
      LuceneSearchExecutorImpl(mockSearcherManager, TF.outFactory)

    describe("toIdScorePairs") {
      testCases.forEach { testCase ->
        it(testCase.description) {
          val mockSearcher = mock<IndexSearcher>()
          val mockDocs = mockDocsForScoreDocs(testCase.info, mockSearcher)
          // Lucene 9.x+ uses TotalHits instead of Long for the constructor
          val totalHits = TotalHits(testCase.info.size.toLong(), Relation.EQUAL_TO)
          val hits = TopDocs(totalHits, mockDocs.toTypedArray())
          val result = searcherUnderTest.toIdScorePairs(hits, mockSearcher)
          // Kotlin is being stubborn about casting floats to doubles that are different from expected only
          // ~10 decimals of precision. So we round the results to 4 decimals to avoid meaningless failed equality
          // checks.
          testCase.expected shouldContainExactly
            result.map {
              IdAndScorePair(it.id, (it.score * 10000.0).roundToInt() / 10000.0)
            }
        }
      }
    }

    describe("search") {
      it("acquires searcher before searching, and releases after") {
        val mockSearcher = mock<IndexSearcher>()
        every { mockSearcherManager.acquire() } returns mockSearcher
        every { mockSearcherManager.release(mockSearcher) } returns Unit
        // Lucene 9.x+ uses TotalHits instead of Long for the constructor
        val emptyTopDocs = TopDocs(TotalHits(0, Relation.EQUAL_TO), emptyArray())
        every { mockSearcher.search(any<Query>(), any<Int>()) } returns emptyTopDocs

        // Mock storedFields() for Lucene 10 (even though no results are returned, the API is called)
        val mockStoredFields = mock<StoredFields>()
        every { mockSearcher.storedFields() } returns mockStoredFields

        val mockQueryWithMetadata = mock<QueryWithMetadata>()
        every { mockQueryWithMetadata.value } returns mock<Query>()
        every { mockQueryWithMetadata.sort } returns null
        every { mockQueryWithMetadata.shouldKeepZeroScoreDocs } returns false

        searcherUnderTest.executeSearch(
          InnerSearchQuery(
            mockQueryWithMetadata,
            "metric",
            MatchType.SEARCH_KEYWORD,
            10,
          ),
          10,
        )
        verify({ mockSearcherManager.acquire() })
        verify({ mockSearcher.search(any<Query>(), any<Int>()) })
        verify({ mockSearcherManager.release(mockSearcher) })
      }
    }
  })
