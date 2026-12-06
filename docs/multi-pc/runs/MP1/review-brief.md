# MP1 review brief (fresh context, READ-ONLY)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP1/build-brief.md` and `build-report.md`,
spec `docs/multi-pc/spec.md` (Q154, Q160), red-team `docs/multi-pc/runs/MP-RT/red-team-report.md` m1, m3.

## Scope
`git diff -- server docs/protocol.md CHANGELOG.md` plus the new `server/internal/httpapi/pcname.go`, `pcname_test.go`.
MP2 (`android/`) is uncommitted in the same tree: ignore it except for the decoder checks below.

## Check
1. Old phones: re-verify the builder's cites that the phone's `/v1/me` and pair-201 decoders ignore unknown keys
   (`android/app/src/main/java/io/github/justcallmesu/aristotle/data/ServerClient.kt`, `RpcFrames.kt`). Use `git show HEAD:<path>`
   (the released code), and also the v2.3.0 tag (`git show v2.3.0:<path>`). Is there any OTHER client of these endpoints
   (desktop app `desktop/`, scripts, `install.sh`) with a strict decoder?
2. Sanitiser: anything a hostname can carry that still reaches the phone unsafely (surrogates, NUL, very long, only spaces,
   combining marks only, U+2028/2029 line separators — category Zl/Zp)? Decide whether Zl/Zp/Zs-other must also go.
3. Wiring: `serve.go` computes the name once; the builder repeated the first-dot cut instead of `discovery.ShortHost`. Is the
   name identical to the mDNS one for every hostname the PC can have (MP5 compares them)? The `newServer` wiring has no test:
   is a test cheap?
4. Docs: protocol.md rows correct; no `ProtocolVersion` change; CHANGELOG bullet.
PM mutants already caught: M11 (format chars kept) by `TestCleanPCName/bidi_override`, `zero_width_joiner`, `all_control`;
M12 (empty name sends pc) by `TestMeOmitsPCWhenNameEmpty`, `TestPairReplyOmitsPCWhenNameEmpty`. Hunt elsewhere.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP1/review-report.md`. Experiments in a scratch copy under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp1-review/`. No git checkout/restore/stash/reset/commit. Shell: one simple
command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. Do not
touch the running aristotle-server. Do not edit skills, memory or agent config.

## Output
Verdict (APPROVE / CHANGES-REQUIRED) + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix).
