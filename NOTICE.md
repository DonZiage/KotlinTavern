# NOTICE — Attribution and provenance

## KotlinTavern

KotlinTavern is a reimplementation of SillyTavern in Kotlin +
Compose Multiplatform, written from scratch in Kotlin. It is not
affiliated with, sponsored by, or endorsed by the SillyTavern team.

Copyright for the Kotlin code in this repository belongs to its
contributors, licensed under the GNU Affero General Public License
v3.0 (`LICENSE`).

## SillyTavern (upstream)

SillyTavern — "LLM Frontend for Power Users" — is the work this
project reimplements and stays compatible with.

- Upstream repository: https://github.com/SillyTavern/SillyTavern
- Upstream version analysed for the port: 1.19.1, release branch,
  commit `82b64a4` ("Merge pull request #6236 … release-1.19.1"),
  inspected 2026-12-07.
- Upstream license: GNU Affero General Public License v3.0.
- Upstream copyright: SillyTavern contributors (see upstream
  `LICENSE`, `README.md` and commit history).
- Upstream credits (from its README): TavernAI 1.2.8 by Humi
  (MIT License); portions of CncAnon's TavernAITurbo mod used with
  permission; Visual Novel Mode inspired by PepperTaco; Noto Sans
  font by Google (OFL); lexer/parser by Chevrotain (Apache-2.0).

No upstream code, assets, default characters, lorebooks, themes or
translations have been copied into this repository. File formats
(character cards, JSONL chats, lorebooks, presets, settings) are
reimplemented from their public specifications and from observed
behaviour, so that user data remains interoperable. Where a format
or endpoint mirrors upstream, that is noted in code comments and in
`docs/ST_INVENTORY.md`.

## AGPL-3.0 obligations

This project is AGPL-3.0. If you modify it and run the modified
version on a network server, you must offer the Corresponding Source
of that version to the server's users (AGPL §13). Keep this file,
`LICENSE`, and the copyright notices in the source files intact.
