# openflexo-integration-tests — Backlog

Features and evolutions of openflexo-integration-tests to develop. Defects go to `KNOWN_DEFECTS.md`, not here.

Identifiers are stable and never reused: `ITEST-F-<n>`. Reference them from commits and from other entries.

Status legend: `TODO` · `IN PROGRESS` · `BLOCKED` · `DONE` · `DEFERRED`.

---

## mom-challenge

### ITEST-F-1 — MoM Challenge MT.4: concurrent modifications  ·  `TODO`

**GitHub:** none yet.

**Problem.** The prototype covers MT.1–MT.3. MT.4 (ES.3) has one engineer do the MT.2 changes (rename ANT001 to
AntennaPrimary, add ANT002 AntennaBackup) while another concurrently deletes ANT001 and adds two ANT002 components named
AntennaPrimary and AntennaBackup. The challenge asks how such conflicts are detected and resolved (manual or automatic,
online or offline, fixed or configurable), whether propagation is real-time, and whether live collaboration is supported.

**Options.** Two VirtualModel instances over two copies of comm-network.json, reconciled by a behaviour that compares
them with the common baseline (three-way, at the level of nodes and links), the conflicts recorded like the `Impact`s of
MT.1; or a single federation with explicit edit sessions. To be decided with the user.

**Acceptance.** A script that applies both edits, detects the conflicts on ANT001/ANT002, and asserts the result of the
chosen resolution strategy.

### ITEST-F-2 — MoM Challenge MT.5: version management  ·  `TODO`

**GitHub:** none yet.

**Problem.** MT.5 asks what a version is (artefact, dependency closure, system-wide state), how versions are created,
linked across, enriched with queryable metadata and a rationale. The prototype has run numbers on its impacts, nothing
more.

**Options.** A baseline concept in the federation (the set of artefact states plus the impacts that led to it, with a
rationale), possibly backed by git commits of the workspace.

**Acceptance.** v1 and v2 recorded as two baselines; a script queries what changed between them and why.

### ITEST-F-3 — MoM Challenge: report with several requirements, and in Markdown  ·  `TODO`

**GitHub:** none yet.

**Problem.** `VerificationReport` rewrites the fields of the single requirement block of `report.docx`; a requirements
file with several rows would need a block per requirement. The reference format of the report is Markdown (`report.md`,
a table), which the Markdown adapter cannot hold: it has no tables and drops them on save.

**Acceptance.** A requirements file with two requirements gives a report with two blocks (DocX), and, once the Markdown
adapter supports tables, the same report as `report.md`.
