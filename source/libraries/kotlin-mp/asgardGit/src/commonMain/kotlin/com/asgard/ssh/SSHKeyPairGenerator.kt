package com.asgard.ssh

interface SSHKeyPairGenerator {
  /** Generate [[PlainKeyPair]] that is compatible with usage with GITHUB
   *  (presuming that being compatible with GITHUB should also make it compatible with
   *  other mainstream repository holders like GITLAB).
   *
   *  To manually test the generated key:
   *  1) write the key pair to files (/tmp/private_key, /tmp/public_key)
   *  2) Add the /public_key to
   *  [[tm.credentials.thorg-dev-test-access--DeveloperTestGithubAccount.login-password]]
   *  noteID: m5w9rx8d25mhe9vurqw07xp
   *  3) Run command to test being able to clone private repo:
   *  ```bash
   *  chmod 600 /tmp/private_key \
   *  && cd $GIT_REPOS \
   *  && rm -rf thorg-test-data-private \
   *  && GIT_SSH_COMMAND="ssh -i /tmp/private_key" git clone git@github.com:thorg-dev-test-access/thorg-test-data-private.git
   *  ```
   */
  fun generateGithubCompatibleKeyPair(): PlainKeyPair
}
