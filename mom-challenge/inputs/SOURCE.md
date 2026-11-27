# Inputs of the MoM Challenge 2026 — Satellite Configuration

Downloaded on 2026-11-26. Kept unchanged: the prototype works on copies placed in the resource
center (`src/main/resources/Artefacts`). Licence of the challenge material: CC-BY 4.0.

- Challenge page: https://mom2026.wp.imt.fr/mom-challenge/ (MoM 2026 workshop, MoDELS 2026).
- `zenodo/` — Zenodo record https://zenodo.org/records/19608752 (DOI 10.5281/zenodo.19608752,
  version 2, 2026-04-18). md5 checked against the record:
  - `challenge.pdf` — challenge description (authoritative) `80d12272e9a566c0a89fe3059a5792d3`
  - `README.md` — record readme `6b08a23c6ce12173cca88f3ec5c723e7`
  - `artefacts.zip` — sample artefacts `129ae0e780a133bcd8ba1fa2cba07e37`
  - `solution-template-LaTeX.zip` — template of a solution paper `48e11c3b1550d78338e3ce6de209674f`
    (also on Overleaf: https://www.overleaf.com/latex/templates/2026-model-management-challenge-template/mtwngxqjdrms)
- `github/` — https://github.com/mom-challenge/satellite-config at commit
  `72e715ad8310f4e7a2331bd3ff233ea9ddb550c2`. Byte-identical to the content of `zenodo/artefacts.zip`,
  so it is kept once, extracted.
  - `v1/` baseline (322.0 kg, REQ001 SATISFIED), `v2/` after MT.1 + MT.2 (357.0 kg, NOT SATISFIED).
  - Each role folder holds the reference format and the equivalent ones provided by the organisers
    (`bom.xml`, `comm-network.xml`, `requirements.xlsx`/`.ods`, `report.docx`).
