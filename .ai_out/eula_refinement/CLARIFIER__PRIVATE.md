# CLARIFIER PRIVATE CONTEXT

## Analysis of Current EULA (Rocket Lawyer)

### Strengths
- Clear acceptance language
- Strong disclaimer of warranties
- Limitation of liability clauses
- Severability clause
- New Mexico governing law

### Weaknesses & Issues Relative to Requirements

#### 1. **Multi-Device Usage (CRITICAL REQUIREMENT CONFLICT)**
Current: "This Agreement does not permit... installation of the Software Product on more than one computer at any given time"
Required: "Allow users to use software on multiple machines as long as it's the same user"

**This is a direct conflict that needs resolution.**

#### 2. **Derivative Works from Documentation (REQUIREMENT CONFLICT)**
Current: "You may not modify the Software Product or create any derivative work... Derivative works include but are not limited to translations"
Required: "Allow users to blog about the software and create derivative works from the documentation"

**The current clause is too broad and would prevent the desired blogging/documentation usage.**

#### 3. **Reverse Engineering**
Current: "You may not decompile, reverse-engineer, disassemble..." ✓ MATCHES REQUIREMENT

#### 4. **Legal Liability Release**
Current: Strong disclaimers present ✓ MATCHES REQUIREMENT
- Disclaims warranties
- Limits liability to replacement or refund
- No consequential damages

#### 5. **Brevity**
Current: ~1,900 words
- Not particularly succinct, but reasonable
- Could be condensed

### Comparison with JetBrains Agreements

#### JetBrains Purchase Terms
- Separates purchase terms from license terms
- More detailed on payment, refunds, taxes
- Consumer protection clauses (14-day withdrawal for Individual Consumers)
- Export control provisions
- GDPR/privacy considerations
- Multiple jurisdictions handled

#### JetBrains Rider SDK License
- "AS IS" warranty disclaimer (stronger)
- Focuses on SDK use (different context)
- Prohibition on reverse engineering ✓
- Clear ownership statements
- Export regulations section

### Key Ambiguities Requiring Clarification

1. **Multi-device licensing model**: What exactly is allowed?
   - Same user, unlimited devices?
   - Same user, limited to X devices?
   - Does this include mobile + desktop + laptop?
   - What about VMs or containers?

2. **Documentation derivative works scope**:
   - Can users create tutorials based on documentation?
   - Can users translate documentation?
   - Can users create video tutorials?
   - Are there attribution requirements?
   - What about commercial use of such derivative works?

3. **Software vs Documentation distinction**:
   - Should we explicitly separate "Software" from "Documentation"?
   - Different rules for each?

4. **License structure**:
   - Single license for all use cases?
   - Or separate terms for free vs paid?
   - Individual vs business/commercial?

5. **Refund policy**:
   - Should we adopt JetBrains-style 14-day withdrawal for consumers?
   - What about trial/evaluation periods?
   - Current version has vague "if unable to replace" refund

6. **Warranty disclaimers**:
   - Should we strengthen to "AS IS" like JetBrains?
   - Current version has some implied warranty language

7. **Export controls**:
   - Do we need JetBrains-style export control provisions?
   - Relevant for a PKM tool?

8. **Data/Privacy**:
   - Current EULA has no privacy provisions
   - Should privacy be separate policy or included?

9. **Updates/Support**:
   - No mention of software updates
   - No mention of support obligations
   - Should these be addressed?

10. **Governing law jurisdiction**:
    - Keep New Mexico?
    - Any reason to change?
    - Do we need multiple jurisdiction handling like JetBrains?

11. **Indemnification clause**:
    - Current: User must indemnify Thorg
    - Is this necessary/desired?

12. **Structure preferences**:
    - Keep Rocket Lawyer structure?
    - Adopt JetBrains-style organization?
    - Create custom structure?

## Critical Decision Points

### MUST RESOLVE BEFORE DRAFTING
1. Multi-device policy specifics
2. Documentation derivative works scope and limitations
3. License model (single vs tiered)
4. Refund/withdrawal policy

### SHOULD CLARIFY
5. Export controls needed?
6. Privacy policy separate or integrated?
7. Updates/support terms needed?
8. Warranty language strength preference
9. Governing law preferences
10. Structural approach preference
