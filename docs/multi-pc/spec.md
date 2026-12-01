# Multi-PC — spec (DRAFT, discovery running)

Status: discovery (MP0). No design yet. Out of scope in v1 (`docs/spec.md:38`); prior decision Q25 (`docs/spec.md:92`):
"v1: one PC, profile switching. Connection code keyed per PC so multi-PC is additive."

## 1. Why
User 2026-12-01: the phone is paired with one PC at a time; switching between little-boy and cachyos-asus-1 means unpair + re-pair
(losing that PC's settings and drafts, `android/app/src/main/java/io/github/justcallmesu/aristotle/data/PcRecords.kt:22-36`). He
asked for switching between PCs without re-pairing.

## 2. Decisions
| Id | Decision | Source | Consequence |
|---|---|---|---|
| Q148 | Start the multi-PC spec now, in parallel with the 2.3.0 phone checks; discovery first, design after. | User 2026-12-01 ("sure") | Read-only discovery (MP0), then business questions to the user. |
