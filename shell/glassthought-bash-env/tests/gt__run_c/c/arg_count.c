#include <stdio.h>

// Prints the number of arguments (excluding program name)
int main(int argc, char *argv[]) {
    printf("%d\n", argc - 1);
    return 0;
}