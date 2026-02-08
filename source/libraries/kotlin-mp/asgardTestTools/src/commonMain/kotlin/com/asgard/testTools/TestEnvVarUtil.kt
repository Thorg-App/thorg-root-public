package com.asgard.testTools

import com.asgard.core.exception.surface.EnvironmentSetupException
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.util.system

class TestEnvVarUtil {
  companion object {
    fun getThorgRootDirectoryOrThrow(): Directory {
      val thorgRoot = system().getEnvVariable("THORG_ROOT")

      if (thorgRoot == null) {
        val msg =
          "THORG_ROOT environment variable is not set." +
            "You can set the environment variable in intellij by going to: " +
            "Run -> Edit Configurations -> Environment Variables\n" +
            "\n" +
            "If you go the IntelliJ Route the suggestion is to actually edit the " +
            "Run -> Edit Configurations -> Edit Configuration Templates (So that " +
            "any new runs will have the environment variable set"
        throw EnvironmentSetupException(msg)
      }

      return directory(thorgRoot)
    }

    fun getEnvVariableOrThrow(name: String): String {
      val value = system().getEnvVariable(name)
      if (value == null) {
        val msg =
          "Environment variable $name is not set. " +
            "If Running from IntelliJ refer to " +
            "https://www.glassthought.com/notes/9gmnmab87xs2q2o0v8w2m2v/ " +
            "for more information on starting intellij from command line so that you have your env " +
            "variables apply.\n" +
            "\n" +
            "Or you can set the environment variable in intellij by going to: " +
            "Run -> Edit Configurations -> Environment Variables\n" +
            "\n" +
            "If you go the IntelliJ Route the suggestion is to actually edit the " +
            "Run -> Edit Configurations -> Edit Configuration Templates (So that " +
            "any new runs will have the environment variable set)"

        throw RuntimeException(msg)
      }
      return value
    }
  }
}
