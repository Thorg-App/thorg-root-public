package com.asgard.core.shared.encoding

import asgard.core.shared.annotation.OmniExport

/**
 * Test vectors for Base64URL encoding per RFC 4648 Section 5.
 *
 * These vectors serve as the source of truth for cross-platform consistency
 * between Kotlin/JVM and TypeScript implementations.
 *
 * Structure: List of [input, expectedBase64Url] pairs
 */
@OmniExport
object AsgardBase64UrlSpec {
    /**
     * Test vectors as [input, expectedBase64Url] pairs.
     * Using simple List<List<String>> for clean JS interop.
     */
    val testVectors: List<List<String>> = listOf(
        listOf("", ""),
        listOf("/", "Lw"),
        listOf("/home/user", "L2hvbWUvdXNlcg"),
        listOf("C:\\Users\\Name", "QzpcVXNlcnNcTmFtZQ"),
        listOf("a", "YQ"),
        listOf("ab", "YWI"),
        listOf("abc", "YWJj"),
        listOf("????", "Pz8_Pw"),  // Tests / -> _ substitution
        listOf(">>>>>>", "Pj4-Pj4-"),  // Tests + -> - substitution
        listOf("用户", "55So5oi3"),
        listOf("/home/用户/文档", "L2hvbWUv55So5oi3L-aWh-ahow"),
        listOf("日本語/한국어/العربية", "5pel5pys6KqeL-2VnOq1reyWtC_Yp9mE2LnYsdio2YrYqQ"),
        listOf("file:name*with?special<chars>", "ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4"),
        listOf("path with spaces", "cGF0aCB3aXRoIHNwYWNlcw"),
        listOf("path\twith\ttabs", "cGF0aAl3aXRoCXRhYnM"),
        listOf("/home/nickolay/projects/thorg/src/main/kotlin/com/thorg", "L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw")
    )
}
