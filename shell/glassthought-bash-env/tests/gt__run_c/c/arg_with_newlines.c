#include <stdio.h>

// Echoes argument that may contain newlines (shows each char code)
int main(int argc, char *argv[]) {
    if (argc < 2) {
        return 1;
    }

    // Print the argument character by character to verify newlines
    for (int i = 0; argv[1][i] != '\0'; i++) {
        if (argv[1][i] == '\n') {
            printf("[NEWLINE]");
        } else if (argv[1][i] == '\t') {
            printf("[TAB]");
        } else {
            printf("%c", argv[1][i]);
        }
    }
    printf("\n");
    return 0;
}