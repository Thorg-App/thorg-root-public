#include <stdio.h>

// Prints to both stdout and stderr
int main() {
    printf("stdout message\n");
    fprintf(stderr, "stderr message\n");
    return 0;
}