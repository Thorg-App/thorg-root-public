#include <stdio.h>
#include <string.h>

// Tests handling of very long arguments
int main(int argc, char *argv[]) {
    if (argc < 2) {
        return 1;
    }

    int len = strlen(argv[1]);
    printf("Length: %d\n", len);

    // Print first and last 10 chars to verify
    printf("First 10: ");
    for (int i = 0; i < 10 && i < len; i++) {
        printf("%c", argv[1][i]);
    }
    printf("\n");

    printf("Last 10: ");
    int start = len > 10 ? len - 10 : 0;
    for (int i = start; i < len; i++) {
        printf("%c", argv[1][i]);
    }
    printf("\n");

    return 0;
}