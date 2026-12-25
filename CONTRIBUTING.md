# Contributing to Flasher

Thank you for contributing! Flasher follows a **Spec-Driven Development (SDD)** workflow so every change stays intentional, well-scoped, and easy for both humans and AI agents to pick up.

---

## 1. Workflow

1. **Pick an issue or roadmap item** from [`issue.md`](./issue.md) or [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md).
2. **Check or create a spec** in [`docs/specs/`](./docs/specs/). For new features not yet specified, copy [`docs/specs/_template.md`](./docs/specs/_template.md).
3. **Branch from the active integration branch** (never commit rework directly to `master` while `V0.0.1` is preserved as the baseline):
   - `feat/<short-name>` — new features
   - `fix/<short-name>` — bug fixes (reference ID, e.g., `fix/bug-003-scope-leak`)
   - `refactor/<short-name>` — internal cleanup/architecture
   - `docs/<short-name>` — specs, README, guides
   - `chore/<short-name>` — build, dependencies, CI
4. **Keep commits small and focused** using Conventional Commits:
   - `feat: add MorseEncoder unit tests`
   - `fix: serialize torch calls with mutex (BUG-003)`
   - `docs: update roadmap spec`
5. **Run verification before opening a PR**:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   ```
6. **Update [`issue.md`](./issue.md)** by checking off resolved issue IDs in the same PR.

---

## 2. PR Checklist

- [ ] Linked to an issue ID in `issue.md` and/or a spec in `docs/specs/`
- [ ] Follows coding guardrails in [`AGENTS.md`](./AGENTS.md)
- [ ] No hardcoded UI strings, button hex colors, or dependency versions
- [ ] No `.idea/`, `.kotlin/`, `local.properties`, or build outputs committed
- [ ] Unit tests added/updated for new logic
- [ ] Verified on a real device if touching `FlasherService`, `CameraManager`, `AudioRecord`, or Screen brightness

---

## 3. Code Style

- Follow standard Kotlin official style (`kotlin.code.style=official` in `gradle.properties`).
- Lowercase package names (`data/torch`, `domain`, `service`, `ui/screen`, `ui/components`, `ui/theme`, `ui/viewmodel`).
- Prefer small, testable pure-Kotlin classes for timing, encoding, and signal processing.
