plugins {
    idea
}

idea {
    module {
        sourceDirs = setOf(file("src"))

        excludeDirs = setOf(
            file(".ai_out"),
            file(".git"),
            file(".idea"),
            file(".playwright-mcp"),
            file(".tmp"),
            file("dist"),
            file("node_modules"),
        )
    }
}
