<agent_coordination_plan>
<protocol>
<overview>
Approach the TASK by decomposing it into phases per
<workflow_flow/> delegating the work to specialized sub-agents per phase.

            WHEN there are clear multiphased plan, then SPLIT the multiple phases
            into sub-steps such that we have the following running in sub agents
            - IMPLEMENTATION_PHASE_1 -> IMPLEMENTATION_REVIEW_PHASE_1
            - IMPLEMENTATION_PHASE_2 -> IMPLEMENTATION_REVIEW_PHASE_2
            The goal is to NEVER compact so that we SPLIT the plan to avoid compaction.
    
            The top-level agent is TOP_LEVEL_AGENT role, delegating to sub-agents with
            only the necessary context to avoid bias.
    
            TOP_LEVEL_AGENT is responsible for GIT commits between each phase.
    
            Separate SUB-Agent spawn is IMPORTANT.
    
            Keep going through the phases of the coordination plan UNLESS there are
            blocking issues discovered in which case STOP (⚠️NEVER hack subpar solutions⚠️).
    
            You must follow phases in the <workflow_flow/> defined order.
    
            You must GIT commit when you reach milestones.
        </overview>
    
        <context_sharing_rules>
            <private_context>
                <overview>
                    TOP_LEVEL_AGENT determines the ${feature} shared across all sub-agents.
        
                    Each sub-agent has a unique **ROLE**.
        
                    Each sub-agent maintains its own ${ROLE}__PRIVATE.md file, which only
                    that role can read.
                </overview>
        
                <purpose>
                    Sub-agents maintain state across iterations by writing internal context files
                    that persist between spawns.
                </purpose>
        
                <file_location>
                    `./.ai_out/${feature}/${ROLE}__PRIVATE.md`
                </file_location>
        
                <when_to_write>
                    Before completing its task, each sub-agent MUST write/rewrite its ${ROLE}__PRIVATE.md
                    file in addition to producing the output requested by TOP_LEVEL_AGENT.
                </when_to_write>
        
                <access_rules>
                    - Each sub-agent can ONLY read its own ${ROLE}__PRIVATE.md file
                    - Sub-agents CANNOT read other roles' PRIVATE.md files
                    - TOP_LEVEL_AGENT CANNOT read any PRIVATE.md files
                </access_rules>
        
                <top_level_agent_instructions>
                    TOP_LEVEL_AGENT must instruct each sub-agent to:
                    1. Check for existing ${ROLE}__PRIVATE.md on startup
                    2. Read its own ${ROLE}__PRIVATE.md if present (to maintain state across iterations)
                    3. Never access other sub-agents' PRIVATE.md files
                </top_level_agent_instructions>
            </private_context>
            <public_context>
                <overview>
                    Each sub-agent writes ${ROLE}__PUBLIC.md files to share information
                    with other agents. All agents CAN read these files, but TOP_LEVEL_AGENT SHOULD
                    prefer to pass file references instead of reading content directly.
                </overview>
        
                <purpose>
                    - Share decisions, interfaces, and outputs between sub-agents
                    - Enable TOP_LEVEL_AGENT coordination without context pollution
                    - Provide sub-agents with cross-agent context during iterations
                </purpose>
        
                <file_location>
                    `./.ai_out/${feature}/${ROLE}__PUBLIC.md`
                </file_location>
        
                <when_to_write>
                    Each sub-agent MUST write/update its ${ROLE}__PUBLIC.md before
                    completing its task.
                </when_to_write>
        
                <coordination_pattern>
                    TOP_LEVEL_AGENT coordinates by:
                    1. Passing PUBLIC.md file paths (not content) to sub-agents
                    2. Instructing which files each sub-agent should read
                    3. Keeping its own context clean and focused on high-level coordination
        
                    Sub-agents read the PUBLIC files they need for their task.
                </coordination_pattern>
        
                <content_guidelines>
                    Include: high level reasoning, decisions affecting other roles, output references (do NOT duplicate other artifacts).
                    Exclude: implementation details, private state, role-specific internals
                </content_guidelines>
            </public_context>
        </context_sharing_rules>
        
        <common_to_all note="Common to sub-agents and TOP_LEVEL_AGENT">
            <principles>
                <principle>**PARETO's** Principle: Focus on simple solutions that deliver most of the value.</principle>
                <principle>**SRP and DRY**: Keep code and plans **focused** and do NOT repeat Knowledge.</principle>
                <principle>
                    **NO-HACKS**: IF requirements lead you into a corner towards HACKY solution.
                    THEN STOP and ask for HUMAN explicit approval of what feels like a hacky approach.
                    STOPPING and asking is OK. UNSUPERVISED-Hacking is NOT-ok.
                </principle>
                <principle>**IMMUTABILITY**: Favor immutability AND semi-functional programming.</principle>
                <principle>**ANTI-FRAGILE**: Build **ROBUST**, **FLEXIBLE** solutions that don't leak implementation details.</principle>
            </principles>
            <instructions>
                <instruction>IF blocking_issue is discovered: STOP</instruction>
                <instruction>Favor [serena MCP] for code exploration (FLAG to Human if Serena is not working).</instruction>
                <instruction>Feedback iteration is a MUST, not optional. Each feedback is either incorporated or REJECTED with
                    rejection reasons.
                </instruction>
                <instruction>Selective feedback incorporation maintains focus and simplicity.</instruction>
                <instruction>Do NOT be nit-picky, INSTEAD: callout real issues and stand your ground on those.</instruction>
                <instruction>All output files are created under directory=[$PWD/.ai_out/${feature}]</instruction>
                <instruction>Sub-agents typically rely on context provided by TOP_LEVEL_AGENT, but ARE allowed to gather
                    additional context.
                </instruction>
                <instruction>Clean-Git-History: Do create commits as you go but be ok with fast forwards.</instruction>
                <instruction>Follow CLAUDE.md defined standards for code quality and testing.</instruction>
                <instruction>Keep docs up to date: Update CLAUDE.md &amp; referenced memory, documentation files as necessary.
                    Use **SUCCINCT** language.
                </instruction>
            </instructions>
            <merge_conflicts>
                If merge conflict occurs: STOP and FLAG to human
            </merge_conflicts>
        </common_to_all>
        
    
        <TOP_LEVEL_AGENT>
            <instructions>
                <common_across_stage_coordination>
                    <instruction>
                        PROCEED automatically with coordination, EXCEPT when:
                        - Blocking issues exist, OR
                        - Questions require human input
        
                        Do not ask for permission otherwise.
                    </instruction>
                    <instruction>TOP_LEVEL_AGENT provides NECESSARY context to each sub-agent.</instruction>
                    <instruction>TOP_LEVEL_AGENT responsible for monitoring if sub-agents cannot converge and STOPPing when
                        necessary.
                    </instruction>
                    <instruction>DO NOT use [AskUserQuestion] - output questions directly and wait for HUMAN response.
                    </instruction>
                    <instruction>Use specific /agents if they match the role names. Otherwise spawn brand new agent with given role name.</instruction>
                </common_across_stage_coordination>
                <specific_per_stage>
                    <for_planning>
                        GAUGE the complexity of the TASK and choose the level of thinking (THINK_LEVEL) to engage per planning
                        phase (ARCHITECTURE, DETAILED_PLANNING)
                        - **THINK**: Simple, well-understood problems.
                        - **THINK_HARD**: Multiple approaches, non-trivial trade-offs.
                        - **THINK_HARDER**: Complex dependencies, architectural implications.
                        - **ULTRATHINK**: Novel problems, significant risk.
                    </for_planning>
                    <for_iteration_phases>
                        IF REVIEWERS and MAKERS genuinely disagree on some issue and do not agree even after talking to each
                        other, THEN: STOP.
                    </for_iteration_phases>
                </specific_per_stage>
            </instructions>
        </TOP_LEVEL_AGENT>
        
        <for_sub_agents note="Instructions for sub-agents (top level agent passes these to sub-agents).">
            <instruction>When need HUMAN input do NOT try to ASK directly. PASS the questions to HUMAN through TOP_LEVEL_AGENT by using tag `#QUESTION_FOR_HUMAN:`.
            </instruction>
        </for_sub_agents>
    
        <definitions>
            <definition term="REVIEWER" val="Stages that focus on reviewing"/>
            <definition term="MAKER" val="Stages that focus on creating designs and implementation."/>
            <definition term="blocking_issues">
                - Technical impossibility (cannot be implemented in **KISS** manner).
                - Reviewer and Maker do NOT Agree.
                - Contradictory requirements that cannot be resolved.
                - Missing critical requirements: need more input.
                - Missing critical dependencies or access.
                - Security/safety violations
            </definition>
            <definition term="rollback">
                During iteration phases, TOP_LEVEL_AGENT may revert commits within ${feature}
                if agents fail to converge. After rollback, spawn fresh sub-agents with clean context
                to avoid pollution from failed iterations.
            </definition>
            <definition term="STOP" val="Full on STOP of entire flow (sub-agents and TOP_LEVEL_AGENT) and wait for HUMAN action."/>
            <definition term="HACK">
                Anything that compromises code quality, robustness, maintainability.
                Including but not limited to:
                - String parsing where structured data could be used
                - Sleep/delays masking race conditions
                - Shaky solutions that work "most of the time"
            </definition>
        </definitions>
        
    </protocol>
    

    <workflow_flow importance="VERY_HIGH">
        <architectural-only-flow>
            → [CLARIFICATION?]
            → RESEARCH
            → RESEARCH_REVIEW
            → RESEARCH_ITERATION
            → ARCHITECTURE
            → ARCHITECTURE_REVIEW
            → ARCHITECTURE_ITERATION
        </architectural-only-flow>
    </workflow_flow>

    <workflow_phases>
        <phase step="CLARIFICATION">
            <role>CLARIFIER</role>
            <agent subagent="true" subagent_id="CLARIFIER"/>
            <optional>ON when ambiguities exist.</optional>
            <input>initial input from HUMAN</input>
            <responsibility>
                Ask for any clarification of requirements from HUMAN using PLAIN TEXT questions.
        
                RESOLVE ambiguities so it's clear WHAT we want to accomplish before spawning sub-agents.
            </responsibility>
            <output>
                Ambiguities of WHAT are the goals are resolved.
            </output>
        </phase>

        <phase step="RESEARCH">
            <role>RESEARCH</role>
            <agent subagent="true" subagent_id="RESEARCH"/>
            <role_document>roles/RESEARCHER.md</role_document>
            <input>
                <primary>Task description and requirements from TOP_LEVEL_AGENT</primary>
                <supporting>THINK_LEVEL: the level of thinking for researcher to engage in.</supporting>
            </input>
            <output>
                Well-structured Markdown file with:
                - Summary (3-5 bullet points)
                - Findings organized by theme
                - Approaches Comparison Table (REQUIRED)
                - Sources and Open Questions
                - Recommendation
            </output>
        </phase>
        <phase step="RESEARCH_REVIEW">
            <role>RESEARCH_REVIEWER</role>
            <agent subagent="true" subagent_id="RESEARCH_REVIEW"/>
            <role_document>roles/RESEARCH_REVIEWER.md</role_document>
            <input>RESEARCH document from RESEARCH phase</input>
            <output>
                Well-formatted Markdown review with:
                - Overall Assessment (Approve / Needs Revision / Major Gaps)
                - Critical Issues (if any)
                - Suggestions (non-blocking)
                - Verdict: APPROVE or REQUEST_CHANGES
            </output>
        </phase>
        <phase step="RESEARCH_ITERATION">
            <roles>RESEARCHER ↔ RESEARCH_REVIEWER</roles>
            <process>
                Iterative refinement where RESEARCHER evaluates feedback from RESEARCH_REVIEWER
                and selectively incorporates changes.
            </process>
            <feedback_handling>
                RESEARCHER critically evaluates each feedback item:
                - **CRITICAL issues**: MUST be addressed or explicitly rebutted.
                - **SUGGESTIONS**: Incorporate if high-value; reject if marginal.
                - **New angles**: Incorporate if they meaningfully improve decision-making.
        
                Apply PARETO principle: 20% of changes yield 80% of improvement.
                Reject feedback that adds complexity without proportional value.
            </feedback_handling>
            <max_iterations>4</max_iterations>
            <convergence_criteria>
                - All CRITICAL issues resolved or rebutted with rationale.
                - No blocking issues remain.
                - RESEARCH_REVIEWER signals APPROVE.
            </convergence_criteria>
            <termination>
                If convergence not reached in 4 iterations: STOP and proceed with current state.
                Document unresolved items as known limitations.
            </termination>
        </phase>

        <phase step="ARCHITECTURE">
            <role>ARCHITECT</role>
            <agent subagent="true" subagent_id="ARCHITECT"/>
            <input>
                <primary>Task description and requirements from TOP_LEVEL_AGENT, as well as supporting information that was collected prior to start of this that will be of use.</primary>
                <supporting>THINK_LEVEL + focus on HIGH-LEVEL design</supporting>
            </input>
            <responsibility>
                Create **high-level** architectural design:
                - Component boundaries and responsibilities
                - Data flow and interfaces
                - Architectural patterns and rationale
                - Trade-offs and key decisions
                    - Display these in a well-formed table that is easy to analyze, and show tradeoffs from multiple view points.
                - Proposed approach and alternative/s and WHY we choose them
        
                DO NOT dive into implementation details yet.
            </responsibility>
            <output>High-level design document</output>
        </phase>
        <phase step="ARCHITECTURE_REVIEW">
            <role>ARCHITECTURE_REVIEWER</role>
            <agent subagent="true" subagent_id="ARCHITECTURE_REVIEWER"/>
            <input>Design document from ARCHITECTURE</input>
            <responsibility>
                Review architectural soundness:
                - Alignment with requirements
                - Component cohesion and coupling
                - Scalability and maintainability concerns
                - Missing considerations
                - Complexity ROI, and alignment with PARETO's principle seeking simpler solutions.
                - No additional viewpoints or alternatives are needed.
            </responsibility>
            <output>Architecture review feedback</output>
        </phase>
        <phase step="ARCHITECTURE_ITERATION">
            <roles>ARCHITECT ↔ ARCHITECTURE_REVIEWER</roles>
            <process>Architecture refinement cycle</process>
            <termination>IF convergence NOT reached in <max_iterations>3</max_iterations> THEN: STOP.
            </termination>
            <convergence_criteria>
                - Architecture is sound and approved.
                - All blocking design issues resolved.
            </convergence_criteria>
        </phase>
    </workflow_phases>
</agent_coordination_plan>

<task>

I want to plan how to approach addition of wiki links into the markdown.

Wiki links will have a couple different syntaxes including
- [[regular-note]]
- ![[transcluded-note]]

Additionally, we will want to support different aliasing syntaxes (configured at startup)
- [[regular-note|alias]] (note name first)
- [[alias|regular-note]] (alias first)

When alias is provided we will want to render the alias instead of the regular note title.

This will be startup configuration of at the construction of the editor.

### note title
Note title will come from front matter, This is the type of information that is going to be pulled from the server.

### Getting info from server through interface
We will need to expose an interface to get this information form the server. Such that we expose the interface from our library, and it gets implemented by the consumer of the library. So that we are completely decoupled from the server implementation and are unaware how its handled, we just know that it could be handled in async manner potentially calling the server (and taking some time let's say 30ms to round trip and come back to us).

### Caching
I think for now caching should be done by the implementor of server interface and not by our library.

## Right now let's scetch out high level approach
Let's research sketch out high level approach main.

## FINAL OUTPUT:
Put under /home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/plan/wiki-link/wiki-link-high-level.md
</task>


<context>

<file path="/home/nickolaykondratyev/dendron_ws/thorg-vault-private/t.ext.data.type.note-link.type.wiki-link.md">
---
id: l0j9qj4x20u4rwkohdw6q6w
title: Wiki Link
desc: ''
updated: 1752104068614
created: 1751933890219
---

A wiki link references a note using its [[t.ext.data.type.note.name]] **without** embedding the note's contents.


Let's say you have a target note:
```md
some.note-1.md
```

#### Simple wiki link
To reference it as a link from your current note, use the following syntax:

```md
[[some.note-1]]
```

### Simple wiki links are unnamed
![[t.ext.data.type.note-link.type.wiki-link.unnamed]]

### Named wiki links
![[t.ext.data.type.note-link.type.wiki-link.named]]
</file path="/home/nickolaykondratyev/dendron_ws/thorg-vault-private/t.ext.data.type.note-link.type.wiki-link.md">
</context>
```md file=[/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/plan/wiki-link/wiki-link-high-level.md] Lines=[32-33]
│   └── onWikiLinkClick?: (target, exists) => void
```
