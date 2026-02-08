#include <stdio.h>

// Tests arguments that look like flags
int main(int argc, char *argv[]) {
    printf("argc: %d\n", argc);
    for (int i = 1; i < argc; i++) {
        printf("arg[%d]: %s\n", i, argv[i]);
    }
    return 0;
}