package com.asgard

class AsgardConstants {
  companion object {
    /** This test folder will be cleaned up as part of Jenkins scripts. */
    const val TEST_FOLDER_NAME = "asgard_test"
  }

  class EnvironmentVariables {
    companion object {
      /**
       * export ASGARD_REGENERATE_TEST_DATA=true
       *
       * This env variable flag is used for tests which use some pre-generation of data.
       * In typical scenarios you would leave this value as false and only need to set it
       * to true if you are modifying or adding tests that use this setting.
       *
       * Example use case is in GIT conflict generation where we have two files:
       * ours.md and theirs.md and want to generate conflict.md file out of these
       * two files. This conflict generation is too expensive for unit test (about 1 second)
       * while it only needs to happen if ours.md or theirs.md test data files are modified.
       * Hence, we will only regenerate when this env is set to true, and then commit the file.
       * */
      const val ASGARD_REGENERATE_TEST_DATA = "ASGARD_REGENERATE_TEST_DATA"
    }
  }
}
