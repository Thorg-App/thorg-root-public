# Returns date now in file friendly format. In system time zone.
date_now_file_friendly(){
  date +"%Y-%m-%dT%H-%M-%S%Z"
}
export -f date_now_file_friendly
