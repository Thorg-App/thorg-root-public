package com.thorg.devCli.internal.env

import com.asgard.core.util.envNullabe

object EnvVar {
  fun jenkinsBuildNumber(): String? = envNullabe("BUILD_NUMBER")
}
