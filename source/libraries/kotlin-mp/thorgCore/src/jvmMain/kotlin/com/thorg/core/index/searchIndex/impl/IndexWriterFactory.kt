package com.thorg.core.index.searchIndex.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.Directory
import com.asgard.core.file.toJavaPath
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.data.Indexable
import org.apache.lucene.index.IndexWriter
import org.apache.lucene.index.IndexWriterConfig
import org.apache.lucene.store.FSDirectory

interface IndexWriterFactory {
  /** Get index writer for directory. */
  suspend fun getIndexWriter(indexDirPath: Directory): IndexWriter

  companion object {
    fun getInstance(): IndexWriterFactory = IndexWriterFactoryImpl.getInstance()
  }
}

/** Simple factory that creates fresh IndexWriter instances - no caching needed. */
@ThreadSafe
private class IndexWriterFactoryImpl private constructor() : IndexWriterFactory {
  override suspend fun getIndexWriter(indexDirPath: Directory): IndexWriter = createWriter(indexDirPath)

  private fun createWriter(indexDirPath: Directory): IndexWriter {
    val analyzer =
      AnalyzerFactory
        .getInstance()
        .getAnalyzer(IndexDocumentFieldName.values() as Array<Indexable>)

    // Create a new index writer configuration
    val indexWriterConfig = IndexWriterConfig(analyzer)

    // Create a new index writer
    return IndexWriter(FSDirectory.open(indexDirPath.toJavaPath()), indexWriterConfig)
  }

  companion object {
    private val instance: IndexWriterFactoryImpl = IndexWriterFactoryImpl()

    fun getInstance(): IndexWriterFactoryImpl = instance
  }
}
