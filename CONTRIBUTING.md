# Contributing to Flasher

Thank you for contributing! Flasher follows a **Spec-Driven Development (SDD)** workflow so every change stays intentional, well-scoped, and easy for both humans and AI agents to pick up.

---

## 1. Workflow

1. **Pick an issue or backlog item** from [`issue.md`](./issue.md) or [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md).
2. **Check or create a spec** in [`docs/specs/`](./docs/specs/). For new features not yet specified, copy [`docs/specs/_template.md`](./docs/specs/_template.md).
3. **Branch from `master`** (tag `V0.0.1` preserves the legacy V1.0 baseline; `V2.0.0` marks the rework; `V2.1.0` ships the Interactive OLED Dial UI):
   - `feat/<short-name>` — new features
   - `fix/<short-name>` — bug fixes (reference ID, e.g., `fix/bug-003-scope-leak`)
   - `refactor/<short-name>` — internal cleanup/architecture
   - `docs/<short-name>` — specs, README, guides
   - `chore/<short-name>` — build, dependencies, CI
4. **Keep commits small and focused** using Conventional Commits:
   - `feat: add Morse sidetone toggle`
   - `fix: serialize torch calls with mutex (BUG-003)`
   - `docs: update roadmap spec`
5. **Run verification before opening a PR**:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   ```
   *(For release/R8 changes, also verify `./gradlew assembleRelease`.)*
6. **Update [`issue.md`](./issue.md)** and the relevant spec status/checkboxes in the same PR.

---

## 2. PR Checklist

- [ ] Linked to an issue ID in `issue.md` and/or a spec in `docs/specs/`
- [ ] Follows coding guardrails in [`AGENTS.md`](./AGENTS.md)
- [ ] No hardcoded UI strings, button hex colors, or dependency versions
- [ ] No `.idea/`, `.kotlin/`, `local.properties`, keystores, APKs, or `app/release/` outputs committed
- [ ] Unit tests added/updated for new logic (currently 58 passing tests)
- [ ] Verified on a real device if touching `FlasherService`, `CameraManager`, `AudioRecord`, sensors, widgets, or screen brightness

---

## 3. Code Style

- Follow standard Kotlin official style (`kotlin.code.style=official` in `gradle.properties`).
- Lowercase package names (`data/audio`, `data/morse`, `data/prefs`, `data/sensor`, `data/torch`, `domain`, `service`, `ui/components`, `ui/screen`, `ui/theme`, `ui/viewmodel`, `widget`).
- Prefer small, testable pure-Kotlin classes for timing, encoding, color math, and signal processing.
