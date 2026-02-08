package com.thorg.server

object ServerConstants {
  /** Note when we truncate we will add another '...' chars so the final length could be a bit longer */
  val NOTE_PREVIEW_TRUNCATE_AFTER_X_CHARS = 1500

  /** Default file extensions */
  val KNOWN_CODE_AND_TEXT_EDITABLE_FILE_EXTENSIONS =
    setOf(
      "txt", // Text files
      "md", // Markdown files
      "java", // Java source files
      "kt", // Kotlin source files
      "js", // JavaScript files
      "html", // HTML files
      "css", // CSS stylesheets
      "xml", // XML files
      "json", // JSON files
      "jsonl", // JSONL files
      "yml", // YAML files
      "yaml", // Alternative YAML extension
      "ts", // TypeScript files
      "cpp", // C++ source files
      "hpp", // C++ header files
      "c", // C source files
      "h", // C header files
      "py", // Python scripts
      "sh", // Shell scripts
      "bat", // Batch files
      "sql", // SQL scripts
      "go", // Go source files
      "rs", // Rust source files
      "swift", // Swift source files
      "rb", // Ruby scripts
      "php", // PHP files
      "scala", // Scala source files
      "pl", // Perl scripts
      "r", // R scripts
      "groovy", // Groovy source files
      "m", // Objective-C source files
      "cs", // C# source files
      "vb", // Visual Basic files
      "erl", // Erlang files
      "hs", // Haskell files
      "dart", // Dart files
      "jsx", // JSX files for React
      "tsx", // TypeScript + JSX files
      "scss", // Sass files
      "less", // LESS stylesheets
    )
}
