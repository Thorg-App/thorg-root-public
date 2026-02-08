package com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.usercaused.AsgardUserCausedNonRetryableException

/**
 * Exception thrown when a prerequisite for the tool is not met.
 *
 * This is a user-caused exception - the user needs to run the prerequisite
 * script to set up the environment.
 */
class PrerequisiteNotMetException : AsgardUserCausedNonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
}
