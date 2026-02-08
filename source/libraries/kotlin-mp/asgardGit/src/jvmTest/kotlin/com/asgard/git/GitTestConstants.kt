package com.asgard.git

class GitTestConstants private constructor() {
  companion object {
    /**
     * [[tm.repos.thorg-test-data-private]]
     *
     * thorg://notes/sqn5i5dmuf7m629qpnwxw6z/
     *
     * Should be accessible with ${THORG_VAULT}/assets/ssh-keys/thorg-dev-test-access/id_rsa
     * credentials, but we shouldn't give access to this repo from our $HOME/.ssh/id_rsa SSH key
     * to be able to test access of repository with specific SSH key.
     * */
    const val THORG_PRIVATE_TEST_DATA_GIT_REPO_FOR_SSH =
      "git@github.com:thorg-dev-test-access/thorg-test-data-private.git"

    const val THORG_VAULT_REPO = "git@gitlab.com:vintrin/thorg-vault-private.git"
  }

  class GitRepo {
    /**
     * [[tm.repos.thorg-test-data-private]]
     * */
    class ThorgPrivateTestData {
      /**
       * To get full GIT hash you can use 'git rev-parse' command in CLI. */
      class ExpectedHashes {
        companion object {
          /** `git rev-parse origin/main` */
          const val OF_MAIN_BRANCH = "14417b15310ba9173e3bfcd51bda239d5d0b1829"

          /** `git rev-parse origin/branch-that-exists-on-origin` */
          const val OF_BRANCH_THAT_EXISTS_ON_ORIGIN = "82ab42603dda70e42b14a35c3fe68ce7c7690b83"
        }
      }
    }
  }
}
