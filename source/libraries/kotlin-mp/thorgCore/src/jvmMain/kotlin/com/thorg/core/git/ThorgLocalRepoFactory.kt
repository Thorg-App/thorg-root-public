package com.thorg.core.git

import com.asgard.core.file.FilePath

/** Factory for [[ThorgLocalRepo]] */
interface ThorgLocalRepoFactory {
  suspend fun cloneAndInitThorgLocalRepo(
    sshUrlOfRepoToClone: String,
    pathWhereToClone: FilePath,
  ): ThorgLocalRepo
}
