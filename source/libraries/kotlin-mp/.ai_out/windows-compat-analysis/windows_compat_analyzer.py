#!/usr/bin/env python3
"""
Windows Compatibility Analyzer

Detects Linux-specific code patterns that may fail on Windows.
Analyzes both Kotlin and TypeScript codebases.
"""

import os
import re
import sys
from dataclasses import dataclass
from enum import Enum
from pathlib import Path
from typing import Generator


class Severity(Enum):
    HIGH = "HIGH"
    MEDIUM = "MEDIUM"
    LOW = "LOW"


@dataclass
class Finding:
    file_path: str
    line_number: int
    line_content: str
    pattern_name: str
    severity: Severity
    description: str
    likely_false_positive: bool
    false_positive_reason: str = ""


# Pattern definitions
# Each pattern: (name, regex, severity, description, false_positive_check_func)

def is_log_or_display_context(line: str, prev_lines: list[str]) -> tuple[bool, str]:
    """Check if the line is likely a log message or display string."""
    log_indicators = ['log.', 'logger.', 'println', 'print(', 'out.', 'console.',
                      'debug(', 'info(', 'warn(', 'error(', 'trace(',
                      'message', 'display', 'format', 'toString']
    line_lower = line.lower()
    for indicator in log_indicators:
        if indicator.lower() in line_lower:
            return True, f"Appears to be logging/display: contains '{indicator}'"
    return False, ""


def is_test_data_or_constant(line: str) -> tuple[bool, str]:
    """Check if the line is test data or a constant string."""
    indicators = ['expected', 'actual', 'test', 'mock', 'sample', 'example', 'fixture']
    line_lower = line.lower()
    for indicator in indicators:
        if indicator in line_lower:
            return True, f"Appears to be test data: contains '{indicator}'"
    return False, ""


def is_intentional_newline_handling(line: str) -> tuple[bool, str]:
    """Check if the line is intentionally handling newlines in a cross-platform way."""
    good_patterns = [
        ('System.lineSeparator', 'Uses System.lineSeparator()'),
        ('lineSeparator()', 'Uses lineSeparator()'),
        ('\\r\\n', 'Already handles \\r\\n'),
        ('\\r?\\n', 'Regex handles optional \\r'),
        ('[\\r\\n]', 'Regex handles both \\r and \\n'),
        ('os.linesep', 'Uses os.linesep'),
        ('os.EOL', 'Uses os.EOL'),
    ]
    for pattern, reason in good_patterns:
        if pattern in line:
            return True, reason
    return False, ""


def is_regex_pattern_definition(line: str) -> tuple[bool, str]:
    """Check if this is a regex pattern definition."""
    if 'Regex(' in line or 'toRegex()' in line or 'Pattern.' in line or re.search(r'/[^/]+/', line):
        return True, "Regex pattern definition"
    return False, ""


def is_path_construction(line: str) -> tuple[bool, str]:
    """Check if this is constructing a file path vs just a string."""
    path_indicators = ['File(', 'Path(', 'Paths.', 'path.', 'resolve(', 'join(',
                       '.toPath(', 'pathOf(', 'File.', 'directory', 'folder']
    line_lower = line.lower()
    for indicator in path_indicators:
        if indicator.lower() in line_lower:
            return True, f"Likely path construction: contains '{indicator}'"
    return False, ""


def check_line_ending_split(line: str, prev_lines: list[str]) -> tuple[bool, str]:
    """Check if split('\\n') is likely problematic."""
    # If it already handles \r\n, it's fine
    is_ok, reason = is_intentional_newline_handling(line)
    if is_ok:
        return True, reason

    # Check if it's in logging context
    is_log, reason = is_log_or_display_context(line, prev_lines)
    if is_log:
        return True, reason

    return False, ""


def check_hardcoded_slash(line: str) -> tuple[bool, str]:
    """Check if hardcoded slash is likely a path issue vs URL or other."""
    # URLs are fine
    if 'http://' in line or 'https://' in line or 'file://' in line:
        return True, "URL pattern, not a path issue"

    # Package/namespace paths in code
    if 'import ' in line or 'package ' in line:
        return True, "Import/package statement"

    # If it's clearly a regex or pattern
    if 'Regex' in line or 'Pattern' in line or 'regex' in line.lower():
        return True, "Regex pattern"

    return False, ""


# Kotlin-specific patterns
KOTLIN_PATTERNS = [
    # Line ending patterns
    (
        "newline_split",
        r'\.split\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "split(\"\\n\") may not handle Windows CRLF line endings",
        check_line_ending_split
    ),
    (
        "newline_startswith",
        r'\.startsWith\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "startsWith(\"\\n\") may not match Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_endswith",
        r'\.endsWith\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "endsWith(\"\\n\") may not match Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_replace",
        r'\.replace\s*\(\s*["\']\\n["\']\s*,',
        Severity.MEDIUM,
        "replace(\"\\n\", ...) may not handle Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_contains",
        r'\.contains\s*\(\s*["\']\\n["\']\s*\)',
        Severity.LOW,
        "contains(\"\\n\") may behave differently with CRLF",
        check_line_ending_split
    ),
    (
        "newline_trim_end",
        r'\.trimEnd\s*\(\s*[\'"]\\n[\'"]\s*\)',
        Severity.MEDIUM,
        "trimEnd('\\n') may not trim Windows CRLF completely",
        check_line_ending_split
    ),
    (
        "newline_in_string_literal",
        r'["\'][^"\']*\\n[^"\']*["\']',
        Severity.LOW,
        "Embedded \\n in string may not match CRLF on Windows",
        lambda l, p: is_log_or_display_context(l, p)
    ),

    # Path separator patterns
    (
        "hardcoded_path_separator",
        r'["\'][^"\']*[a-zA-Z0-9_-]+/[a-zA-Z0-9_-]+[^"\']*["\']',
        Severity.MEDIUM,
        "Hardcoded forward slash in potential file path",
        lambda l, p: check_hardcoded_slash(l)
    ),
    (
        "file_path_string_concat",
        r'\+\s*["\']/'
        r'|["\']/\s*\+',
        Severity.HIGH,
        "String concatenation with '/' for path building",
        lambda l, p: check_hardcoded_slash(l)
    ),
    (
        "string_path_replace_slash",
        r'\.replace\s*\(\s*["\']\\?/["\']\s*,',
        Severity.MEDIUM,
        "Replacing '/' in paths may not work correctly on Windows",
        lambda l, p: (False, "")
    ),

    # Temp directory patterns
    (
        "hardcoded_tmp",
        r'["\']/tmp/',
        Severity.HIGH,
        "Hardcoded /tmp/ path does not exist on Windows",
        lambda l, p: (False, "")
    ),
    (
        "hardcoded_var_tmp",
        r'["\']/var/tmp/',
        Severity.HIGH,
        "Hardcoded /var/tmp/ path does not exist on Windows",
        lambda l, p: (False, "")
    ),

    # Shell command patterns
    (
        "bash_command",
        r'ProcessBuilder\s*\(\s*["\']bash["\']',
        Severity.HIGH,
        "Direct bash command invocation will fail on Windows",
        lambda l, p: (False, "")
    ),
    (
        "sh_command",
        r'ProcessBuilder\s*\(\s*["\']sh["\']',
        Severity.HIGH,
        "Direct sh command invocation will fail on Windows",
        lambda l, p: (False, "")
    ),
    (
        "shebang_in_string",
        r'["\']#!/bin/bash',
        Severity.MEDIUM,
        "Bash shebang in string suggests Unix-specific script",
        lambda l, p: (False, "")
    ),
]

# TypeScript-specific patterns
TYPESCRIPT_PATTERNS = [
    # Line ending patterns
    (
        "newline_split",
        r'\.split\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "split('\\n') may not handle Windows CRLF line endings",
        check_line_ending_split
    ),
    (
        "newline_split_regex",
        r'\.split\s*\(\s*/\\n/\s*\)',
        Severity.MEDIUM,
        "split(/\\n/) may not handle Windows CRLF line endings",
        check_line_ending_split
    ),
    (
        "newline_startswith",
        r'\.startsWith\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "startsWith('\\n') may not match Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_endswith",
        r'\.endsWith\s*\(\s*["\']\\n["\']\s*\)',
        Severity.MEDIUM,
        "endsWith('\\n') may not match Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_replace",
        r'\.replace\s*\(\s*["\']\\n["\']\s*,',
        Severity.MEDIUM,
        "replace('\\n', ...) may not handle Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_replace_regex",
        r'\.replace\s*\(\s*/\\n/[gi]*\s*,',
        Severity.MEDIUM,
        "replace(/\\n/, ...) may not handle Windows CRLF",
        check_line_ending_split
    ),
    (
        "newline_replaceall",
        r'\.replaceAll\s*\(\s*["\']\\n["\']\s*,',
        Severity.MEDIUM,
        "replaceAll('\\n', ...) may not handle Windows CRLF",
        check_line_ending_split
    ),

    # Path separator patterns
    (
        "path_join_slash",
        r'["\'][^"\']+/[^"\']+["\']',
        Severity.LOW,
        "Potential hardcoded path with forward slash",
        lambda l, p: check_hardcoded_slash(l)
    ),
    (
        "string_path_concat",
        r'\+\s*["\']/'
        r'|["\']/\s*\+',
        Severity.MEDIUM,
        "String concatenation with '/' for path building",
        lambda l, p: check_hardcoded_slash(l)
    ),

    # Temp directory patterns
    (
        "hardcoded_tmp",
        r'["\']/tmp/',
        Severity.HIGH,
        "Hardcoded /tmp/ path does not exist on Windows",
        lambda l, p: (False, "")
    ),

    # Shell command patterns
    (
        "exec_bash",
        r'exec\s*\(\s*["\']bash',
        Severity.HIGH,
        "Direct bash execution will fail on Windows",
        lambda l, p: (False, "")
    ),
    (
        "spawn_bash",
        r'spawn\s*\(\s*["\']bash',
        Severity.HIGH,
        "Spawning bash process will fail on Windows",
        lambda l, p: (False, "")
    ),
    (
        "child_process_sh",
        r'spawn\s*\(\s*["\']sh["\']',
        Severity.HIGH,
        "Spawning sh process will fail on Windows",
        lambda l, p: (False, "")
    ),
]


def find_kotlin_files(base_path: Path) -> Generator[Path, None, None]:
    """Find Kotlin production files (in *Main directories)."""
    for main_dir in base_path.rglob("*Main"):
        if main_dir.is_dir():
            for kt_file in main_dir.rglob("*.kt"):
                yield kt_file


def find_typescript_files(base_path: Path) -> Generator[Path, None, None]:
    """Find TypeScript production files (excluding tests and node_modules)."""
    for ts_file in base_path.rglob("*.ts"):
        path_str = str(ts_file)
        # Skip node_modules
        if "node_modules" in path_str:
            continue
        # Skip test files
        if ts_file.name.endswith(".test.ts") or ts_file.name.endswith(".spec.ts"):
            continue
        # Skip declaration files
        if ts_file.name.endswith(".d.ts"):
            continue
        yield ts_file


def analyze_file(file_path: Path, patterns: list, context_lines: int = 3) -> list[Finding]:
    """Analyze a single file for patterns."""
    findings = []

    try:
        with open(file_path, 'r', encoding='utf-8', errors='replace') as f:
            lines = f.readlines()
    except Exception as e:
        print(f"Warning: Could not read {file_path}: {e}", file=sys.stderr)
        return findings

    for i, line in enumerate(lines, start=1):
        # Get previous lines for context
        prev_start = max(0, i - context_lines - 1)
        prev_lines = lines[prev_start:i-1]

        for pattern_name, regex, severity, description, fp_check in patterns:
            if re.search(regex, line):
                # Check for false positive
                is_fp, fp_reason = fp_check(line, prev_lines)

                finding = Finding(
                    file_path=str(file_path),
                    line_number=i,
                    line_content=line.rstrip(),
                    pattern_name=pattern_name,
                    severity=severity,
                    description=description,
                    likely_false_positive=is_fp,
                    false_positive_reason=fp_reason
                )
                findings.append(finding)

    return findings


def format_findings_markdown(findings: list[Finding], title: str) -> str:
    """Format findings as markdown."""
    output = [f"## {title}\n"]

    if not findings:
        output.append("No issues found.\n")
        return "\n".join(output)

    # Group by severity
    by_severity = {s: [] for s in Severity}
    for f in findings:
        by_severity[f.severity].append(f)

    # Count real issues vs false positives
    real_issues = [f for f in findings if not f.likely_false_positive]
    false_positives = [f for f in findings if f.likely_false_positive]

    output.append(f"**Summary**: {len(findings)} total findings")
    output.append(f"- Likely real issues: {len(real_issues)}")
    output.append(f"- Likely false positives: {len(false_positives)}\n")

    for severity in [Severity.HIGH, Severity.MEDIUM, Severity.LOW]:
        severity_findings = by_severity[severity]
        if not severity_findings:
            continue

        real = [f for f in severity_findings if not f.likely_false_positive]
        fps = [f for f in severity_findings if f.likely_false_positive]

        output.append(f"### {severity.value} Severity ({len(real)} real, {len(fps)} false positives)\n")

        if real:
            output.append("#### Likely Real Issues\n")
            for f in real:
                rel_path = f.file_path.split('/source/')[-1] if '/source/' in f.file_path else f.file_path
                output.append(f"- **{rel_path}:{f.line_number}**")
                output.append(f"  - Pattern: `{f.pattern_name}`")
                output.append(f"  - Issue: {f.description}")
                output.append(f"  - Code: `{f.line_content.strip()[:100]}{'...' if len(f.line_content.strip()) > 100 else ''}`")
                output.append("")

        if fps:
            output.append("#### Likely False Positives\n")
            output.append("<details><summary>Click to expand</summary>\n")
            for f in fps:
                rel_path = f.file_path.split('/source/')[-1] if '/source/' in f.file_path else f.file_path
                output.append(f"- **{rel_path}:{f.line_number}**")
                output.append(f"  - Pattern: `{f.pattern_name}`")
                output.append(f"  - Reason: {f.false_positive_reason}")
                output.append(f"  - Code: `{f.line_content.strip()[:80]}{'...' if len(f.line_content.strip()) > 80 else ''}`")
                output.append("")
            output.append("</details>\n")

    return "\n".join(output)


def main():
    """Main entry point."""
    if len(sys.argv) < 3:
        print("Usage: python windows_compat_analyzer.py <kotlin_path> <typescript_path>")
        sys.exit(1)

    kotlin_path = Path(sys.argv[1])
    typescript_path = Path(sys.argv[2])

    print(f"Analyzing Kotlin code in: {kotlin_path}")
    print(f"Analyzing TypeScript code in: {typescript_path}")

    # Analyze Kotlin
    kotlin_findings = []
    kotlin_files = list(find_kotlin_files(kotlin_path))
    print(f"Found {len(kotlin_files)} Kotlin production files")

    for kt_file in kotlin_files:
        findings = analyze_file(kt_file, KOTLIN_PATTERNS)
        kotlin_findings.extend(findings)

    # Analyze TypeScript
    typescript_findings = []
    ts_files = list(find_typescript_files(typescript_path))
    print(f"Found {len(ts_files)} TypeScript production files")

    for ts_file in ts_files:
        findings = analyze_file(ts_file, TYPESCRIPT_PATTERNS)
        typescript_findings.extend(findings)

    # Output results
    print("\n" + "="*80)
    print(format_findings_markdown(kotlin_findings, "Kotlin Analysis Results"))
    print("\n" + "="*80)
    print(format_findings_markdown(typescript_findings, "TypeScript Analysis Results"))

    # Return findings for programmatic use
    return kotlin_findings, typescript_findings


if __name__ == "__main__":
    main()
