# SillyTavern — Inventory for Kotlin + Compose Multiplatform Rewrite (KotlinTavern)

> Source: shallow clone (`--depth 1 --branch release`) of
> `https://github.com/SillyTavern/SillyTavern.git`, commit `82b64a4`
> ("Merge pull request #6236 … release-1.19.1"), inspected 2026-12-07 in
> `/tmp/st-analysis` (not committed anywhere).
> Version: `1.19.1` (`package.json`). License: **AGPL-3.0**
> (`LICENSE`, `package.json: "license": "AGPL-3.0"`).
> Scope note: upstream SillyTavern only. No other Eduardo/DonZiage repo
> (incl. anything called "Local Tavern") was looked at, per task instruction.
> All paths below are relative to the repo root unless noted. LOC counts are
> `wc -l` on the cloned tree; treat as approximate (± vendored/lib files).

## 0. One-paragraph summary

SillyTavern (ST) is a Node 20+ / Express server plus a large framework-less
(jQuery, vanilla JS, Handlebars templates) single-page web app. The server is
a thin proxy/file-store: it serves `public/`, persists per-user data as
plain files under `data/<user-handle>/` (PNG character cards, `.jsonl` chats,
JSON world-info/presets/settings), keeps API keys server-side in
`secrets.json`, and forwards generation requests to ~25 external LLM/image/
speech providers. Almost all API calls are `POST`, even reads. The frontend
(`public/script.js`, 12,599 lines, plus `public/scripts/`, ~133k lines) owns
most of the product logic: prompt assembly, STscript slash commands, macros,
world-info scanning, swipes, group chats, TTS/STT, image gen, extensions.
A faithful Kotlin port therefore needs **file-format compatibility first**,
then a Ktor server mirroring the Express API, then a CMP UI — the UI is
~4× the server by LOC and is the long pole.

---

## 1. Top-level layout, `src/`, `public/`, `package.json`, entry point

### 1.1 Top level

| Path | What it is |
|---|---|
| `server.js` | Entry point (see §1.4) |
| `src/` | Server: Express app, endpoints, auth, tokenizers, utils (34 entries, §1.2) |
| `public/` | Web client: `index.html`, `script.js`, `scripts/`, CSS, locales, vendored libs (§1.3) |
| `default/` | Seed content copied into a fresh `data/` on first run: `config.yaml`, `content/` (settings, presets, themes, sample char Seraphina + Eldoria lorebook) |
| `data/` | Runtime user data root (default `dataRoot: ./data` in `default/config.yaml`); empty in repo, created at runtime |
| `plugins/` + `plugins.js` | Server plugins (git-cloned, opt-in via `enableServerPlugins`); empty in repo |
| `tests/` | Jest + Playwright tests (~13k LOC, incl. `tests/frontend/*.e2e.js`, macro/STscript tests) |
| `webpack.config.js` | Builds `public/lib.js` bundle from `public/lib.js` entry (npm deps → one ESM bundle, cached under `<DATA_ROOT>/_webpack`) |
| `Dockerfile`, `docker/`, `colab/`, `start.sh`, `Start.bat`, `recover.js` | Deployment / launch / password-recovery helpers |
| `LICENSE`, `README.md`, `CONTRIBUTING.md`, `SECURITY.md` | AGPL-3.0; README "License: AGPL-3.0" |
| `index.d.ts`, `jsconfig.json` | JSDoc type-checking surface (`ServerEventMap` etc.) |

### 1.2 `src/*.js` — each file, one line (25 files, 8,790 LOC total)

| File (LOC) | Purpose |
|---|---|
| `server-main.js` (490) | Builds the Express app: middleware stack (helmet, CORS, compression, cookie-session, CSRF via `csrf-sync`, whitelist, basic-auth), mounts routers, `/csrf-token`, `/version`, `/api/ping`, `/proxy/:url(*)` |
| `server-startup.js` (452) | `ServerStartup` class + `setupPrivateEndpoints()`: mounts all ~45 routers (§2), HTTP/HTTPS listen, deprecated-endpoint redirects |
| `server.js` entry → `src/server-main.js` via dynamic import (see §1.4) | — |
| `users.js` (1,219) | Multi-user accounts (node-persist store), per-user directories, login/session/CSRF middleware, static serving of user files, SSO (Authelia/Authentik), password hashing |
| `util.js` (1,600) | Shared helpers: config get/set, `getVersion()`, file/zip/sanitize helpers, `uuidv4`, logging/color |
| `prompt-converters.js` (1,451) | Provider prompt shaping: `convertClaudeMessages`, `convertGooglePrompt`, `convertMistralMessages`, `convertCohereMessages`, `convertAI21Messages`, `convertXAIMessages`, `convertTextCompletionPrompt`, `mergeMessages`, Claude/OpenRouter prompt-caching, reasoning-budget calculators |
| `constants.js` (582) | `USER_DIRECTORY_TEMPLATE`, `CHAT_COMPLETION_SOURCES` (25 sources), `TEXTGEN_TYPES` (15), per-provider allowed request-key allowlists, avatar size, unsafe extensions |
| `config-init.js` (253) | `initConfig()` / `addMissingConfigValues()`: reads/merges `config.yaml` (YAML), migrates legacy flat keys → nested keys |
| `command-line.js` (383) | `CommandLineParser` (yargs): `--dataRoot`, `--port`, `--listen`, `--basicAuthMode`, `--disableCsrf`, `--global`, SSL, etc. |
| `server-init.js` (12) | First-run init script (`npm run init`): calls config init |
| `server-directory.js` (3) | Exports repo-root path |
| `server-global.js` (5) | `FORCE_GLOBAL_MODE` launcher |
| `server-events.js` (21) | `serverEvents` EventEmitter + `EVENT_NAMES` |
| `express-common.js` (127) | JSON/urlencoded parsers, IP helpers (`getIpFromRequest`, forwarded-IP), rate-limit helpers |
| `additional-headers.js` (265) | Per-host / per-provider request-header overrides (`getOverrideHeaders`, `setAdditionalHeadersByType`) |
| `character-card-parser.js` (98) | PNG `tEXt` chunk read/write: `chara` (v2, base64 JSON) and `ccv3` (v3); v3 takes precedence on read |
| `charx.js` (405) | `CharXParser`: `.charx` ZIP bundles (card + sprites/backgrounds/assets, `embeded://` URIs), `persistCharXAssets()` |
| `byaf.js` (449) | `ByafParser`: BYAF character-bundle import format |
| `transformers.js` (148) | `sillytavern-transformers` (ONNX/Transformers.js) pipelines: `getPipeline(task)`, `getRawImage()` — classification, captioning, embedding, STT, TTS |
| `jimp.js` (63) | Jimp image pipeline (resize/crop/thumbnail formats incl. WASM webp/png/jpeg/avif) |
| `png/encode.js` (68) | PNG chunk re-encoding used by card writer |
| `fetch-patch.js` (40) | Patches `fetch` (local-file / MIME handling) |
| `request-proxy.js` (63) | Outgoing proxy (`ProxyAgent`, `requestProxy` config, bypass list) |
| `private-request-filter.js` (263) | SSRF guard: blocks server-side requests to private IPs unless allowlisted (`privateAddressWhitelist` config) |
| `healthcheck.js` (40) | Heartbeat file writer (`heartbeatInterval`, Docker healthcheck) |
| `plugin-loader.js` (293) | `loadPlugins()`: git-clone/update server plugins, mount their Express routers |
| `recover-password.js` (65) | CLI password recovery (`recover.js` entry) |

Subdirectories under `src/`: `endpoints/` (48 files, 23,136 LOC — §2),
`endpoints/backends/` (`chat-completions.js` 2,995; `text-completions.js` 646;
`kobold.js` 281; `google-models.js` 99), `middleware/` (10 files, 605 LOC:
`basicAuth`, `whitelist`, `hostWhitelist`, `corsProxy`, `cacheBuster`,
`accessLogWriter`, `multerMonkeyPatch`, `userCss`, `validateFileName`,
`webpack-serve`), `tokenizers/` (9 model files, no JS: `llama.model`,
`llama3.json`, `claude.json`, `gemma/jamba/mistral/nerdstash/nerdstash_v2/yi.model`),
`vectors/` (9 files, 674 LOC: `embedding.js` + one per vector provider —
OpenAI, Cohere, Google, Ollama, llama.cpp, Nomic, vLLM, Extras),
`git/client.js` (138), `validator/TavernCardValidator.js` (169),
`electron/` (5 files, 62 LOC), `types/` (`spec-v2.d.ts`, `byaf.d.ts`).

### 1.3 `public/` layout

| Path | What it is |
|---|---|
| `index.html` (8,231 lines) | The entire app shell: top bar, left drawer (AI Response Configuration), right drawer (character/chat list), chat area, send form, world-info/backgrounds/persona panels, settings drawers, hidden popups. No framework — plain HTML + `data-i18n` attributes |
| `script.js` (12,599 lines) | Main client orchestrator: imports nearly everything in `scripts/`, boot, chat rendering/generation loop, event wiring |
| `scripts/` (82 top-level files + subdirs; 133,678 LOC incl. subdirs) | All client logic (§4) |
| `scripts/extensions/` (15 bundled extensions, 38,039 LOC) | `assets`, `attachments` (Data Bank), `caption`, `connection-manager`, `expressions`, `gallery`, `memory`, `quick-reply`, `regex`, `shared.js`, `stable-diffusion`, `token-counter`, `translate`, `tts`, `vectors` + `third-party/` (user-installed, served from user data) |
| `scripts/slash-commands/` (27 files, 4,095 LOC) | STscript parser/executor classes (`SlashCommandParser`, `SlashCommandExecutor`, `SlashCommandClosure`, scopes, args) |
| `scripts/macros/` (18 files, 6,301 LOC) | `{{…}}` macro engine: `engine/MacroLexer.js` (398), `MacroParser.js` (227), `MacroCstWalker.js` (1,376), `MacroEngine.js` (416), `MacroRegistry.js` (829), `definitions/*.js` |
| `scripts/autocomplete/` (11 files, 4,656 LOC), `scripts/util/` (7 files, 674 LOC), `scripts/templates/` (59 HTML popup templates) | Autocomplete providers; small utils; Handlebars/popup HTML |
| `css/` (35 files, 13,027 LOC) + `style.css` | Hand-written CSS + Tailwind (`st-tailwind.css`); `mobile-styles.css`, per-feature CSS |
| `locales/` (18 files) | i18n: `lang.json` index + 17 translations (~100–280 KB each, e.g. `ru-ru.json`, `zh-cn.json`); `en.json` is `{}` (English is the literal source text) |
| `lib/` + `lib.js` (138 lines) | Vendored libs (jQuery 3.5.1, jQuery-UI, Select2, Cropper, Toastr, Showdown, JSZip, pdf.js…) + `lib.js` entry that webpack bundles to `dist`/`<DATA_ROOT>/_webpack` |
| `login.html`, `manifest.json`, `sounds/`, `img/`, `webfonts/`, `favicon.ico` | Login page, PWA manifest, notification sounds, default avatars/backgrounds |

### 1.4 Entry point & scripts (`package.json`, Node `>= 20`, `"type": "module"`)

- `server.js`: parses CLI (`src/command-line.js` → `globalThis.DATA_ROOT`,
  `globalThis.COMMAND_LINE_ARGS`), `process.chdir(serverDirectory)`, then
  `await import('./src/server-main.js')`.
- `npm start` → `node server.js`; `start:global` / `start:electron` /
  `start:deno` / `start:bun` variants; `init` → `node src/server-init.js`;
  `lint` → eslint over `src/**`, `public/**`; `plugins:update|install` →
  `node plugins.js …`. Default port **8000** (`default/config.yaml`).
- Key runtime deps (~90): `express`, `multer`, `helmet`, `cors`,
  `csrf-sync`, `cookie-session`, `body-parser`, `compression`, `ws`,
  `node-fetch`, `tiktoken`, `@agnai/sentencepiece-js`,
  `@agnai/web-tokenizers`, `sillytavern-transformers`, `vectra`,
  `node-persist`, `yaml`, `yargs`, `simple-git`, `isomorphic-git`,
  `archiver`, `yauzl`, `fflate`, `jimp/*` (many plugins), `handlebars`,
  `showdown`, `highlight.js`, `dompurify`, `chevrotain` (STscript/macro
  parsing), `fuse.js`, `diff-match-patch`, `seedrandom`, `droll`,
  `google-translate-api-x`, `bing-translate-api`, `wavefile`, `rate-limiter-flexible`.
  Dev deps are mostly `@types/*` + eslint + typescript (JSDoc-checked JS,
  not TS source).

---

## 2. Backend API surface

### 2.1 How routing works

`src/server-startup.js:setupPrivateEndpoints()` mounts one Express router
per feature under `/api/<name>` (47 mounts, `src/server-startup.js:141-…`);
`src/server-main.js` adds the root routes. Static user files are served by
`src/users.js` (`/characters/*`, `/backgrounds/*`, `/User Avatars/*`,
`/assets/*`, `/user/images/*`, `/user/files/*`,
`/scripts/extensions/third-party/*`). **Convention: nearly everything is
`POST`, including reads** (`/get`, `/all`, `/list`) — a Ktor mirror must
reproduce this, not "REST-ify" it. Route census by regex over `src/**/*.js`:
**~355 registrations total (~285 verb routes + ~70 `app/router.use` mounts)**.
Selected auth-adjacent root routes: `GET /`, `GET /login`, `GET /version`,
`GET /csrf-token`, `POST /api/ping`, `GET /callback/:source?` (OAuth),
`USE /proxy/:url(*)` (CORS proxy, gated by config).

### 2.2 Mounts → router file → sub-routes (method + path; purpose in one phrase)

| Mount | File (LOC) | Sub-routes (all `POST` unless noted) |
|---|---|---|
| `/api/characters` | `endpoints/characters.js` (1,688) | `/all` list cards · `/get` one card · `/chats` list chats for char · `/create` · `/rename` · `/edit` · `/edit-avatar` · `/edit-attribute` · `/merge-attributes` · `/delete` · `/import` (PNG/JSON/CharX/BYAF/URL) · `/duplicate` · `/export` (PNG with embedded card) |
| `/api/chats` | `endpoints/chats.js` (1,152) | `/save` · `/get` (returns parsed `.jsonl`) · `/rename` · `/delete` · `/export` · `/import` (Ooba/Agnai/CAI/KoboldLite/Chub formats) · `/search` · `/recent` · `/group/get|save|delete|info|import` |
| `/api/groups` | `endpoints/groups.js` (234) | `/all` · `/create` · `/edit` · `/delete` |
| `/api/worldinfo` | `endpoints/worldinfo.js` (157) | `/list` · `/get` · `/delete` · `/import` · `/edit` |
| `/api/settings` | `endpoints/settings.js` (381) | `/get` · `/save` · `/get-snapshots` · `/make-snapshot` · `/load-snapshot` · `/restore-snapshot` |
| `/api/presets` | `endpoints/presets.js` (103) | `/save` · `/delete` · `/restore` (per API source: openai/novel/kobold/textgen/instruct/sysprompt/reasoning) |
| `/api/secrets` | `endpoints/secrets.js` (644) | `/read` · `/find` · `/settings` · `/rename` · `/rotate` · `/delete` (multi-key vault, §2.3) |
| `/api/tokenizers` | `endpoints/tokenizers.js` (1,137) | 35 routes: `/openai|gpt2|claude|llama|llama3|qwen2|command-r|command-a|nemo|deepseek|gemma|jamba|mistral|yi|nerdstash|nerdstash_v2/{encode,decode}` + `/openai/count`, `/remote/kobold/count`, `/remote/textgenerationwebui/encode` |
| `/api/openai` | `endpoints/openai.js` (929) | `/generate-image` · `/generate-voice` · `/generate-video` · `/caption-image` · `/transcribe-audio` + sub-routers `USE /custom`, `/chutes/*`, `/electronhub/*`, `/groq/transcribe-audio`, `/mistral/transcribe-audio`, `/nanogpt|siliconflow/models/embedding` |
| `/api/backends/chat-completions` | `endpoints/backends/chat-completions.js` (2,995) | `/generate` (SSE streaming, prompt conversion, tool calls) · `/bias` (logit bias) · `/process` · `/status` + `USE /multimodal-models` |
| `/api/backends/text-completions` | `endpoints/backends/text-completions.js` (646) | `/generate` · `/status` · `/props` + `USE /ollama|llamacpp|tabby` |
| `/api/backends/kobold` | `endpoints/backends/kobold.js` (281) | `/generate` · `/status` · `/embed` · `/transcribe-audio` |
| `/api/google` | `endpoints/google.js` (641) | `/generate-image` · `/generate-video` · `/generate-voice` · `/generate-native-tts` · `/list-voices` · `/list-native-voices` · `/caption-image` |
| `/api/anthropic` | `endpoints/anthropic.js` (66) | `/caption-image` |
| `/api/azure` | `endpoints/azure.js` (88) | `/generate` · `/list` |
| `/api/novelai` | `endpoints/novelai.js` (481) | `/generate` · `/generate-image` · `/generate-voice` · `/status` |
| `/api/openrouter` | `endpoints/openrouter.js` (209) | `/credits` · `/models/providers` · `/models/multimodal` · `/models/image` · `/models/embedding` · `/image/generate` |
| `/api/nanogpt` | `endpoints/nanogpt.js` (138) | `/credits` · `/models/providers` |
| `/api/horde` | `endpoints/horde.js` (408) | `/status` · `/generate-text` · `/generate-image` · `/sd-models` · `/sd-samplers` · `/text-models` · `/text-workers` · `/task-status` · `/cancel-task` · `/caption-image` |
| `/api/volcengine` | `endpoints/volcengine.js` (136) | `/generate-voice` |
| `/api/minimax` | `endpoints/minimax.js` (227) | `/generate-voice` |
| `/api/sd` | `endpoints/stable-diffusion.js` (2,215) | `/generate` · `/models` · `/samplers` · `/schedulers` · `/ping` · `/set-model` · `/get-model` · `/sd-next/upscalers` + sub-routers for 17 image backends: `/comfy`, `/comfyrunpod`, `/together`, `/sdcpp`, `/drawthings`, `/pollinations`, `/stability`, `/huggingface`, `/chutes`, `/electronhub`, `/nanogpt`, `/bfl`, `/falai`, `/xai`, `/aimlapi`, `/zai`, `/workersai` |
| `/api/speech` | `endpoints/speech.js` (432) | `/synthesize` (TTS) · `/recognize` (STT) + `USE /pollinations|elevenlabs` |
| `/api/extra/classify` | `endpoints/classify.js` (55) | `POST /` classify · `/labels` |
| `/api/extra/caption` | `endpoints/caption.js` (29) | `POST /` image caption |
| `/api/translate` | `endpoints/translate.js` (409) | `/google` · `/bing` · `/deepl` · `/deeplx` · `/libre` · `/lingva` · `/onering` |
| `/api/search` | `endpoints/search.js` (466) | `/tavily` · `/serpapi` · `/serper` · `/searxng` · `/transcript` (YouTube) · `/koboldcpp` |
| `/api/vector` | `endpoints/vectors.js` (605) | `/insert` · `/query` · `/query-multi` · `/list` · `/delete` · `/purge` · `/purge-all` |
| `/api/extensions` | `endpoints/extensions.js` (534) | `GET /discover` · `/install` · `/update` · `/delete` · `/move` · `/switch` · `/branches` (git-backed third-party extensions) |
| `/api/backgrounds` | `endpoints/backgrounds.js` (156) | `/all` · `/folders` · `/upload` · `/delete` · `/rename` |
| `/api/sprites` | `endpoints/sprites.js` (289) | `GET /get` · `/delete` |
| `/api/avatars` | `endpoints/avatars.js` (65) | `/get` · `/upload` · `/delete` |
| `/api/themes` | `endpoints/themes.js` (38) | `/save` · `/delete` |
| `/api/images` | `endpoints/images.js` (155) | `/list/:folder?` · `/folders` · `/upload` · `/delete` |
| `/api/assets` | `endpoints/assets.js` (369) | `/get` · `/character` · `/download` · `/delete` |
| `/api/files` | `endpoints/files.js` (101) | `/upload` · `/delete` · `/sanitize-filename` |
| `/api/content` | `endpoints/content-manager.js` (1,124) | `/importURL` · `/importUUID` (Chub-style content discovery/import) |
| `/api/stats` | `endpoints/stats.js` (469) | `/get` · `/update` · `/recreate` |
| `/api/data-maid` | `endpoints/data-maid.js` (816) | `GET /view` · `/report` · `/delete` · `/finalize` (orphan-file cleanup) |
| `/api/backups` | `endpoints/backups.js` (73) | `/chat/get` · `/chat/download` · `/chat/delete` |
| `/api/image-metadata` | `endpoints/image-metadata.js` (741) | `POST /` · `/all` · `/cleanup` · `/folders` · `/folders/create|get|update|delete|assign|unassign|set-thumbnails` |
| `/api/moving-ui` | `endpoints/moving-ui.js` (17) | `/save` (panel layout preset) |
| `/api/quick-replies` | `endpoints/quick-replies.js` (32) | `/save` · `/delete` |
| `/thumbnail` | `endpoints/thumbnails.js` (312) | Thumbnail serving/generation (`bg`/`avatar`/`persona`, jpg/png per config) |
| `/api/users` | `endpoints/users-public.js` (211) + `users-private.js` (311) + `users-admin.js` (272) | Public: `/list` · `/login` · `/recover-step1|step2`; Private: `GET /me`, `/logout` · `/backup` · `/change-avatar|name|password` · `/reset-settings` · `/reset-step1|step2`; Admin: `/get` · `/create` · `/delete` · `/promote` · `/demote` · `/enable` · `/disable` · `/slugify` |

WebSocket: `ws` dependency is used (server + client streaming); the main
generation path is SSE (`text/event-stream`) via `public/scripts/sse-stream.js`
and the `/generate` handlers, not WS, for chat completions.

### 2.3 Auth / config / secrets

- **Config:** `default/config.yaml` (seed) → `<DATA_ROOT>/config.yaml`
  (YAML, `yaml` pkg; `src/config-init.js`, `src/util.js:getConfigValue()`).
  Sections: `dataRoot`, `port` (8000), `listen`, `listenAddress`,
  `protocol`, `ssl`, `whitelistMode` + `whitelist` (default `127.0.0.1`, `::1`),
  `basicAuthMode`, `enableCorsProxy`, `cors`, `requestProxy`,
  `enableUserAccounts`, `enableDiscreetLogin`, `perUserBasicAuth`, `sso`
  (Authelia/Authentik + `trustedProxies`), `hostWhitelist`,
  `privateAddressWhitelist` (SSRF), `sessionTimeout` (-1 = never),
  `disableCsrfProtection`, `securityOverride`, `logging`,
  `rateLimiting` (basic-auth / login / recovery / reset attempt caps),
  `forwardedHeaders`, `backups` (chat backups: 50 kept, 10 s throttle,
  integrity check), `thumbnails` (format jpg/png, quality 95, per-type dims),
  `performance` (`lazyLoadCharacters`, `memoryCacheCapacity: 100mb`,
  `useDiskCache`, request compression), `cacheBuster`, `allowKeysExposure`,
  `whitelistImportDomains`, `requestOverrides`, `extensions` (enabled,
  autoUpdate, default ONNX model IDs for classification/captioning/
  embedding/STT/TTS), `git.backend`, `enableDownloadableTokenizers`,
  provider tweaks (`openai`, `claude` caching, `gemini`, `mistral`,
  `ollama.keepAlive/batchSize`), `enableServerPlugins`.
  CLI/env overrides via `src/command-line.js` + `SILLYTAVERN_*` env vars
  (`src/util.js:keyToEnv`).
- **Auth:** single-user by default (`enableUserAccounts: false`,
  `DEFAULT_USER` handle `default-user`, admin, in `src/constants.js`);
  multi-user via `src/users.js` (node-persist store, salted password hash,
  cookie-session, `requireLoginMiddleware`, `setUserDataMiddleware`).
  Additional gates in `src/server-main.js`: IP whitelist
  (`middleware/whitelist.js`), optional basic auth
  (`middleware/basicAuth.js`, rate-limited), host whitelist
  (`middleware/hostWhitelist.js`), CSRF (`csrf-sync`, token from
  `GET /csrf-token`, `x-csrf-token` header), access log
  (`middleware/accessLogWriter.js`). Secrets never leave the server unless
  `allowKeysExposure: true`.
- **Secrets:** per-user `<DATA_ROOT>/<handle>/secrets.json`, managed by
  `SecretManager` (`src/endpoints/secrets.js`, `SECRET_KEYS`, ~60 keys:
  `api_key_openai`, `api_key_claude`, `api_key_makersuite`,
  `api_key_openrouter`, `api_key_novel`, `api_key_horde`, `api_key_mistralai`,
  `api_key_groq`, `api_key_deepseek`, `api_key_xai`, `api_key_gemini` via
  makersuite/vertexai, `api_key_elevenlabs`, `api_key_stability`,
  `api_key_cohere`, `api_key_togetherai`, `deepl`, `libre_url`, …).
  Each value: `{id, value, label, active}` — multiple keys per provider,
  rotation supported.

### 2.4 Data directories (per user)

`src/constants.js:USER_DIRECTORY_TEMPLATE` joined under
`<DATA_ROOT>/<handle>/` by `src/users.js:getUserDirectories()`:

```text
root=''  thumbnails[/bg|/avatar|/persona]  worlds  user  "User Avatars"
user/images  groups  "group chats"  chats  characters  backgrounds
"NovelAI Settings"  "KoboldAI Settings"  "OpenAI Settings"  "TextGen Settings"
themes  movingUI  extensions  instruct  context  QuickReplies  assets
user/workflows  user/files  vectors  backups  sysprompt  reasoning
+ _uploads (UPLOADS_DIRECTORY), secrets.json, settings.json at root
```

`default/content/` (197 files) seeds a new user: `settings.json`,
`user.css`, sample character Seraphina (PNG + 27 expression sprites),
`Eldoria.json` lorebook, backgrounds, themes (5), and presets (§3.4).
Chat backups live under `backups/`; `data/` itself is git-ignored runtime state.

---

## 3. Core data formats

### 3.1 Character Card v2 / v3 (`src/types/spec-v2.d.ts`, `src/character-card-parser.js`)

PNG file with the card JSON base64-encoded in a `tEXt` chunk:
`chara` = v2, `ccv3` = v3 (v3 wins on read; writer emits both, v3 derived
from v2 by flipping `spec`/`spec_version`). Plain `.json` cards are also
accepted on import. Validator: `src/validator/TavernCardValidator.js`.

```jsonc
// TavernCardV2 — spec: "chara_card_v2", spec_version: "2.0"
// v3: spec "chara_card_v3", spec_version "3.0" (same data shape)
{ "spec": "chara_card_v2", "spec_version": "2.0", "data": {
  "name": "Seraphina", "description": "...", "personality": "...",
  "scenario": "...", "first_mes": "...", "mes_example": "...",
  "creator_notes": "...", "system_prompt": "...",
  "post_history_instructions": "...",
  "alternate_greetings": ["..."],
  "character_book": { /* embedded CharacterBook, same shape as §3.3 */ },
  "tags": ["..."], "creator": "...", "character_version": "...",
  "extensions": { /* free-form, e.g. talkativeness, depth_prompt, etc. */ }
}}
```

Also: `.charx` ZIP bundles (`src/charx.js`: card + `assets[]` of type
`emotion|expression|background`, `embeded://` URIs) and BYAF bundles
(`src/byaf.js:ByafParser`). Avatar images are 512×768
(`AVATAR_WIDTH/HEIGHT`, `src/constants.js`).

### 3.2 Chat — JSONL (`src/endpoints/chats.js:getChatData()`, `saveChat`)

One JSON object per line, file `<DATA_ROOT>/<handle>/chats/<Character>/<file>.jsonl`.
First line is always a header; the rest are messages. `getChatData()` just
splits lines and `JSON.parse`s each — no schema migration on read beyond
`chat_metadata` handling.

```jsonc
{"chat_metadata": {}, "user_name": "unused", "character_name": "unused"}
{"name": "User", "is_user": true,  "send_date": "2026-12-07T09:00:00.000Z",
 "mes": "Hello", "extra": {}}
{"name": "Seraphina", "is_user": false, "send_date": "...", "mes": "...",
 "extra": { /* swipes: [...], media: [...], token_count, reasoning, … */ },
 "swipe_id": 0, "swipes": ["...alt replies..."]}
```

Notes: `send_date` is ISO-8601; `extra` is free-form (attachments, image
generation state, token counts, reasoning blocks, tool calls); `swipes[]` +
`swipe_id` implement alternate replies; group chats store per-member
messages in the same file plus a `<group>.json` in `groups/`; imports accept
Ooba/Agnai/CAI/KoboldLite/Chub shapes (`src/endpoints/chats.js:import*Chat`).

### 3.3 Lorebook / World Info (`src/endpoints/worldinfo.js`, `default/content/Eldoria.json`)

File: `<DATA_ROOT>/<handle>/worlds/<Name>.json`, top-level `{entries: {...}}`
(object keyed by uid; server rejects files without `entries`).
Entry fields (from `Eldoria.json` + `src/types/spec-v2.d.ts:CharacterBookEntry`):

```jsonc
{ "uid": 0, "key": ["eldoria", "wood"], "keysecondary": [],
  "comment": "eldoria", "content": "...{{user}}...{{char}}...",
  "constant": false, "selective": true, "order": 100, "position": 0,
  "disable": false, "displayIndex": 0, "addMemo": true,
  "group": "", "groupOverride": false, "groupWeight": 100,
  "sticky": 0, "cooldown": 0, "delay": 0, "probability": 100, "depth": 4,
  "useProbability": true, "role": null, "vectorized": false,
  "excludeRecursion": false, "preventRecursion": false,
  "delayUntilRecursion": false, "scanDepth": null,
  "caseSensitive": null, "matchWholeWords": null,
  "useGroupScoring": null, "automationId": "" }
```

Book-level (embedded `character_book` in a card): `name`, `description`,
`scan_depth`, `token_budget`, `recursive_scanning`, `extensions`, `entries[]`
(`keys`, `content`, `enabled`, `insertion_order`, `case_sensitive`,
`priority`, `id`, `selective`, `secondary_keys`, `constant`,
`position: before_char|after_char`). Client-side scanning/activation lives
in `public/scripts/world-info.js` (6,408 lines).

### 3.4 Settings & presets

- **`settings.json`** (per user, seeded by `default/content/settings.json`):
  top-level keys `firstRun`, `username`, `api_server`, `preset_settings`,
  `user_avatar`, `amount_gen`, `max_context`, `main_api`,
  `world_info_settings`, `textgenerationwebui_settings`, `swipes`,
  `horde_settings`, `power_user` (large UI-behaviour bag),
  `extension_settings`, `tags`, `tag_map`, `nai_settings`, `kai_settings`,
  `oai_settings`. Snapshots via `/api/settings/*-snapshot`.
- **OpenAI-style preset** (`default/content/presets/openai/Default.json`):
  `chat_completion_source` (`openai|claude|openrouter|…` — see
  `CHAT_COMPLETION_SOURCES`, 25 values), per-source model fields
  (`openai_model`, `claude_model`, `google_model`, `openrouter_model`, …),
  `temperature`, `frequency_penalty`, `presence_penalty`, `top_p/top_k/top_a`,
  `min_p`, `repetition_penalty`, `openai_max_context`, `openai_max_tokens`,
  `stream_openai`, `prompts[]` (`{name, system_prompt, role, content}` —
  the Prompt Manager ordering), `impersonation_prompt`,
  `new_chat_prompt`, `continue_nudge_prompt`, `bias_preset_selected`,
  `reverse_proxy`, `wi_format`, `scenario_format`, `personality_format`.
- **Text-completion preset** (`presets/textgen/Default.json`): `temp`,
  `top_p/k/a`, `tfs`, `epsilon/eta_cutoff`, `typical_p`, `min_p`, `rep_pen`
  (+range/decay/slope), `no_repeat_ngram_size`, `penalty_alpha`,
  `num_beams`, `length_penalty`, `min_length`, `encoder_rep_pen`,
  `freq/presence_pen`, `skew`, `do_sample`, `early_stopping`, `dynatemp`
  (+min/max/exponent), `smoothing_factor/curve`, `dry_*`, `add_bos_token`,
  `ban_eos_token`, `skip_special_tokens`, `mirostat_mode/tau/eta`,
  `guidance_scale`, `negative_prompt`, `grammar_string`, `json_schema`,
  `banned_tokens`, `sampler_priority[]`, `samplers[]`, …
- Other preset dirs under `default/content/presets/`: `novel/`, `kobold/`,
  `instruct/`, `sysprompt/`, `reasoning/`, `textgen/`, `openai/`,
  `quick-replies/`, `moving-ui/` (+ `themes/*.json`, `user.css`).
- **Groups:** `<handle>/groups/<id>.json` — member list, fav/avatar,
  generation settings; migrated by `migrateGroupChatsMetadataFormat()`
  (`src/endpoints/groups.js`).
- **Quick replies:** `<handle>/QuickReplies/<set>.json`
  (`{name, …}` sets, `/api/quick-replies/*`).

---

## 4. Frontend — screens/flows and biggest files

Single-page app, no framework. `public/index.html` (8,231 lines) holds every
panel; `public/script.js` wires them. Main surfaces (drawers/panels in
`index.html`): **chat** (message list, swipes, edit/regenerate/branch,
attachments, send box with slash-command + macro support); **character
manager** (right drawer: search/tags/favorites, create/edit card form,
import/export/duplicate, personas); **AI Response Configuration** (left
drawer: per-API presets — OpenAI/NovelAI/Kobold/TextGen — samplers, context,
streaming, logit bias, instruct mode); **World Info** (lorebook editor,
per-chat lorebooks, global WI); **Prompt Manager** (ordered system-prompt
injection, `PromptManager.js`); **backgrounds** (global/chat, folders);
**extensions panel** (install/enable/update, third-party); **user settings /
power-user** (themes, UI presets, hotkeys, data maid, backups, account/admin);
**login** (`login.html`). Flows that span client+server: generation
(prompt build → `/api/backends/*/generate` SSE → streaming render →
save via `/api/chats/save`); TTS/STT (browser + `/api/speech/*`,
`scripts/extensions/tts`); image gen (`/api/sd/*`, `scripts/extensions/stable-diffusion`,
ComfyUI workflows in `user/workflows`); vector/RAG chat memory
(`/api/vector/*`, `scripts/extensions/vectors`); translation
(`/api/translate/*`); search/grounding (`/api/search/*`).

Biggest client files (LOC, `public/scripts/` unless noted):

| File | LOC | Does |
|---|---|---|
| `public/script.js` | 12,599 | App boot + chat orchestration, generation loop, message rendering, all drawer wiring |
| `scripts/openai.js` | 7,396 | Chat-completion provider client: all 25 sources, streaming, tool calls, reasoning, model lists |
| `scripts/slash-commands.js` | 7,122 | STscript: built-in slash commands registry + execution (plus `slash-commands/` 4,095) |
| `scripts/world-info.js` | 6,408 | Lorebook scanning/activation, entry editor, chat lorebooks |
| `scripts/power-user.js` | 4,484 | Power-user settings (UI behaviour, import/export, themes, hotkeys) |
| `scripts/utils.js` | 3,133 | Shared client utils |
| `scripts/personas.js` | 3,006 | User personas (avatars, lorebooks, system prompts) |
| `scripts/tags.js` | 2,828 | Character tags/folders |
| `scripts/group-chats.js` | 2,491 | Multi-character group chats |
| `scripts/chats.js` | 2,424 | Chat list/load/save/search, swipes, branches |
| `scripts/variables.js` | 2,348 | Chat/global variables (`{{var}}`, scoped storage) |
| `scripts/extensions.js` | 2,324 | Extension loader: `manifest.json`, hooks, ordering, `callExtensionHook` |
| `scripts/PromptManager.js` | 2,144 | Ordered prompt injection / prompt manager UI |
| `scripts/backgrounds.js` | 1,865 | Backgrounds + folders |
| `scripts/textgen-settings.js` | 1,849 | Text-completion (Ooba/Kobold/etc.) settings UI |
| `scripts/reasoning.js` | 1,702 | Reasoning/thinking blocks |
| `scripts/textgen-models.js` | 1,529 | Model listing for text-completion backends |
| `scripts/RossAscends-mods.js` | 1,283 | Community UI mods folded in (timestamps, hotswap…) |
| `scripts/preset-manager.js` | 1,250 | Preset CRUD UI (all APIs) |
| `scripts/tokenizers.js` | 1,231 | Client token counting (calls `/api/tokenizers/*`) |
| `scripts/tool-calling.js` | 1,175 | Function/tool calling UI + execution |
| `scripts/macros/engine/*` | 6,301 total | `{{macro}}` lexer/parser/CST walker/engine/registry |
| `scripts/extensions/*` (bundled) | 38,039 total | 15 bundled extensions (see §1.3); each has `manifest.json` + `index.js` + `settings.html` + `style.css` |
| `scripts/popup.js` (971), `welcome-screen.js` (949), `nai-settings.js` (938), `user.js` (934), `BulkEditOverlay.js` (890), `instruct-mode.js` (870) | — | Popups/dialogs, first-run wizard, NovelAI settings, account UI, bulk edit, instruct templates |

Other notable client pieces: `sse-stream.js` (389, SSE parsing),
`streaming-display.js` (430), `message-formatter.js` (Markdown/HTML
rendering), `chat-templates.js`, `st-context.js` (311, shared app context
object), `events.js`, `i18n.js` (332, `data-i18n` translation),
`secrets.js` (1,293, key UI), `stats.js`, `data-maid.js`,
`extensions/regex` (regex scripts applied to input/output),
`extensions/quick-reply` (quick-reply sets + STscript buttons).

---

## 5. Counts and hardest parts to port

### 5.1 Counts (cloned tree, `wc -l`)

| Area | Files | LOC |
|---|---|---|
| Server `src/` total (JS) | ~110 JS files | **33,642** |
| — `src/endpoints/` (incl. `backends/`) | 48 | 23,136 |
| — `src/*.js` root | 25 | 8,790 |
| — `src/middleware/` | 10 | 605 |
| — `src/vectors/` | 9 | 674 |
| — `src/git/`, `src/png/`, `src/validator/`, `src/electron/` | 9 | ~437 |
| Client `public/scripts/` (JS, incl. subdirs) | ~345 JS | **133,678** |
| Client `public/script.js` + `index.html` | 2 | 12,599 + 8,231 |
| Client `public/` all (JS+HTML+CSS) | 592 files total in `public/` | ~178,800 |
| **JS total, `src/` + `public/`** | **326 JS files** | **~183,500** |
| `src/` + `public/` all files | 703 | — |
| Tests | ~40 files | ~12,983 |
| Locales | 18 JSON | ~2 MB (17 translations) |
| Default seed content | 197 files | — |

Rule of thumb: **server ≈ 34k LOC, client ≈ 150k LOC, total ≈ 183k LOC**
excluding tests/locales. The client dominates and is mostly untyped JS
with direct DOM manipulation — there is no component model to map 1:1 to
Compose; the port is a re-implementation guided by behaviour, not a
transpilation.

### 5.2 Hardest parts (ranked)

1. **Tokenizers** (`src/endpoints/tokenizers.js` 1,137 + `src/tokenizers/`):
   exact token counts per model family — tiktoken (BPE), SentencePiece
   `.model` files (Llama/Mistral/Gemma/Yi/Jamba/NerdStash),
   `@agnai/web-tokenizers` JSON tokenizers (Claude/Llama3/Qwen2/Command-R/A/
   Nemo/DeepSeek). Kotlin needs a BPE implementation + SentencePiece
   model loading (no mature KMP SentencePiece; likely JNI/JVM-only first,
   or port the vocab/merge tables), plus remote-tokenizer fallbacks.
2. **STscript + macros** (`slash-commands.js` 7,122 + `slash-commands/` 4,095
   + `macros/` 6,301; server has no equivalent — client-only; Chevrotain
   grammar): a full scripting language (closures, scopes, variables,
   control flow, async commands, autocomplete). Needs a Kotlin parser/
   interpreter; biggest single correctness risk after tokenizers.
3. **Prompt assembly / converters** (`src/prompt-converters.js` 1,451 +
   `public/scripts/PromptManager.js` 2,144 + `openai.js` 7,396): per-provider
   message reshaping (Claude prefill/caching, Gemini thought signatures,
   Cohere/Mistral/AI21 quirks, strict vs. non-strict merging, reasoning
   budgets). Behavioural, heavily tested upstream — port with the upstream
   tests as oracle.
4. **Extensions system** (38k LOC bundled + unbounded third-party JS):
   dynamic JS loading, `manifest.json` hooks, direct DOM access. A CMP
   port cannot run JS extensions natively; needs a deliberate scope cut
   (built-in equivalents first, plugin API later — e.g. a Kotlin extension
   interface, not JS execution).
5. **Streaming generation** (SSE across `chat-completions.js` 2,995,
   `text-completions.js`, `sse-stream.js`, `streaming-display.js`):
   incremental JSON/SSE parsing, partial tool calls, reasoning blocks,
   stop/cancel, token counting while streaming. Ktor SSE client + Compose
   state flow is the natural shape, but parity of edge cases is work.
6. **Character-card / PNG / CharX / BYAF** (`character-card-parser.js`,
   `charx.js`, `byaf.js`, `png/encode.js`): PNG `tEXt` chunk surgery
   (`chara`/`ccv3`), ZIP parsing, image transcoding/thumbnails (Jimp).
   Doable with `kotlinx-io` + a PNG chunk reader/writer; thumbnails need
   platform image codecs (expect platform-specific code).
7. **World-info engine** (`world-info.js` 6,408): keyword/secondary-key
   scanning, recursion, groups/weights, sticky/cooldown/delay/probability,
   depth/position, vectorized entries. Pure logic — portable, but large.
8. **Vectors / RAG** (`endpoints/vectors.js` 605 + `src/vectors/` 674 +
   `vectra` local index): local vector DB + 8 embedding providers; needs a
   KMP vector store (SQLite + float arrays is the pragmatic stand-in).
9. **ONNX / Transformers.js extras** (`src/transformers.js`,
   `sillytavern-transformers`): local classification/captioning/embedding/
   STT/TTS models. No KMP equivalent; defer or bridge to platform ML
   (or keep a tiny sidecar / cloud fallback).
10. **TTS/STT + image gen breadth** (`speech.js`, `stable-diffusion.js`
    2,215 with 17 image sub-backends, `google.js`, `horde.js`): many small
    provider clients; each is easy alone, the count is the cost. Port
    OpenAI-compatible first, add the rest incrementally.
11. **Legacy-web surface**: jQuery-era DOM, 8k-line `index.html`, 13k LOC
    CSS, 59 popup templates, 17 locales, swipe/branch/chat-backup
    integrity checks (`tests/chat-integrity.test.js`). UI parity is a
    long tail; decide explicitly what "done" means per screen.

---

## 6. Recommended Kotlin porting order

> Principle: **compatibility before features, server before UI, one
> provider before twenty-five.** Every phase should keep ST files readable
> by upstream ST (and vice versa) so users can migrate back and forth.
> Do not start Phase 3 UI until Phase 1 round-trips real user data.

### Phase 0 — Scaffold (1–2 weeks)
- New public repo (AGPL-3.0 `LICENSE` + attribution to SillyTavern upstream,
  see §7), Gradle multiplatform project: `shared` (common domain),
  `server` (Ktor/JVM), `composeApp` (CMP: Android/Desktop; iOS later).
- CI (GitHub Actions): build + test on push/PR; `detekt`/lint; license check.
- Decide the KMP dependency set up front: `kotlinx.serialization`,
  `kotlinx-io`, Ktor client/server, `kotlinx-datetime`, SQLDelight (optional,
  later), Coil/CMP image loading (later).
- Port the upstream test fixtures that are pure data (card validator,
  chat-integrity, prompt-converter cases in `tests/`) as the oracle suite.

### Phase 1 — Domain models + file compatibility (first real milestone)
- `kotlinx.serialization` models: `TavernCardV2/V3` (§3.1), `ChatMessage` +
  JSONL read/write (§3.2), `WorldInfo` book + entries (§3.3),
  `Settings` (§3.4), presets (OpenAI/TextGen/Novel/Kobold/Instruct/
  Sysprompt/Reasoning), groups, quick replies, secrets vault shape.
- PNG `chara`/`ccv3` chunk reader/writer (`kotlinx-io`), `.charx` ZIP
  reader, JSON card import/export. **Acceptance: open a real ST `data/`
  directory, list characters/chats/lorebooks, and re-save byte-equivalent
  (modulo formatting) files that upstream ST still opens.**
- Config: `config.yaml` reader (YAML — use a KMP YAML lib or JVM-only
  SnakeYAML in `server` first), `USER_DIRECTORY_TEMPLATE` layout, per-user
  directories, thumbnails (JVM `ImageIO` first; platform codecs later).
- Tokenizer spike (feeds Phase 2): BPE/tiktoken port for the OpenAI family
  first; SentencePiece as a follow-up spike before committing to it.

### Phase 2 — Ktor server mirroring the Express API
- Ktor (JVM) server on port 8000: static file serving, cookie sessions,
  CSRF, IP whitelist, basic auth, multi-user accounts (`src/users.js`),
  `secrets.json` vault, CORS proxy + SSRF filter.
- Route mirror in dependency order: `/api/settings`, `/api/characters`,
  `/api/chats`, `/api/groups`, `/api/worldinfo`, `/api/presets`,
  `/api/secrets`, `/api/backgrounds|avatars|themes|images|assets|files`,
  `/api/stats`, `/api/backups`, `/api/data-maid`, `/api/tokenizers`,
  then generation backends (§2.2). Keep the `POST`-for-reads convention
  and the exact mount paths so the existing web client (or a thin test
  client) can talk to the Kotlin server during development.
- SSE streaming for `/api/backends/chat-completions/generate` (+
  text-completions/kobold), prompt converters (§5.2 #3) as pure shared code.
- **Acceptance: upstream web client (`public/`) pointed at the Kotlin
  server can list characters, open a chat, and generate a reply.**

### Phase 3 — CMP UI
- Replace `index.html`/`script.js` screen by screen, thinnest-first:
  1) character list + chat view + send box (read-only chat, then send/
  regenerate/swipes), 2) character create/edit, 3) settings + AI config
  drawers, 4) lorebook editor, 5) presets/prompt manager, 6) personas/
  groups/tags/backgrounds, 7) extensions panel (built-ins only).
- Shared ViewModels in `shared`; platform UI in CMP. Markdown rendering,
  streaming display, and message list virtualization are the UI risks —
  spike them early. i18n: reuse upstream locale JSONs via a CMP
  string-resource loader (English source strings first).
- **Acceptance: the CMP app (desktop first) does a full chat session
  against the Phase-2 server without the web client.**

### Phase 4 — Providers (incremental, after Phase 2/3 core works)
- Order by usage and by how much they share the OpenAI shape:
  1) OpenAI-compatible chat completions (OpenAI, OpenRouter, Groq, DeepSeek,
     xAI, custom, Chutes, etc. — one code path, per-source model lists),
  2) Claude (Anthropic direct + OpenRouter-Claude caching/prefill),
  3) Google Gemini/VertexAI, 4) text-completion backends (Ollama, llama.cpp,
     KoboldCpp, Tabby, textgen-webui), 5) NovelAI, 6) AI Horde,
  7) image generation (OpenAI images → SD/ComfyUI → the rest),
  8) TTS/STT (OpenAI/ElevenLabs/Google native → local ONNX later),
  9) translate/search/vectors/classify/caption (small, independent).
- Each provider: thin Ktor-client wrapper + its prompt converter +
  its settings/preset fields + a test against the upstream fixture or a
  recorded response. Keep API keys server-side only (never in the CMP
  client bundle beyond the existing secrets flow).

### Explicitly deferred (decide, don't drift)
- JS third-party extensions (needs a new Kotlin plugin API; §5.2 #4).
- Local ONNX models (Transformers.js) — cloud providers first.
- Electron/desktop packaging, Deno/Bun launchers, server plugins
  (`plugins/`), SSO (Authelia/Authentik) — after core parity.
- iOS target — after Android/Desktop CMP is stable.

## 7. License / attribution notes for the new public repo

- Upstream is **AGPL-3.0** (`LICENSE`, `package.json`). A public rewrite
  derived from / interoperable with it must stay AGPL-3.0 (or a compatible
  licence only if the work is genuinely independent — do not assume that),
  keep the upstream copyright/license notices, and state that it is a
  rewrite inspired by / compatible with SillyTavern, not SillyTavern itself.
- Network use triggers AGPL §13: anyone running the Kotlin server for
  others must offer the corresponding source — CI should publish the source
  (it is public anyway) and the repo should keep a `NOTICE`/`ATTRIBUTION`
  file naming SillyTavern and its licence.
- Do **not** copy upstream code verbatim into the Kotlin repo (different
  language makes that moot for most files, but the same applies to copied
  locale strings, default presets/themes, and seed content in
  `default/content/` — if those are reused, keep their upstream provenance
  and licence; if re-created, say so). File-format compatibility (reading
  `.jsonl`/PNG-card/`.json` files) is interoperability, not copying.
- This inventory itself is a factual survey, not a code copy.

## Appendix — where to look first (reading list)

| Question | Start here |
|---|---|
| How does the server boot / route? | `server.js`, `src/server-main.js`, `src/server-startup.js` |
| Where does user data live? | `src/constants.js` (`USER_DIRECTORY_TEMPLATE`), `src/users.js:getUserDirectories()` |
| Card / chat / lorebook shapes? | `src/types/spec-v2.d.ts`, `src/endpoints/chats.js`, `default/content/Eldoria.json` |
| How is a reply generated? | `src/endpoints/backends/chat-completions.js`, `src/prompt-converters.js`, `public/scripts/openai.js`, `public/script.js` |
| What is STscript / macros? | `public/scripts/slash-commands.js`, `public/scripts/slash-commands/`, `public/scripts/macros/` |
| How do extensions work? | `public/scripts/extensions.js`, `public/scripts/extensions/*/manifest.json`, `src/endpoints/extensions.js` |
| Tokenizers? | `src/endpoints/tokenizers.js`, `src/tokenizers/` |
| Auth / secrets? | `src/users.js`, `src/endpoints/secrets.js`, `default/config.yaml` |
| Tests to reuse as oracle? | `tests/tavern-card-validator.test.js`, `tests/chat-integrity.test.js`, `tests/prompt-converters.test.js`, `tests/frontend/Macro*.e2e.js` |
