#include <stdlib.h>
#include <string.h>

// Returns 0 if first arg is "true", 10 if "false", 2 otherwise
int main(int argc, char *argv[]) {
    if (argc < 2) {
        return 2;
    }

    if (strcmp(argv[1], "true") == 0) {
        return 0;
    } else if (strcmp(argv[1], "false") == 0) {
        return 10;
    } else {
        return 2;
    }
}