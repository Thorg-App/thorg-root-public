package com.thorg.core.index.searchIndex

import com.thorg.core.data.environment.directories.DirectoryLuceneIndex

interface IndexSearcherFactory {
  fun openSearcher(indexDir: DirectoryLuceneIndex): LuceneSearchExecutor
}
