# mom-challenge — the MoM Challenge 2026 in FML

A prototype answer to the [MoM Challenge 2026](https://mom2026.wp.imt.fr/mom-challenge/) (Model Management workshop,
MoDELS 2026), *Satellite Configuration*: five artefacts of the configuration `SatAlpha`, each in the format of its own
engineering area, must stay consistent while they change. Openflexo answers it by **federation** (HDF.1): every artefact
stays in its file and its format, and is seen through a VirtualModel; a federating VirtualModel holds the relations
between them, which no artefact holds.

Scope of this iteration: MT.1, MT.2 and MT.3. MT.4 and MT.5 are in [BACKLOG.md](../BACKLOG.md) (`ITEST-F-1`, `ITEST-F-2`).

## Layout

| Path | What |
|---|---|
| `inputs/` | The challenge inputs **as downloaded**, never written: `zenodo/` (description `challenge.pdf`, LaTeX template of a solution paper, artefacts archive), `github/` (the artefacts repository at a pinned commit, `v1/` and `v2/`). Sources and checksums: [inputs/SOURCE.md](inputs/SOURCE.md). Not part of the resource center. |
| `src/main/resources/FML/` | The VirtualModels (resource center `http://openflexo.org/mom-challenge`). |
| `src/main/resources/AutomatedTests/` | The scenarios, as FML-scripts. |
| `src/test/java/` | The test harness: `MomChallengeAutomatedTests` runs every script, `MomChallengeValidationTest` validates every VirtualModel, `SavedArtefactsTest` compares the saved files with v2. |

Each script works in a fresh **workspace** (`MomChallengeWorkspace`): a temporary resource center
`http://openflexo.org/mom-challenge/workspace` holding copies of `inputs/github/v1` (under `v1/`) and of the v2 artefacts
(under `expected/`). Scripts change and save files there; the inputs are never touched.

## The VirtualModels

| VirtualModel | Artefact (format, technology adapter) | Concepts |
|---|---|---|
| `PartsCatalogue` | `catalogue.owl` (OWL 2, OWL TA) | `CatalogueComponent`: an individual with a `componentID`; its mass is read and written through the VIM4 chain component ← `characterizes` ← quantity ← `isAttributedTo` ← value.`hasDoubleNumber` |
| `BillOfMaterials` | `bom.json` (JSON TA) | `BomEntry`: an object of `components`; `calculated_total_mass_kg` as declared and as computed |
| `CommNetwork` | `comm-network.json` (JSON TA) | `CommNode`, `CommLink`: the communications **view** and its edits (rename, add) |
| `Requirements` | `requirements.csv` (CSV TA) | `Requirement`: a row; operator and threshold evaluated against a value |
| `VerificationReport` | `report.docx` (DocX TA) | the "Key: value" paragraphs of the report |
| `SatAlpha` | — (federation) | an instance of each of the five; `synchronize()`, `requirementStatus()`, `Impact` |

Nothing is copied into the VirtualModels: a concept instance points at the element of the artefact (individual, JSON
node, CSV row, paragraph) and reads or writes it there. The report is `report.docx`, the equivalent of `report.md` the
organisers provide, which the challenge allows: the Markdown adapter has no tables and drops them on save.

## Scenarios

| Script | Scenario | Checks |
|---|---|---|
| `T0_PartsCatalogue` | the catalogue alone | 6 parts, their VIM4 masses, a mass revised and saved |
| `T1_Baseline` | v1 | 322.0 kg, REQ001 SATISFIED, the federation is consistent (a synchronization changes nothing) |
| `T2_CatalogueChange` | ES.1 / MT.1 | T001 85.0 → 95.0 in the catalogue reaches the BOM, the total (342.0) and the report; 4 impacts, their causes |
| `T3_CommunicationsView` | ES.2 / MT.2 | rename and backup antenna in the view: links follow, ANT002 enters the BOM with its catalogue mass (15.0), 337.0 |
| `T4_RequirementViolated` | ES.1 + ES.2 / MT.3 | 357.0 kg, REQ001 NOT SATISFIED in the report, compared with the v2 of the organisers, then saved |

`SavedArtefactsTest` runs `T4` and compares the saved files with v2 **outside Openflexo**: the catalogue is an RDF graph
isomorphic to the v2 one (Jena), the two JSON files are the same trees, the report has the same paragraphs.

## How the questions are answered

Coverage as the solution template asks: FC fully covered, PC partially, NC not covered.

**MT.1 — change impact and reconciliation**

| Q | Answer | Cov. |
|---|---|---|
| 1 detection | No change listener: `synchronize()` compares each BOM mass with its part's mass in the catalogue, so a change is found whatever made it (Openflexo, Protégé, a text editor). | PC |
| 2 propagation | `SatAlpha.propagateCatalogueMasses()` writes the catalogue mass into the BOM entry, `updateTotalMass()` and `verifyRequirements()` follow. | FC |
| 3 automatic? | Semi-automatic: one explicit call propagates everything. | FC |
| 4 parameterisable | Each step is a behaviour of its own and can be called alone; there is no declarative policy. | PC |
| 5 granularity | Feature: one JSON field, one OWL literal, one paragraph. | FC |
| 6 impact structure | Every write is an `Impact` (artefact, element, feature, old → new) linked to the impacts that caused it: a graph catalogue → BOM → total → report. | FC |
| 7 composition | Impacts carry their run number and are kept across runs; `depth()` walks the causes. Graphs of different runs are not merged. | PC |

**MT.2 — views**

| Q | Answer | Cov. |
|---|---|---|
| 1 filtering | The view is the communications team's own artefact; its VirtualModel only knows its nodes and links. No on-demand filtering of the federation. | PC |
| 2 declarative rules | `select … from … where` queries (FML) define what the behaviours see. | PC |
| 3 derived from conformance models | No. | NC |
| 4 typed views | Yes: by the VirtualModel `CommNetwork` (`CommNode`, `CommLink`). | FC |
| 5 view → source | The view edits its file (`renameNode` keeps the links); `synchronize()` adds the new part to the BOM with its catalogue mass. | FC |
| 6 notification of the view | No notification; the view is re-read from its file. | NC |
| 7 source → view | Not needed in the scenario: nothing in the view is derived from the other artefacts. | NC |

**MT.3 — querying and validation**

| Q | Answer | Cov. |
|---|---|---|
| 1 total updated? | Yes, by `synchronize()`; `computedTotalMass()` gives it at any time. | FC |
| 2 mechanism | A behaviour sums quantity × mass per unit over the BOM entries. | FC |
| 3 manual intervention | One call. | PC |
| 4 automation | The same call can be made by any trigger; no scheduling in the prototype. | PC |
| 5 report updated | Yes: Actual Value and Status of REQ001 in `report.docx`, nothing else of the document is rewritten. | FC |
| 6 impact analysis by query | `requirementStatus(id)` evaluates a requirement from the models, whatever the report says; `impacts(run)` lists what a run changed. | FC |

## Running

From `openflexo-dev`:

    ./gradlew --continue :openflexo-integration-tests:mom-challenge:cleanTest :openflexo-integration-tests:mom-challenge:test

`BUILD SUCCESSFUL` is printed even when tests fail: read the `Results:` line.

## Platform findings

Met while writing the prototype, worked around here, not fixed:

- `OWLConcept.setPropertyValue(property, value)` ignores a literal value that is not a `String` (a `Double` mass is
  silently not written), and writes a `String` as a string literal, losing the `xsd:double` datatype (OWL-D-4). The
  prototype writes through `DataPropertyStatement.setDoubleValue`.
- `DocXDocument` does not redeclare `getResource()` with its own type (`JSONDocument` does), so `doc.resource` has no
  usable type in an FML-script and `new X(doc.resource)` finds no constructor (DOCX-D-4). The VirtualModels take the
  document itself and connect to `document.resource`.
- `parameters.x` in a behaviour is reported as deprecated by the 3.0 validation ("use the name of the argument"): the
  VirtualModels use the bare argument names.
