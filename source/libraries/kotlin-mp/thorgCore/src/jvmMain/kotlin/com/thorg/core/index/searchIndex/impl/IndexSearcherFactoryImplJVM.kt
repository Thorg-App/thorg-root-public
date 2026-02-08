package com.thorg.core.index.searchIndex.impl

import com.asgard.core.file.toJavaPath
import com.asgard.core.out.OutFactory
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.IndexSearcherFactory
import com.thorg.core.index.searchIndex.LuceneSearchExecutor
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.search.SearcherManager
import org.apache.lucene.store.FSDirectory

class IndexSearcherFactoryImpl(
  private val outFactory: OutFactory,
) : IndexSearcherFactory {
  override fun openSearcher(indexDir: DirectoryLuceneIndex): LuceneSearchExecutor {
    // Open a reader to the directory
    val reader = DirectoryReader.open(FSDirectory.open(indexDir.toJavaPath()))
    // create a manager which IndexSearcherImpl uses to acquire an actual Lucene searcher object
    val searcherManager = SearcherManager(reader, null)
    // Create an IndexSearcher
    return LuceneSearchExecutorImpl(searcherManager, outFactory)
  }
}
