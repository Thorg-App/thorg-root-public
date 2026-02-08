# EULA Implementation Plan

## Analysis Summary

### Current EULA Issues (Rocket Lawyer template)
1. **Too restrictive on devices**: "one computer at any given time" - conflicts with per-user unlimited devices requirement
2. **Too restrictive on modifications**: "You may not modify the Software Product or create any derivative work" - conflicts with documentation derivative requirement
3. **Too restrictive on copying**: Single archival copy only - not aligned with per-user model
4. **Verbose warranty section**: Includes unnecessary details like "unusual temperatures or humidity"
5. **No refund policy**: Missing explicit 30-day money-back guarantee
6. **Weak security disclaimers**: Needs stronger AS IS/AS AVAILABLE language like JetBrains
7. **No virus/harmful components disclaimer**: JetBrains includes strong language here

### Key Strengths from JetBrains References
1. **Strong "AS IS"/"AS AVAILABLE" language**: Section 7(a) - clear, unambiguous disclaimer
2. **Computer damage/data loss disclaimer**: Section 7(b) - explicit responsibility assignment
3. **Comprehensive liability cap**: Section 8 - thorough coverage of all damage types
4. **Clear definitions section**: Makes terms unambiguous throughout
5. **Succinct structure**: Gets to the point without excessive legalese

### Requirements to Address
From requirements_summary.md:
- ✅ Per-user license (unlimited personal devices including VMs/containers)
- ✅ Documentation derivative works (all types: blogs, videos, translations, commercial use)
- ✅ Simple attribution requirement for documentation derivatives
- ✅ Reverse engineering prohibition (with exceptions: law-required, security research)
- ✅ 30-day refund policy
- ✅ Strong AS IS warranty disclaimers
- ✅ Protection from liability (including viruses)
- ✅ No decompiling/unauthorized access
- ✅ Governed by New Mexico law
- ✅ Succinct (~1,000-1,500 words target)

## Proposed Structure

### 1. Preamble & Acceptance
- Brief introduction
- Clear acceptance terms
- Keep succinct (2-3 paragraphs max)

### 2. Definitions
- License
- Software
- Documentation
- You/Licensee
- Thorg LLC
- Keep to essential terms only (DRY principle)

### 3. License Grant
- **Per-user license model** (core innovation)
- Unlimited personal devices (including VMs, containers)
- Installation and use rights
- One user per license
- Clear and explicit

### 4. Documentation Derivative Works
- **Highly permissive section** (differentiator)
- Enumerate allowed uses:
  - Blog posts, tutorials, videos
  - Translations
  - Code examples
  - Derivative guides/books
  - Commercial use (paid courses)
- Attribution requirement: Simple reference to Thorg
- Keep encouraging and clear

### 5. Restrictions
- **No decompiling/reverse engineering** (with exceptions)
- Exception 1: Where required by applicable law
- Exception 2: Security research/validation
- No unauthorized access
- No redistribution of software itself
- No transfer without consent
- Be explicit about what's prohibited

### 6. Intellectual Property
- Ownership statement
- Licensed, not sold
- Brief and clear

### 7. Warranty Disclaimer (CRITICAL)
- **Strong AS IS/AS AVAILABLE language** (from JetBrains model)
- No warranties of any kind
- Computer damage/data loss disclaimer
- Virus/harmful components disclaimer
- Security and uninterruptibility disclaimer
- User bears sole responsibility
- ALL CAPS for critical disclaimers

### 8. Limitation of Liability (CRITICAL)
- No indirect, consequential, special damages
- Cap on liability (if any)
- Protection from all claim types
- Even if advised of possibility
- ALL CAPS for critical disclaimers

### 9. Refund Policy
- **30-day money-back guarantee**
- Clear process
- Brief section

### 10. Termination
- Termination conditions
- Effect of termination
- Survival of certain sections

### 11. General Provisions
- Governing law: New Mexico
- Severability
- Entire agreement
- No waiver
- Assignment rights

## Key Design Principles Applied

### SRP (Single Responsibility Principle)
- Each section has ONE clear purpose
- No mixing of concerns (e.g., refunds separate from warranty)

### DRY (Don't Repeat Yourself)
- Define terms once in Definitions section
- Reference them throughout
- No redundant clauses

### KISS (Keep It Simple)
- Remove unnecessary legalese
- Use clear, direct language
- Focus on essential protections

### Be Explicit
- Make permissions crystal clear (especially documentation derivatives)
- Make restrictions crystal clear (especially reverse engineering exceptions)
- No ambiguity on per-user model

### Pareto Principle (80/20)
- Focus on the protections that matter most:
  1. Liability protection (AS IS disclaimers)
  2. IP protection (no decompiling)
  3. Clear license scope (per-user)
- Remove verbose clauses that add little value

## Implementation Strategy

### Phase 1: Core Protections (Priority 1)
Write the sections that protect Thorg LLC:
1. Warranty Disclaimer (Section 7)
2. Limitation of Liability (Section 8)
3. Restrictions (Section 5)

These are non-negotiable and must be strong.

### Phase 2: License Terms (Priority 1)
Write the sections that define the license:
1. Definitions (Section 2)
2. License Grant (Section 3)
3. Documentation Derivative Works (Section 4)

These are the unique value propositions.

### Phase 3: Supporting Sections (Priority 2)
Write the operational sections:
1. Preamble & Acceptance (Section 1)
2. Intellectual Property (Section 6)
3. Refund Policy (Section 9)
4. Termination (Section 10)
5. General Provisions (Section 11)

### Phase 4: Review & Refinement
1. Check all requirements are covered
2. Ensure SUCCINCT (target 1,000-1,500 words)
3. Remove any redundancies
4. Verify clarity and readability

## Style Guidelines

### Language
- Use "You" for licensee (personal, clear)
- Use "Thorg" or "we/us" for Thorg LLC
- Use "Software" consistently (defined term)
- Active voice where possible
- Present tense

### Formatting
- ALL CAPS for critical disclaimers (legal convention)
- Clear section headings
- Short paragraphs
- Numbered lists for multiple items
- Bold for emphasis on key terms

### Tone
- Professional but not overly formal
- Protective but not hostile
- Generous where appropriate (documentation derivatives)
- Firm where necessary (liability disclaimers)

## Success Criteria

✅ All requirements from requirements_summary.md addressed
✅ Length: 1,000-1,500 words (target)
✅ Strong AS IS disclaimers (JetBrains-level)
✅ Clear per-user license model
✅ Generous documentation derivative policy
✅ Explicit reverse engineering exceptions
✅ 30-day refund policy included
✅ New Mexico governing law
✅ SUCCINCT and readable
✅ No redundancies (DRY)
✅ Each section has single purpose (SRP)

## Next Steps

1. Draft sections in priority order
2. Combine into complete EULA
3. Review against requirements
4. Refine for length and clarity
5. Create validation checklist
6. Save all deliverables
