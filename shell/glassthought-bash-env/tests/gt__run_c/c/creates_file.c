#include <stdio.h>
#include <string.h>

// Creates a file to test side effects
int main(int argc, char *argv[]) {
    if (argc < 2) {
        fprintf(stderr, "Usage: creates_file <filepath>\n");
        return 1;
    }

    const char *filepath = argv[1];
    FILE *file = fopen(filepath, "w");
    if (file == NULL) {
        fprintf(stderr, "Failed to create file: %s\n", filepath);
        return 1;
    }

    fprintf(file, "Test file created successfully\n");
    fclose(file);

    printf("Created file: %s\n", filepath);
    return 0;
}