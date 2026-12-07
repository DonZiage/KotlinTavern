# KotlinTavern

SillyTavern reimplemented in **Kotlin + Compose Multiplatform** — a Kotlin-first
LLM frontend for power users.

> **Status: Phase 0 — scaffold + CI.** The project builds, the server answers
> `/api/ping`, and the shared domain models can round-trip SillyTavern
> character cards, chats and lorebooks. The full chat UI and providers are
> being ported in phases — see `docs/ROADMAP.md`.
>
> This is **not** SillyTavern, and it is not affiliated with or endorsed by
> the SillyTavern team. It is a clean-room reimplementation in Kotlin,
> compatible with SillyTavern's file formats so existing characters, chats
> and lorebooks keep working.

Upstream: [SillyTavern/SillyTavern](https://github.com/SillyTavern/SillyTavern)
(v1.19.1, commit `82b64a4`, analysed 2026-12-07 — see
`docs/ST_INVENTORY.md`). Upstream is ~183,500 lines of JavaScript:
a Node/Express server (`src/`, ~34k LOC) plus a framework-less jQuery
single-page app (`public/`, ~150k LOC). The client is ~4× the server and
is the long pole of the port.

## License — AGPL-3.0, please read

This project is licensed under the **GNU Affero General Public License v3.0**
(`LICENSE`). SillyTavern is AGPL-3.0, and a derivative / reimplementation
that reuses its design, formats and behaviour must stay AGPL-3.0:

- Keep `LICENSE` and `NOTICE.md` (attribution) intact.
- Any modified version you run on a network server must offer its source
  to that server's users (AGPL §13).
- Do not relicense any part of this project under a closed or
  non-copyleft license. Contributions are accepted under AGPL-3.0 only.

See `NOTICE.md` for full attribution and provenance.

## What it is (goal)

- One codebase, Kotlin everywhere: shared domain + networking in
  `shared/`, Compose Multiplatform UI in `composeApp/` (Android + Desktop
  first, iOS / Web later), Ktor server in `server/` (JVM, port 8000,
  mirroring SillyTavern's Express API).
- **Format-compatible first:** Character Card v2/v3 (PNG `tEXt` `chara` /
  `ccv3`), JSONL chats, lorebooks, presets and `settings.json` read and
  write exactly like SillyTavern, so a user can point KotlinTavern at an
  existing SillyTavern `data/` directory.
- **Providers second:** OpenAI-compatible first, then Claude, Gemini,
  text-completion backends, NovelAI, Horde, image generation and TTS/STT.

## Layout

```
shared/      Kotlin Multiplatform library: domain models, serialization,
             prompt / lorebook / chat logic (commonMain, JVM + Android)
composeApp/  Compose Multiplatform app: Android + Desktop (JVM)
server/      Ktor (Netty) server: mirrors SillyTavern's /api/* surface
docs/        ROADMAP.md, ST_INVENTORY.md
.github/     CI: build + test on every push / PR
```

## Build

Requires JDK 21 and Gradle 8.14.3 (CI installs both via
`gradle/actions/setup-gradle` — no wrapper jar is committed).

```bash
gradle :shared:jvmTest :server:test
gradle :composeApp:compileKotlinDesktop
gradle :server:run          # serves on http://127.0.0.1:8000
curl http://127.0.0.1:8000/api/ping
```

Android: open in Android Studio (Giraffe+ / Ladybug+) and run `composeApp`.

## Roadmap

Phase 0 — scaffold + CI (this commit) ·
Phase 1 — domain models + file compatibility (round-trip real ST `data/`) ·
Phase 2 — Ktor server mirroring the Express API ·
Phase 3 — CMP UI (chat first) ·
Phase 4 — providers, then the improvements planned for Local Tavern.

See `docs/ROADMAP.md`.
