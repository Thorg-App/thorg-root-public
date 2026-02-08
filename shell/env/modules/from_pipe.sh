# File to have utility functions that are specifically envisioned to be piped into.

# [from_pipe.echo_dim](thorg://notes/15v94jo2xjscjhdzr13qpqw)
from_pipe.echo_dim(){
  # Don't want to wait for entire content using `cat` to finish before printing.
  # Rather print line by line.
  while read -r line; do
    echo.dim "$line"
  done
}
export -f from_pipe.echo_dim
