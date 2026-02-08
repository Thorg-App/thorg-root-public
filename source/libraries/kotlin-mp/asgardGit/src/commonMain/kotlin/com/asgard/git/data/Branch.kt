package com.asgard.git.data

/**
 * @property fullyQualifiedReferenceName [fullyQualifiedReferenceName](thorg://notes/66ijcraabkpmt96lwr2i9k4)
 * fullyQualifiedReferenceName examples:
 * - Local: refs/heads/main
 * - Remote: refs/remotes/origin/main
 * */
data class Branch(
  val fullyQualifiedReferenceName: String,
)
