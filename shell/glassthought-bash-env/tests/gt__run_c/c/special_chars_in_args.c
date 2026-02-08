#include <stdio.h>

// Echoes arguments with special characters
int main(int argc, char *argv[]) {
    for (int i = 1; i < argc; i++) {
        printf("arg[%d]: %s\n", i, argv[i]);
    }
    return 0;
}