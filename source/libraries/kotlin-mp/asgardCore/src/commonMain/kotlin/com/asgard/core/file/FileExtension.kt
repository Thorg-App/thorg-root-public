package com.asgard.core.file

/**
 * Don't try to parse uncontrolled files into this extension enum.
 * Instead of parsing It's meant to be used as an aid when writing code.
 * When we know the extension are expected to be of particular type. */
enum class FileExtension(
  val value: String,
) {
  THORG_TMP("thorg_tmp"),
  MARKDOWN("md"),
  TYPESCRIPT("ts"),
  YAML("yaml"),
  JSON("json"),
  PNG("png"),
  JPG("jpg"),
  TXT("txt"),
  JSONL("jsonl"),
}
