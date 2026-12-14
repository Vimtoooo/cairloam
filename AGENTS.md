# Working in Cairloam

Start each session with [current state](docs/state.md), then open the active story in the [roadmap](docs/roadmap.md). Work as a single agent. Read the linked evidence for that story before expanding the search.

## Authority and boundaries

- The owner's current request sets scope. The [product brief](docs/prd.md) defines intended player outcomes. Accepted decisions govern implementation. Minecraft observations inform original designs. Label proposals and inferences explicitly.
- Keep the installed game and live saves read-only. Use fictional players, original content and disposable worlds for fixtures. Keep private saves, account records, tokens, environment files, identifying logs and neighboring projects outside searches, graphs and commits.
- Preserve earlier evidence, decision history and user edits. Explain the reason for a removal. Write documents in English with repository-relative links. Follow existing naming by file type and purpose. Keep the README brief and replace stale agent notes in place.
- Advance phases when the owner approves. Resolve routine implementation choices locally. Bring product scope, platform commitments, irreversible changes and conflicting requirements to the owner with a recommendation and concrete alternatives. Record the answer with its date.

## Delivery loop

1. **Resume.** Identify the story, dependencies, allowed files and acceptance check. If a Git repository exists, inspect the working tree and use a scoped branch before editing. The owner controls repository initialization.
2. **Specify.** Give each nontrivial behavior a stable criterion such as M1.3-AC1. Write the setup, action and observable result, including the important failure case. Put detailed specifications under `docs/specs/` when the relevant phase opens.
3. **Decide.** Use a numbered record under `docs/adr/` for durable architectural choices. Record context, alternatives, evidence, consequences, failure risks and revisit conditions. Proposed decisions become accepted when the owner ratifies them. Link affected specifications to the decision.
4. **Implement.** Preserve working code outside the intended improvement. Reproduce bugs through their normal entry point and fix the cause. Keep simulation, rendering and persistence consistent with the same accepted rule. Keep detailed research and verification notes in docs.
   For a feature that spans multiple behaviors, split the PR into focused commits. Keep each behavior with its relevant tests and documentation so reviewers can verify it independently.
5. **Verify.** Run the narrowest meaningful check, then the affected integration scenario. Include a counterexample that would fail if the rule were wrong. Record the command or reproducible procedure, observed outcome and limitations. For a documentation change, run `python scripts/check_docs.py` from the project root.
6. **Review.** Inspect the full change for scope, private data, regressions and unsupported claims. Review findings against the actual files. A single-agent review is a self-check. Record remaining uncertainty for the owner.
7. **Close.** Update the roadmap for changed story status and rewrite current state with the next actionable step. Agents have standing permission to create branches, commit, push, and prepare and open pull requests without asking the owner each time. When preparing a change summary, include rationale, acceptance evidence, removals, unverified items and any owner decision.
8. **Merge with permission.** Once development, verification and review are complete, share the PR links, results and remaining risks. Ask the owner for explicit permission to merge the identified PR or stack. Wait for approval before merging. Permission applies only to the approved changes. If the scope changes, summarize the difference and ask again. Merge approved PRs in dependency order and verify the result on the target branch. The owner handles deployment.

## Tools and session economy

Use targeted searches and compact output. Consult a current local Graphify map when one exists and is useful. Limit indexing to project material. For an external library, framework, SDK, CLI or service question, resolve its Context7 library ID first unless an exact ID was supplied, then query one concept at a time. Send public tool names and concepts only. Use REA or the local JDK tools for questions that actually depend on a shipped artifact.

At handoff preserve the active story, acceptance check, touched files, decision status, verification result and next step. Keep raw command output only when needed to reproduce a finding.
