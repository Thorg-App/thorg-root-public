#include <stdio.h>

int main(int argc, char *argv[]) {
    printf("Hello from C!!\n");

    if (argc > 1) {
        printf("You passed %d argument(s):\n", argc - 1);
        for (int i = 1; i < argc; i++) {
            printf("  arg[%d]: %s\n", i, argv[i]);
        }
    }

    return 0;
}