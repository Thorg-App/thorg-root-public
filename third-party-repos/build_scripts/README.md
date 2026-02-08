## Individual build scripts should have their own README.md files
Right now our focus in third-party-repos is libgit2 for android

Hence, check out: thorg-root/third-party-repos/build_scripts/android/libgit2/README.md


## CLEAN_BUILD
There is `export CLEAN_BUILD=true` which is **somewhat** respected. There are also more scoped down clean flags. However, also aiming to place files under `$THORG_ROOT/build` to be able to delete build directory to produce a clean build. 

Note currently the downloaded Android NDK is going to be placed under `$THORG_ROOT/build`, Hence deleted build directory will trigger a new download of the NDK (which is actually not so slow compared to compiling of C-Libraries).

