#include <stdio.h>
#include <sys/stat.h>
#include <unistd.h>

/**
 * Function to determine if we are being piped into.
 *
 * Returns:
 * 0 - when detecting that we are being piped into.
 * 10 - when stating that we are NOT being piped into.
 * 2 - when ERROR.
 *
 * Motivation: BASH does not have a good way to detect if something is being piped in.
 *  Using `[ -t 0 ]` in bash has false positives when running under build systems
 *  like jenkins. As [ -t 0 ] is checking is_input_from_terminal not whether its from a pipe.
 */
int main(void) {
    struct stat st;

    if (fstat(STDIN_FILENO, &st) != 0) {
        perror("fstat");
        return 2; // Error case
    }

    // Check if stdin is a FIFO (pipe) OR a regular file (redirection)
    // This detects actual input sources, not just "is this a TTY?"
    if (S_ISFIFO(st.st_mode) || S_ISREG(st.st_mode)) {
        return 0; // Has piped/redirected input
    }

    return 10; // No input source (terminal, closed stdin, etc.)
}