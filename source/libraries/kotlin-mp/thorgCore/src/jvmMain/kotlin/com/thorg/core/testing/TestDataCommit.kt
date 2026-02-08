package com.thorg.core.testing

/** Commit hash constants to be used within ThorgCore with
 * [[com.asgard.gitDrivenTest.GitDrivenTester]]
 *
 * These commits are meant to work with test repository that is located
 * at $THORG_ROOT/submodules/thorg-submodule-test-data
 *
 * Also, reminder when adding new commits hashes to thorg-submodule-test-data
 * remember to use `thorg-submodule-test-data/git.push.sh`
 * (which performs cache cleanup)
 *
 * ```
 * cd $THORG_ROOT/submodules/thorg-submodule-test-data
 * ```
 *
 * To open test data in vscode from command line re-using existing VSCode instance:
 * ```
 * code --reuse-window $THORG_ROOT/submodules/thorg-submodule-test-data/dendron.code-workspace
 * ```
 *
 * To open test data in vscode from command line opening new VSCode instance:
 * ```
 * code --new-window $THORG_ROOT/submodules/thorg-submodule-test-data/dendron.code-workspace
 * ```
 * */
enum class TestDataCommit(
  val commitHash: String,
) {
  /**
   * Lightweight workspace with 2 vaults, one of which is self-contained.
   *
   * ```
   * mac> cd $THORG_ROOT/submodules/thorg-submodule-test-data && tree
   * .
   * ├── README.md
   * ├── dendron.code-workspace
   * ├── dendron.yml
   * ├── dependencies
   * │   └── localhost
   * │       └── selfContainedVault1
   * │           ├── dendron.code-workspace
   * │           ├── dendron.yml
   * │           └── notes
   * │               ├── assets
   * │               ├── root.md
   * │               ├── root.schema.yml
   * │               ├── selfContainedVault1-top.h2-stub.h3.md
   * │               └── selfContainedVault1-top.md
   * ├── file-with-number.txt
   * ├── git.push.sh
   * └── simpleVault1
   *     ├── assets
   *     ├── root.md
   *     ├── root.schema.yml
   *     ├── simpleVault1-top.h2-stub.h3.md
   *     └── simpleVault1-top.md
   * ```
   * */
  LIGHT_2_VAULT_WORKSPACE_WITH_SELF_CONTAINED("5078e0a"),

  /**
   *
   * mac> cd $THORG_ROOT/submodules/thorg-submodule-test-data && tree
   * .
   * ├── dendron.code-workspace
   * ├── dendron.yml
   * ├── git.push.sh
   * ├── vault1
   * │   ├── a1.a2.a3.md
   * │   ├── a1.md
   * │   ├── assets
   * │   ├── root.md
   * │   └── root.schema.yml
   * └── vault2
   *     ├── a1.a2.a3.md
   *     ├── a1.md
   *     ├── assets
   *     ├── root.md
   *     └── root.schema.yml
   *
   *
   * Relevant note visualizing this test case:
   * [[tm.doc.hierarchy-creation.test-case-c1]]/gr15q0dvk4df7dogbwhpozu
   *     */
  VAULT1_A1_A3__VAULT2_A1_A3("55c9303"),

  /**
   *
   * mac> cd $THORG_ROOT/submodules/thorg-submodule-test-data && tree
   * .
   * ├── dendron.code-workspace
   * ├── dendron.yml
   * ├── git.push.sh
   * ├── thorg-submodule-test-data
   * ├── vault1
   * │   ├── a1.a2.a3.md
   * │   ├── a1.a2.md
   * │   ├── a1.md
   * │   ├── assets
   * │   ├── root.md
   * │   └── root.schema.yml
   * └── vault2
   *     ├── a1.a2.a3.md
   *     ├── a1.a2.md
   *     ├── a1.md
   *     ├── assets
   *     ├── root.md
   *     └── root.schema.yml
   * */
  VAULT1_A1_A2_A3__VAULT2_A1_A2_A3("33429ea"),

  THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1("f8b83af"),
}
