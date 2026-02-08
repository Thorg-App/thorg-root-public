#include <stdio.h>
#include <unistd.h>

// Rapidly alternates between stdout and stderr
int main() {
    for (int i = 0; i < 10; i++) {
        printf("stdout %d\n", i);
        fflush(stdout);
        fprintf(stderr, "stderr %d\n", i);
        fflush(stderr);
        usleep(1000); // 1ms delay
    }
    return 0;
}