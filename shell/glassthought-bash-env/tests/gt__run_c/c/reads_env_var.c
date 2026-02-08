#include <stdio.h>
#include <stdlib.h>

// Reads and prints environment variables
int main(int argc, char *argv[]) {
    if (argc < 2) {
        fprintf(stderr, "Usage: reads_env_var <VAR_NAME>\n");
        return 10;
    }

    const char *var_name = argv[1];
    const char *value = getenv(var_name);

    if (value == NULL) {
        printf("NOT_SET\n");
        return 10;
    } else {
        printf("%s\n", value);
        return 0;
    }
}