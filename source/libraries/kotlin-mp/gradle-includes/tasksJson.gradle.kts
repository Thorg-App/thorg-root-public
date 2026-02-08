/**
 * Provides available tasks in JSON format including tasks from subprojects.
 *
 * ```
 * ./gradlew --quiet --console=plain tasksJson | jq .[] -c
 * ```
 * */
tasks.register("tasksJson") {
  doLast {
    val taskList = rootProject.allprojects.flatMap { proj ->
      proj.tasks.map { task ->
        mapOf(
          "name" to task.name,
          "path" to task.path,
          "project" to proj.path,
          "group" to (task.group ?: "other"),
          "description" to (task.description ?: "")
        )
      }
    }

    println(
      groovy.json.JsonOutput.prettyPrint(
        groovy.json.JsonOutput.toJson(taskList)
      )
    )
  }
}