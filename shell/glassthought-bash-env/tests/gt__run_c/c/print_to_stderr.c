#include <stdio.h>

// Prints to stderr and returns 0
int main() {
    fprintf(stderr, "Error message to stderr\n");
    return 0;
}