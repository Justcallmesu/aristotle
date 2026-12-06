# MP1 — server: PC name in `/v1/me` and the pair reply (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md` first (commands, hard rules), then
`docs/multi-pc/spec.md` (Q154, Q160), `docs/multi-pc/runs/MP-RT/red-team-report.md` §MINOR m1 and m3, `docs/protocol.md` §11.2.

## Goal
The phone needs a display name for each PC (Q154) and, at pairing time, a name to detect "same PC name, new certificate"
(Q160, red-team m1). Add an optional object `"pc": {"name": "<short hostname>"}` to:
1. `GET /v1/me` (`server/internal/httpapi/auth.go:43-48` `meResponse`, handler `meHandler` `:63-72`);
2. the `POST /v1/pair` 201 reply (`server/internal/httpapi/pair.go:32-36` `pairResponse`).

## Rules
- Name source: the same short hostname the mDNS announcement uses (`os.Hostname()` at `server/internal/app/serve.go:138`, cut at
  the first dot as in `server/internal/discovery/discovery.go:90-92`). Compute it ONCE at startup in the app layer and pass it
  through the httpapi dependencies (follow how `version` reaches `meHandler`); do not call `os.Hostname()` per request.
- Sanitise (red-team m3): drop Unicode control and format characters (categories Cc and Cf, which includes bidi overrides
  U+202A-202E and U+2066-2069), trim spaces, cap at 64 bytes on a UTF-8 rune boundary. One pure function with table tests.
- Empty after sanitising -> omit `pc` entirely (`omitempty` on a pointer), never send `"name": ""`.
- No `ProtocolVersion` / `MinPhoneProtocol` change: the field is additive.
- Old phones must keep working. VERIFY before building, cite file:line in the report, and STOP if either is false:
  (a) the phone's `/v1/me` decoder ignores unknown keys; (b) the phone's pair-201 decoder ignores unknown keys
  (`android/app/src/main/java/io/github/justcallmesu/aristotle/` — find where the pair response is parsed). The pairing QR
  payload is NOT touched (old apps refuse unknown keys there).
- Docs: add the field to `docs/protocol.md` (the `/v1/me` and pair sections, and a §11.2 additive-change row) and a CHANGELOG
  `## [Unreleased]` bullet ("Server: …").

## Non-goals
No Android change. No desktop change. No new endpoint. No rename-from-phone (that is phone-side only, MP6).

## Acceptance
- Tests: `/v1/me` includes `pc.name` when set and omits `pc` when the name is empty; the pair 201 reply includes it; sanitiser
  table (plain, dotted FQDN already cut, control chars, bidi override, long multi-byte name cut on a rune boundary, all-control
  -> empty). Seen RED first: write the tests, run them against the unchanged code (they fail), then implement.
- `cd server && go vet ./... && go test ./...` green; `gofmt -l` empty.
- PM gate: `GATE_ONLY=server bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP1` (you may run it; the PM runs it again).

## Files you may edit/create
`server/**` (Go code + tests), `docs/protocol.md`, `CHANGELOG.md` (one Unreleased bullet), `docs/multi-pc/runs/MP1/**`.
NOT yours (parallel workers): `android/**` (MP2), `docs/design/**` (MP6-D). Report a failure there as "not mine".

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore from your own copy or `git show HEAD:<f> > <f>`). Shell: one simple
command per call, or a script file run with plain `bash /abs/path.sh`; no `bash -c`, heredocs, `{ }` groups, chained `$(...)`;
a blocked command is not retried in the same form. Kill only PIDs you started. No installs. Do not touch the running
aristotle-server service, Hermes, or `~/.config/aristotle`. Do not edit skills, memory or agent config. Scratch:
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp1/`. Wait on long commands with the process tool's wait.

## Stop and ask if
An old-phone decoder would refuse the new key; the hostname is not available where you expected; a test needs the real service.

## Report
`docs/multi-pc/runs/MP1/build-report.md`: files changed, the two decoder cites, tests added (names) + RED evidence, gate result,
anything you assumed.
