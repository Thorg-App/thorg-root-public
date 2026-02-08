#!/bin/bash

# Jenkins Troubleshooting Script for macOS
# Checks common Jenkins issues with visual feedback

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Default Jenkins paths (can be overridden)
JENKINS_HOME="${JENKINS_HOME:-$HOME/.jenkins}"
JENKINS_USER="${JENKINS_USER:-$(whoami)}"
BUILD_PATH=""

# Parse arguments
while [[ $# -gt 0 ]]; do
    case $1 in
        --jenkins-home)
            JENKINS_HOME="$2"
            shift 2
            ;;
        --build-path)
            BUILD_PATH="$2"
            shift 2
            ;;
        --help)
            echo "Usage: $0 [options]"
            echo "Options:"
            echo "  --jenkins-home PATH  Set Jenkins home directory (default: ~/.jenkins)"
            echo "  --build-path PATH    Check specific build path"
            echo "  --help              Show this help message"
            exit 0
            ;;
        *)
            shift
            ;;
    esac
done

# Extract build path from error if provided via stdin
if [ -z "$BUILD_PATH" ] && [ ! -t 0 ]; then
    BUILD_PATH=$(grep -o '/[^:]*/.jenkins/jobs/[^)]*' | head -1)
fi

echo "======================================"
echo "🔍 Jenkins Troubleshooting Script"
echo "======================================"
echo ""

# Function to print results
print_result() {
    if [ $1 -eq 0 ]; then
        echo -e "${GREEN}✅${NC} $2"
    else
        echo -e "${RED}❌${NC} $2"
        if [ ! -z "$3" ]; then
            echo -e "   ${YELLOW}↳ $3${NC}"
        fi
    fi
}

print_info() {
    echo -e "${BLUE}ℹ️${NC}  $1"
}

print_warning() {
    echo -e "${YELLOW}⚠️${NC}  $1"
}

print_section() {
    echo ""
    echo -e "${BLUE}━━━ $1 ━━━${NC}"
}

# Check 1: Jenkins Home Directory
print_section "Jenkins Home Directory"
if [ -d "$JENKINS_HOME" ]; then
    print_result 0 "Jenkins home exists: $JENKINS_HOME"

    # Check permissions
    if [ -r "$JENKINS_HOME" ] && [ -w "$JENKINS_HOME" ]; then
        print_result 0 "Jenkins home is readable and writable"
    else
        print_result 1 "Permission issues on Jenkins home" "Check with: ls -la $JENKINS_HOME"
    fi

    # Check ownership
    OWNER=$(stat -f '%Su' "$JENKINS_HOME" 2>/dev/null)
    if [ "$OWNER" == "$JENKINS_USER" ]; then
        print_result 0 "Correct ownership: $OWNER"
    else
        print_result 1 "Ownership mismatch" "Expected: $JENKINS_USER, Found: $OWNER"
    fi
else
    print_result 1 "Jenkins home not found: $JENKINS_HOME"
fi

# Check 2: Disk Space
print_section "Disk Space"
DISK_USAGE=$(df -h "$JENKINS_HOME" 2>/dev/null | awk 'NR==2 {print $5}' | sed 's/%//')
if [ ! -z "$DISK_USAGE" ]; then
    if [ "$DISK_USAGE" -lt 90 ]; then
        print_result 0 "Disk usage: ${DISK_USAGE}%"
    elif [ "$DISK_USAGE" -lt 95 ]; then
        print_warning "Disk usage high: ${DISK_USAGE}%"
    else
        print_result 1 "Critical disk usage: ${DISK_USAGE}%" "Free up space immediately!"
    fi

    # Show available space
    AVAIL=$(df -h "$JENKINS_HOME" 2>/dev/null | awk 'NR==2 {print $4}')
    print_info "Available space: $AVAIL"
else
    print_result 1 "Could not check disk usage"
fi

# Check 3: Jenkins Process
print_section "Jenkins Process"
JENKINS_PID=$(ps aux | grep -v grep | grep -E 'jenkins|hudson' | awk '{print $2}' | head -1)
if [ ! -z "$JENKINS_PID" ]; then
    print_result 0 "Jenkins is running (PID: $JENKINS_PID)"

    # Check process user
    PROC_USER=$(ps aux | grep -v grep | grep -E "^[^ ]*[ ]*$JENKINS_PID" | awk '{print $1}')
    if [ "$PROC_USER" == "$JENKINS_USER" ]; then
        print_result 0 "Running as correct user: $PROC_USER"
    else
        print_warning "Running as different user: $PROC_USER (expected: $JENKINS_USER)"
    fi

    # Check memory usage
    MEM=$(ps aux | grep -v grep | grep -E "^[^ ]*[ ]*$JENKINS_PID" | awk '{print $4}')
    print_info "Memory usage: ${MEM}%"
else
    print_result 1 "Jenkins process not found" "Is Jenkins running?"
fi

# Check 4: Specific Build Path (if provided or extracted)
if [ ! -z "$BUILD_PATH" ]; then
    print_section "Build Path Check"
    print_info "Checking: $BUILD_PATH"

    if [ -f "$BUILD_PATH" ]; then
        print_result 0 "Build log file exists"

        # Check file permissions
        if [ -r "$BUILD_PATH" ]; then
            print_result 0 "Build log is readable"
        else
            print_result 1 "Build log is not readable"
        fi

        # Check file size
        SIZE=$(stat -f %z "$BUILD_PATH" 2>/dev/null)
        if [ "$SIZE" -eq 0 ]; then
            print_warning "Build log is empty (0 bytes)"
        else
            print_info "Build log size: $(numfmt --to=iec-i --suffix=B $SIZE 2>/dev/null || echo "${SIZE} bytes")"
        fi
    elif [ -d "$(dirname "$BUILD_PATH")" ]; then
        print_result 1 "Build log missing but directory exists" "File: $(basename "$BUILD_PATH")"

        # List recent files in directory
        echo "   Recent files in directory:"
        ls -lat "$(dirname "$BUILD_PATH")" 2>/dev/null | head -5 | while read line; do
            echo "   $line"
        done
    else
        print_result 1 "Build directory missing" "$(dirname "$BUILD_PATH")"
    fi
fi

# Check 5: Jobs Directory
print_section "Jobs Directory"
JOBS_DIR="$JENKINS_HOME/jobs"
if [ -d "$JOBS_DIR" ]; then
    JOB_COUNT=$(find "$JOBS_DIR" -maxdepth 1 -type d | wc -l | xargs)
    print_result 0 "Jobs directory exists ($((JOB_COUNT-1)) jobs)"

    # Check for problematic jobs
    PROBLEM_JOBS=0
    for job_dir in "$JOBS_DIR"/*/; do
        if [ -d "$job_dir" ]; then
            job_name=$(basename "$job_dir")
            builds_dir="$job_dir/builds"
            if [ -d "$builds_dir" ]; then
                # Check for missing log files
                for build_dir in "$builds_dir"/*/; do
                    if [ -d "$build_dir" ] && [ ! -f "$build_dir/log" ]; then
                        ((PROBLEM_JOBS++))
                        if [ $PROBLEM_JOBS -le 3 ]; then
                            print_warning "Missing log in: $job_name/$(basename "$build_dir")"
                        fi
                    fi
                done
            fi
        fi
    done

    if [ $PROBLEM_JOBS -gt 0 ]; then
        print_result 1 "Found $PROBLEM_JOBS builds with missing logs"
    fi
else
    print_result 1 "Jobs directory not found"
fi

# Check 6: File System Permissions
print_section "File System Permissions"

# Check macOS specific permissions
if command -v csrutil &> /dev/null; then
    SIP_STATUS=$(csrutil status | grep -c "enabled")
    if [ $SIP_STATUS -eq 1 ]; then
        print_info "System Integrity Protection is enabled (normal)"
    fi
fi

# Check if Jenkins home is in a protected location
case "$JENKINS_HOME" in
    /System/*|/usr/*)
        print_warning "Jenkins home in protected system location"
        ;;
    *)
        print_result 0 "Jenkins home in user-accessible location"
        ;;
esac

# Check 7: Jenkins Logs
print_section "Jenkins Logs"
LOG_FILE="$JENKINS_HOME/jenkins.log"
if [ -f "$LOG_FILE" ]; then
    print_result 0 "Jenkins log file exists"

    # Check for recent errors
    RECENT_ERRORS=$(tail -100 "$LOG_FILE" 2>/dev/null | grep -c -E "ERROR|SEVERE|Exception")
    if [ $RECENT_ERRORS -gt 0 ]; then
        print_warning "Found $RECENT_ERRORS recent errors in log"
        echo "   Last 3 errors:"
        tail -100 "$LOG_FILE" | grep -E "ERROR|SEVERE|Exception" | tail -3 | while IFS= read -r line; do
            echo "   ${line:0:80}..."
        done
    else
        print_result 0 "No recent errors in log"
    fi
else
    print_info "Jenkins log not found at default location"
fi

# Check 8: Port Availability
print_section "Port Availability"
DEFAULT_PORT=8080
PORT_CHECK=$(lsof -i :$DEFAULT_PORT 2>/dev/null | grep LISTEN)
if [ ! -z "$PORT_CHECK" ]; then
    print_result 0 "Port $DEFAULT_PORT is in use (presumably by Jenkins)"
else
    print_info "Port $DEFAULT_PORT is not in use"
fi

# Check 9: Java Version
print_section "Java Environment"
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | head -1)
    print_result 0 "Java installed: $JAVA_VERSION"

    # Check Java heap settings
    if [ ! -z "$JENKINS_PID" ]; then
        JAVA_OPTS=$(ps aux | grep -v grep | grep "$JENKINS_PID" | grep -o '\-Xmx[^ ]*' | head -1)
        if [ ! -z "$JAVA_OPTS" ]; then
            print_info "Heap setting: $JAVA_OPTS"
        fi
    fi
else
    print_result 1 "Java not found in PATH"
fi

# Summary and Recommendations
print_section "Summary & Recommendations"

echo ""
if [ ! -z "$BUILD_PATH" ] && [ ! -f "$BUILD_PATH" ]; then
    echo "🔧 **Immediate fixes for missing build log:**"
    echo "   1. Create missing directory:"
    echo "      mkdir -p $(dirname "$BUILD_PATH")"
    echo "   2. Touch the log file:"
    echo "      touch $BUILD_PATH"
    echo "   3. Fix permissions:"
    echo "      chown -R $JENKINS_USER:staff $(dirname "$BUILD_PATH")"
    echo ""
fi

if [ $DISK_USAGE -gt 90 ] 2>/dev/null; then
    echo "🔧 **Free up disk space:**"
    echo "   1. Clean old builds:"
    echo "      find $JENKINS_HOME/jobs/*/builds -maxdepth 1 -type d -mtime +30 -exec rm -rf {} +"
    echo "   2. Clear workspace:"
    echo "      rm -rf $JENKINS_HOME/workspace/*"
    echo ""
fi

echo "📋 **General maintenance commands:**"
echo "   • Restart Jenkins: brew services restart jenkins"
echo "   • Check Jenkins status: brew services list | grep jenkins"
echo "   • View full Jenkins log: tail -f $JENKINS_HOME/jenkins.log"
echo "   • Fix all permissions: chown -R $JENKINS_USER:staff $JENKINS_HOME"
echo ""

print_info "Script completed at $(date '+%Y-%m-%d %H:%M:%S') (Script was vibed in with Opus 4.1)"