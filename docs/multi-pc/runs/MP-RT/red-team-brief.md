# MP-RT — red-team the multi-PC plan (READ-ONLY, deep, fresh context)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/multi-pc/spec.md` (decisions Q148-Q155),
`docs/multi-pc/discovery.md` (facts + cites) and `docs/multi-pc/tickets.md` (MP1-MP7). Your job: break the plan BEFORE it is built.
Verify the discovery's key claims in the code (re-open cites) and attack the plan. Every finding VERIFIED (`full/path:line`) or
ASSUMED (what would confirm it).

## Attack
1. **Data migrations (MP3):** drafts keyed by session id -> per PC; connection history -> per PC; the single stock-alert slot -> per PC.
   Kill during migration, a migration run twice, an old app reading the new format (rollback), a new app reading data written
   by an old app after a rollback, keys colliding. Which PC do existing drafts/history belong to when the phone has one pairing,
   and when the user rolled back and re-paired in between?
2. **Switch races (MP4):** a switch while a relay is opening, a resume in flight, a stock long-poll answer arriving after the
   switch, a notification tap for the old PC after the switch, the terminal open, an app update download in progress, the
   chat page open on the old PC (route keys `rememberSaveable(pc.pcId)`), AE2's busy auto-retry and `ResumedSessions` (socket-
   generation keyed: confirm a switch always bumps the generation). LAN `found` reset (discovery §2 gap 1): is a reset enough, or
   can a found-address arrive from a discovery that started before the switch?
3. **Credential store (MP2):** activate/remove under concurrent `save`/`remember`, D28 (unreadable entry) wipe per entry, the
   Keystore token per entry, the pointer left empty with entries stored (old-build rollback), removal of the active PC.
4. **Same-PC detection (MP5, Q153):** fingerprint as PC identity — can two PCs share a fingerprint (copied state dir)? Can one PC
   change fingerprint (cert regenerated) and then appear as a new PC with the old row stale? Carry-over of profile/pins/drafts
   to the new pcId: atomic? what if the user cancels mid-pair?
5. **Revocation and security (Q152):** a forgotten PC keeps the token. Any path where the phone still sends that token (LAN
   discovery health checks, update checks, stock poll) after forgetting? Pin per PC never crosses PCs (a discovered address of
   PC A verified with PC B's pin)?
6. **PC name (MP1, Q154):** hostname in `/v1/me` as untrusted display text (length, control chars, RTL); rename storage; the
   server change is additive for old apps (confirm the app's JSON decoding ignores unknown keys for `/v1/me`, and the pairing
   payload is NOT touched).
7. **Missing tickets / ordering:** anything the plan forgot (the foreground notification naming the PC, What's new, connection
   history UI per PC, diagnostics export, app lock, quotes gate, Home mode), and whether MP6 needs a design pass first.

## Output
Write `docs/multi-pc/runs/MP-RT/red-team-report.md` (the only file you may write): findings ranked BLOCKER/MAJOR/MINOR with
evidence and the concrete change to the plan (which ticket, what acceptance criterion or test to add); a list of items that are
USER decisions (what the user would see differently) vs technical (PM decides); corrections to the discovery if any claim is wrong.

## Rules
READ-ONLY on the repo. Experiments only in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp-rt/`. No git
checkout/restore/stash/reset/commit/push. Shell: one simple command per call or a script run with plain `bash`; no `bash -c`,
heredocs, chained `$(...)`. Do not touch the phone, the PCs' services, Hermes. Do not edit skills, memory or agent config.
