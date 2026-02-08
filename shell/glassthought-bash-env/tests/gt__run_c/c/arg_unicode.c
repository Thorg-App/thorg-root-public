#include <stdio.h>
#include <string.h>

// Tests handling of Unicode/UTF-8 arguments
int main(int argc, char *argv[]) {
    if (argc < 2) {
        return 1;
    }

    printf("%s\n", argv[1]);
    printf("Byte length: %lu\n", strlen(argv[1]));
    return 0;
}