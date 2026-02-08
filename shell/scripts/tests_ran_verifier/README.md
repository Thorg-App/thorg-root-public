### About

Low tech solution to make sure our release process actually runs the tests across packages.

### Motivation

We are making gradle changes, and it could expose us to our ./release.sh process assuming gradle has run all the tests but
something can change in gradle dependency tree that skips the tests.

### How to use

At the beginning of release script run: `${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/_clean_verifier_data.sh`

After the release has run the tests, run: `${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/_verify_tests_ran.sh`

Within your tests see usage of [[TestRanMarkerAdder]].

### TODOs

- TODO: At the moment only particular projects are selected for verification. Add distinctly combining dynamically finding
  projects with selected projects (but keep the selected list hardcoded for
  defensiveness).
- TODO: Add verification for kotlin-jvm
- TODO: Add verification for visual studio code plugin

### Related

- [pragmatic-paranoia-OR-everyone-makes-mistakes](http://www.glassthought.com/notes/wexxlo548al51uz9m0kl5iu)
