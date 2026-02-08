ADJUST eula document per feedback

# EULA Legal Review - Potential Issues and Gaps

**Review Date**: 2025-11-12
**Reviewer**: Critical Legal Analysis
**Document**: thorg-eula.md (Effective 2025-11-12)

---

## Executive Summary

Overall the EULA provides **good baseline protection** but has **20 identified gaps or ambiguities** that could create legal exposure or enforcement challenges. Issues range from critical (could undermine business model) to minor (best practice improvements).

**Risk Level Summary**:
- **Critical Issues**: 4 (could significantly impact business)
- **Important Issues**: 8 (should be addressed before wide deployment)
- **Minor/Best Practice**: 8 (recommended improvements)

---

## CRITICAL ISSUES (Must Address)

### CRITICAL-1: User Content Ownership Not Stated
**Location**: Missing from entire EULA
**Issue**: The EULA never explicitly states who owns content created with the software.

**Why This Matters**:
- Users may fear that Thorg claims rights to their personal notes/knowledge bases
- Section 3(a) grants users the right to publish "content created with the Software" but doesn't confirm they OWN that content
- Could create trust issues and legal uncertainty

**Exploitation Scenario**: User creates valuable content, Thorg later claims some ownership rights. User argues "EULA never said I own my content."

**Recommended Fix**: Add to Section 3 or new section:


```
User Content Ownership: You retain all right, title, and interest in and to any content,
notes, documents, or other materials You create using the Software. Thorg claims no
ownership rights in Your content. This Agreement only governs Your use of the Software,
not ownership of content You create.
```

My take 
**Let's add a new section explicitly stating that users ratain sole ownership of the content that is created while using the software.**


---

### CRITICAL-2: Section Reference Error in Section 5(b)
**Location**: Section 5(b), line 65
**Issue**: States "excluding Documentation as permitted in Section 3" but should reference Section 4 (Documentation Derivative Works moved to Section 4 after adding Published Content section).

**Why This Matters**:
- Creates legal ambiguity about what's actually permitted
- Section 3 is about Published Content, not Documentation derivatives
- Could be used to argue Documentation derivative works aren't actually permitted

**Recommended Fix**: Change line 65 from:
```
(b) Modify, adapt, translate, or create derivative works of the Software
(excluding Documentation as permitted in Section 3).
```
To:
```
(b) Modify, adapt, translate, or create derivative works of the Software
(excluding Documentation as permitted in Section 4).
```

Fix the section.

---

### CRITICAL-3: "Viewing Mechanism" Too Vague in Section 3(b)
**Location**: Section 3(b), line 35
**Issue**: "Third parties do not require a Thorg license to view, read, or access Your Published Content through web browsers or other viewing mechanisms."

**Why This Matters**:
- What qualifies as a "viewing mechanism"?
- Could someone create a competing app that's a "Thorg Published Content Viewer"?
- Could undermine business model if broadly interpreted

**Exploitation Scenario**:
1. User publishes content online
2. Third party creates "ThorgViewer App" claiming it's just a "viewing mechanism"
3. ThorgViewer replicates 80% of Thorg's functionality but claims it's covered under Section 3(b)

**Recommended Fix**: Be more specific:
```
(b) No License Required for Viewing: Third parties do not require a Thorg license to
view, read, or access Your Published Content through standard web browsers (Chrome,
Firefox, Safari, Edge, etc.) or through read-only interfaces You provide. This viewing
right does not permit third parties to create software applications, tools, or services
that replicate or compete with the Software's functionality.
```

Yes let's modify this.

---

### CRITICAL-4: Free License Terms Undefined
**Location**: Sections 9 and 10
**Issue**: Section 9 mentions "free or promotional licenses" but never defines their terms.

**Why This Matters**:
- Are free licenses perpetual, time-limited, or at-will?
  - Free licenses are perpetual that allow a subset of features, that thorg exposes for free use. Thorg retains the right to determine what features are offerred for free in new releases. While users retain the rights to use the previous versions of software with features that were previously free.
- What happens if Thorg wants to convert to paid-only?
    - New version of Thorg releases will determine what is free vs paid. Users retain rights to use prior versions with previously free features.


---

## IMPORTANT ISSUES (Should Address)

### IMPORTANT-1: No Contact Information for Refunds or Notices
**Location**: Sections 9, 10, 12
**Issue**: No email address or contact method specified for refund requests or legal notices.

**Why This Matters**:
- Section 9: "You may request a refund" - HOW? Where do they send the request?
- Section 10: How does Thorg notify user of termination?
- Creates operational ambiguity

**Recommended Fix**: Add to Section 9:
```
To request a refund, contact support@thorg.example.com with your license key and
purchase date.
```

And add to Section 12:
```
(h) Notices: All notices under this Agreement shall be sent to support@thorg.example.com
(for Thorg) or to the email address associated with Your license (for You).
```

`contact@thorg.app` use this email.

---

### IMPORTANT-2: No Privacy/Data Collection Statement
**Location**: Missing entirely
**Issue**: No mention of data collection, analytics, telemetry, crash reports, or privacy.

**Why This Matters**:
- If software collects ANY data (even anonymous usage stats), could violate GDPR, CCPA, etc.
- Users expect transparency about data collection
- Could face regulatory fines in EU/California

**Recommended Fix**: Add to Section 12 or as new section:
```
Privacy and Data Collection: Thorg's collection and use of personal data is governed
by our Privacy Policy available at [URL]. By using the Software, You agree to such
collection and use as described in the Privacy Policy.
```

Can we include an inline privacy policy statement stating that when we collect anonymized usage data, we will do so in compliance with GDPR/CCPA and provide an opt-out mechanism.


---

### IMPORTANT-3: No EULA Modification Terms
**Location**: Missing entirely
**Issue**: No provision for how/when Thorg can update the EULA.

**Why This Matters**:
- Thorg needs ability to update terms as business evolves
- Users need clarity on whether they're bound by future changes
- Which version applies to existing users vs new users?

**Recommended Fix**: Add to Section 12:
```
(h) Modification of Terms: Thorg reserves the right to modify this Agreement at any time.
We will notify You of material changes by in-app notice. Your continued use of
the Software after such notice constitutes acceptance of the modified terms. If You do
not agree to the modifications, You must discontinue use of the Software.
```

yea let's add that we can modify the terms with in app notice.



---

### IMPORTANT-4: "Authorized to use" is Vague
**Location**: Section 1, line 15 (Definition of Authorized Devices)
**Issue**: "devices that You are authorized to use" - authorized by whom? Under what circumstances?

**Why This Matters**:
- Employee leaves company - still "authorized" to use work laptop?
- Borrowed computer - "authorized"?
- Creates ambiguity in enforcement

**Recommended Fix**: Clarify definition:
```
"Authorized Devices" means any computers, workstations, laptops, virtual machines,
containers, cloud instances, or other computing devices that You (i) personally own,
(ii) are provided by Your employer or organization for Your use, or (iii) have explicit
permission to use for work or personal purposes. Upon termination of Your employment
or authorization to use a device, You must remove the Software from such device.
```

yep that works.

---

### IMPORTANT-5: Updates/Modifications Not Addressed
**Location**: Section 1 (Software definition) mentions updates but no terms governing them
**Issue**: No clarity on whether users must accept updates, can refuse updates, or what happens if update breaks things.

**Why This Matters**:
- Forced updates could break user workflows
- Old versions may have security issues
- Need clarity on support for old versions

**Recommended Fix**: Add to Section 2 or new section:
```
Software Updates: Thorg may provide updates, modifications, and enhancements to the
Software from time to time. While You are not required to install updates, Thorg
reserves the right to discontinue support for older versions and may require updated
versions to access certain features or services. Updates are subject to this Agreement
unless accompanied by a separate license agreement.
```

Yep let's add that.


---

### IMPORTANT-7: Account Suspension (vs Termination) Not Covered
**Location**: Section 10 only covers termination
**Issue**: No provision for temporary suspension (e.g., pending investigation, non-payment, etc.)

**Why This Matters**:
- Termination is permanent and severe
- Sometimes you need to suspend pending resolution
- Limits flexibility in handling disputes

**Recommended Fix**: Add to Section 10:
```
(d) Suspension: Thorg may suspend Your access to the Software temporarily if (i) Your
account is under investigation for potential violation of this Agreement, (ii) required
by law or court order, or (iii) to prevent harm to Thorg or other users. Thorg will
provide notice of suspension where reasonably practicable and will restore access upon
resolution of the issue.
```

Yep. that works.



## MINOR ISSUES / BEST PRACTICES



### MINOR-2: Commercial Use Ambiguity
**Location**: Sections 2 and 4
**Issue**: Section 4 explicitly allows commercial use of documentation derivatives. But can users use the SOFTWARE commercially (e.g., consultant using Thorg for client projects)?

**Impact**: Low for PKM tool (personal use is primary)
**Recommendation**: If commercial use of software is OK, state it explicitly. If not, add restriction.

Commercial usage is allowed with current license terms, let's add it explicitly that commerical use is allowed. 
---

### MINOR-3: API/Automation Not Mentioned
**Location**: Missing entirely
**Issue**: No mention of API access, automation, scripts, or programmatic use.

**Impact**: Low unless Thorg offers API
**Recommendation**: If API exists or planned, add section governing API use.

We could expose an API in the future. But for now we dont expose it so lets leave it out. 
---

### MINOR-5: Service Discontinuation Not Addressed
**Location**: Missing entirely
**Issue**: What happens if Thorg discontinues the product/service?

**Impact**: Medium - users want to know their data is safe
**Recommendation**: Add statement about data export rights if service is discontinued.

Thorg will not collect per user data all data collected will be anonymized. Users retain the rights to their created content, with our without Thorg.
---

### MINOR-6: Published Content Indemnification Could Be Clearer
**Location**: Sections 3(c) and 11
**Issue**: Section 3(c) says publisher is responsible for content. Section 11 covers indemnification. But does indemnification cover third parties suing Thorg over user's published content?

**Impact**: Low - Section 11(d) probably covers this
**Recommendation**: Clarify that indemnification includes claims related to Published Content.

Clarify that the users are responsible for their published content and indemnify Thorg against any claims arising from it.
---

### MINOR-7: Liability Cap for Free Users ($0)
**Location**: Section 8, line 109
**Issue**: For free users, liability cap is "amount You paid" = $0.

**Impact**: Low - common in free software
**Note**: Some jurisdictions may not enforce complete $0 limitation. Section 8 line 111 acknowledges this.
**Recommendation**: Consider alternative language: "greater of $50 or amount You paid" even for free users.

Yea that works.

---

### MINOR-8: No Force Majeure Clause
**Location**: Missing entirely
**Issue**: No provision for events beyond Thorg's control (natural disasters, wars, pandemics, etc.)

**Impact**: Very low for downloadable software
**Recommendation**: Consider adding if software has online/cloud components:
```
Force Majeure: Thorg shall not be liable for any failure to perform due to causes beyond
its reasonable control, including but not limited to acts of God, war, riot, terrorism,
embargoes, acts of civil or military authorities, fire, floods, accidents, network
infrastructure failures, strikes, or shortages of transportation, facilities, fuel,
energy, labor, or materials.
```

Sure why not, lets add this 