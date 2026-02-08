# apply
Calls the passed in function on each of the lines from the STDIN.

Like `xargs` but can be used with bash defined functions.

## Additional arguments
Any additional arguments passed to apply after the function, will be
applied to the function call BEFORE the line from input.

## Usage
```bash
echo "hi" | apply FUNCTION_TO_APPLY [optional-arguments]
```

### Example
```bash
# Example scenario:
# We generate a sequence of numbers from 1 to 10.
# We want the numbers to be printed in green color. 
# We have [echo.green] bash function in environment but it does not support 
#   reading from stdin directly.
# [seq] is a GNU command that generates a sequence of numbers.
# 
# Without [apply] we could write code like below. While it does work
# it is complicates looking syntax that is error prone, and is not friendly
# for in terminal usage either.
seq 1 10 | while IFS= read -r line; do
  echo.green ${line:?}
done

# With apply the same functionality is written as:
seq 1 10 | apply echo.green

# We can further stack this with other commands, creating a pipeline 
# of transformations. Making bash look into a more functional programming style.
seq 1 10 \
| apply echo.green \
| apply echo.bold
```


### Simplest call
```bash
echo "hi" | apply FUNCTION_TO_APPLY
```

### With optional arguments
```bash
echo "hi" | apply FUNCTION_TO_APPLY --optional-arg-1 arg-val
```

In such case the `FUNCTION_TO_APPLY` will be called as:
```bash
FUNCTION_TO_APPLY --optional-arg-1 arg-val hi
```

## Flags
### `--split`

When provided, splits each input line into separate words (whitespace-separated) and passes each word as an individual argument to the function.

**Without `--split`:**
```bash
echo "file1.txt file2.txt" | apply rm
# Calls: rm "file1.txt file2.txt" (single argument - will fail)
```

**With `--split`:**
```bash
echo "file1.txt file2.txt" | apply --split rm
# Calls: rm "file1.txt" "file2.txt" (two separate arguments)
```

### `--announce`

When provided, prints each command being executed to stderr before running it. Useful for debugging or verbose output to see what commands are being invoked.

**Example:**
```bash
echo "test.txt" | apply --announce rm -f
# Prints to stderr: > rm -f test.txt
# Then executes: rm -f test.txt
```