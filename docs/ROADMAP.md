# KotlinTavern roadmap

Source of truth for scope: `docs/ST_INVENTORY.md` — inventory of
SillyTavern 1.19.1 (release, commit `82b64a4`), ~183,500 LOC of JS.
Server `src/` ~34k LOC, client `public/` ~150k LOC. The client is
~4× the server and is the long pole.

## Phase 0 — scaffold + CI ✅ (this commit)

- Public repo, AGPL-3.0 (`LICENSE` from gnu.org, `NOTICE.md` attribution).
- Gradle multi-module: `:shared` (KMP library), `:composeApp`
  (CMP Android + Desktop), `:server` (Ktor JVM).
- GitHub CI: `:shared:jvmTest`, `:server:test`,
  `:composeApp:compileKotlinDesktop`, `:server:build`.
- Minimal server: `/api/ping`, `/version`. Minimal UI: chat placeholder.

## Phase 1 — domain models + file compatibility

Acceptance: round-trip real SillyTavern `data/` without loss.

- Character Card v2/v3 incl. PNG `tEXt` `chara`/`ccv3` read/write,
  `.charx` ZIP bundles (later), BYAF import (later).
- JSONL chats (header + messages, swipes, `extra`), lorebooks,
  presets (OpenAI / TextGen / Novel / Kobold / Instruct / system /
  reasoning), `settings.json`, `config.yaml` subset, `secrets.json`
  handling (never log keys).
- Tests with fixtures copied from a real ST install (no default
  content copied from upstream without provenance).

## Phase 2 — Ktor server mirroring the Express API

Acceptance: the upstream web client works against this server for
core flows (list characters, open chat, send a message via a
stubbed provider).

- ~45 routers / ~285 verb routes in upstream, nearly all `POST`
  even for reads — mirror paths, request shapes and status codes.
- Per-user dirs `data/<handle>/`, auth/session/CSRF, file serving,
  `/api/ping`, `/version`, `/csrf-token`.
- Biggest endpoints first: `characters`, `chats`, `settings`,
  `users`, `tokenizers` (stub, then real tiktoken port).

## Phase 3 — CMP UI

Acceptance: chat, character list/detail, lorebook editor, settings
usable on Android + Desktop.

- Chat rendering + generation loop + swipes + regenerate, group
  chats, Visual Novel mode (later).
- Prompt assembly, World Info scanning, macros / STscript (hardest
  client parts — scoped, iterative).
- Extensions: JS extension system cannot be ported 1:1; define a
  Kotlin extension API instead. Bundled extensions reimplemented
  selectively (regex, quick-reply, TTS, …).

## Phase 4 — providers, then improvements

- OpenAI-compatible first (covers OpenAI, OpenRouter, llama.cpp,
  Ollama, Tabby, text-generation-webui), then Claude, Gemini,
  text-completion, NovelAI, Horde.
- Image generation (Stable Diffusion / ComfyUI / A1111), TTS/STT.
- Vectors / RAG, tokenizers (tiktoken + SentencePiece `.model`).
- Only after parity on the core: the improvements planned for
  Local Tavern (kept separate; that repo has not been consulted).

## Explicitly out of scope for parity

- Copying upstream default content, themes, translations or
  vendored JS libraries verbatim.
- Running JS extensions unmodified.
- ONNX / Transformers.js extras — evaluate a Kotlin equivalent later.
