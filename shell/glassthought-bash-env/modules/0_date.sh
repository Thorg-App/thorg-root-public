# If you use this make sure to use [gnu_date] wrapper.
export DATE_ISO_8601_UTC_FORMAT="%Y-%m-%dT%H:%M:%S.%3NZ"

date_now_iso8601() {
  gnu_date +${DATE_ISO_8601_UTC_FORMAT:?}
}
export -f date_now_iso8601
