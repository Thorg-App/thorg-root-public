check_free_disk_space_is_above_x_percent() {
    local threshold=${1:?Percent threshold to check}
    local available=$(df -h / | awk 'NR==2 {gsub(/%/,""); print 100 - $5}')

    if (( available >= threshold )); then
        echo "✓ Disk space OK: ${available}% available"
        return 0
    else
        echo "✗ Low disk space: ${available}% available (need ${threshold}%)"
        return 1
    fi
}
