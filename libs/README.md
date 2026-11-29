# libs/

Put the Aaron library jar here, named exactly `aaron-1.20.1.jar`. It is NOT committed (see .gitignore).

How to get it (about 5 minutes, JDK 17):

    git clone --branch 1.20.1-Forge https://github.com/Berry-Club/aaron-lib.git
    cd aaron-lib
    ./gradlew build

The jar is in `aaron-lib/build/libs/`: take the one that does not end in `-sources` or `-javadoc`
(`aaron-1.20.1-<version>.jar`), copy it here as `aaron-1.20.1.jar`, and copy the same file into the game's `mods` folder.
Aaron is LGPL-3.0, by aaronhowser1: https://github.com/Berry-Club/aaron-lib
