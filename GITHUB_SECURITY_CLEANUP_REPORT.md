# Derma Aline Aesthetics Skin Clinic — GitHub Security Cleanup Report

**Date:** December 7, 2026  
**Status:** Local history cleanup & verification **COMPLETE** *(Awaiting explicit owner review & manual GitHub remote synchronization; remote `origin` has NOT been pushed or force-pushed.)*

---

## 1. Original Repository Information
- **Original Workspace:** `c:\Users\APURV\OneDrive\Desktop\a My project\derma-aline` *(preserved completely untouched by history rewriting)*
- **Remote Origin:** `https://github.com/Apurv-dwivedi/derma_aline.git`
- **GitHub Visibility Check:** `private=False` (**Public** repository on `github.com`)
- **Original Branch / Refs:**
  - `refs/heads/main` -> `e35d506aebc31c6b3cc08b1633ae04553d9f458e`
  - `refs/remotes/origin/main` -> `e35d506aebc31c6b3cc08b1633ae04553d9f458e`
- **Original Tags:** None (`0` tags)
- **Original Commit Count:** `180` commits

---

## 2. Backup Verification
External backup created strictly outside the repository at `C:\Users\APURV\OneDrive\Desktop\derma-aline-security-backup-20261207` and preserved intact:
- **`derma_aline_mirror.git`:** Bare mirror clone verified with `git fsck --full` (`exit code 0`, `main` & `origin/main` at `e35d506aebc31c6b3cc08b1633ae04553d9f458e`).
- **`derma_aline_all.bundle`:** Complete portable bundle verified with `git bundle verify` (`3 refs`, `records a complete history`, `is okay`).
- **`working_tree_tracked.diff` / `working_tree_status.txt` / `working-tree-snapshot-latest\`:** Preserves all latest uncommitted working-tree security fixes and updated `.gitignore`.

---

## 3. Affected Historical Commits & Scrubbed Artifacts
Inspection of all `180` commits (including `dac8e34`, `b733897`, `c24e904`, `f4408c1`, surrounding commits, Spring `${ENV_VAR:fallback}` defaults, and commit messages) identified exposed credentials across the following paths and commits:

| Secret Category | Historical Commits | Affected File(s) / Target | Redacted Fingerprint(s) | Cleanup Action Applied |
| :--- | :--- | :--- | :--- | :--- |
| **Private Env File (`frontend/.env`)** | `dac8e34` (A), `c4345c2` (M), `27bb1fa` (M), `f4408c1` (D) | `frontend/.env` (`VITE_SUPABASE_ANON_KEY` / URL) | `len=46, sha256:a21838341f66` | Removed file path from all commits (`--invert-paths`) |
| **Supabase PostgreSQL Password & JDBC URL** | `dac8e34`, `1456bc9`, `520520d`, `d0b8569`–`f4408c1` | `backend/src/main/resources/application.properties` | Passwords `sha256:bc42e45bd288`, `efb5e8c21d2b`; URLs `sha256:d84a6630f0ba`, `036d2fded3d3`, `91b028acbe6f` | Replaced literals with `[REDACTED_SECRET]` across all blobs (`--replace-text`) |
| **Gmail SMTP App Password** | `dac8e34`–`f4408c1`, `7858060` | `application.properties`, `MailConfig.java`, `EmailService.java` | `len=16, sha256:9db1d2fe28af` | Replaced literal with `[REDACTED_SECRET]` across all blobs (`--replace-text`) |
| **Hardcoded JWT Signing Secret** | `dac8e34`–`b733897` | `JwtTokenProvider.java`, `application.properties` | `len=64, sha256:3354cfcf65c7` | Replaced literal with `[REDACTED_SECRET]` across all blobs (`--replace-text`) |
| **Admin & Staff Default Passwords** | `8759557`, `d0b8569`, `b733897`, `db72014`, `c24e904` | `AdminBootstrap.java`, `application.properties`, `backend/.env.example`, commit `c24e904` message | `sha256:3fcf3c8cde42`, `ec7c4f5b63a0`, `dae452fd49c5`, `8451d00a3408`, `583b8f9bfcaa`, `59b2a257b53e` | Replaced literals with `[REDACTED_SECRET]` in both file blobs (`--replace-text`) and commit messages (`--replace-message`) |

**Credential Rotation Confirmation:** Repository owner confirmed prior to execution that exposed credentials were rotated/revoked externally.  
**Temporary Expressions File Hygiene:** All `14` literal replacement rules were generated into `C:\Users\APURV\OneDrive\Desktop\derma-aline-security-backup-20261207\.tmp_replace_expr.txt` outside all repositories, overwritten with zero bytes, and deleted immediately after `git-filter-repo` completed (`TEMP_EXPR_FILE_SHREDDED=True`).

---

## 4. Clean Repository Location & Uncommitted Work Preservation
- **Rewritten Mirror:** `C:\Users\APURV\OneDrive\Desktop\derma-aline-clean-mirror-20261207.git` (`git-filter-repo` 2.47.0 executed strictly on this separate clone, never against the original workspace).
- **Clean Working Checkout:** `C:\Users\APURV\OneDrive\Desktop\derma-aline-clean-repo-20261207` (cloned from clean mirror, `origin` set to `https://github.com/Apurv-dwivedi/derma_aline.git`).
- **HEAD Tree Equivalence Check:** Verified `HEAD^{tree}` before vs after history rewrite is **100% identical** (`ea74ee5b2407b71559912634c4e6cea4208f366e`).
- **Uncommitted Security & Feature Updates Restored:** All `47` modified/new files (`.gitignore` hardening, guest booking OTP, admin step-up password authorization, DTO mass-assignment & pagination fixes, Flyway `V5` & `V6` migrations, `Privacy.jsx` updates, `PRODUCTION_READINESS_REPORT.md`, and tests) were restored into `derma-aline-clean-repo-20261207` with **`0` SHA-256 parity mismatches** (`PARITY_MISMATCHES=0`), while excluding any private `.env` files.
- **Database Migrations Preserved Intact:** `V1__baseline_schema.sql`, `V2__add_indexes_and_constraints.sql`, `V3__enable_rls.sql`, `V4__drop_stale_enum_check_constraints.sql`, `V5__normalize_legacy_columns_and_indexes.sql`, and `V6__postgresql_legacy_constraints_and_indexes.sql`.

---

## 5. `.gitignore` Changes Preserved
Updated root `.gitignore` to exclude:
- `.env`, `*.env`, `.env.*`, `creds.txt`, `*.creds`, `*.pem`, `*.p12`, `*.pfx`, `*.jks`, `*.key`, `application-secret.yml`, `application-secret.properties`, `logs/`, `*.log`, `node_modules/`, `dist/`, `target/`, plus local `frontend/.env*` / `backend/.env*` while preserving `!.env.example`, `!.env.*.example`, and `!application-example.yml`.

---

## 6. Branch, Tag & Commit Count Preservation
- **Refs in Clean Repository (`git show-ref`):**
  - `refs/heads/main` -> `4ee9895d2a8926c7e9f99ad03cacb6bd71f7af88`
  - `refs/remotes/origin/main` -> `4ee9895d2a8926c7e9f99ad03cacb6bd71f7af88`
  - `refs/remotes/origin/HEAD` -> `4ee9895d2a8926c7e9f99ad03cacb6bd71f7af88`
- **Tags:** `0` tags originally; `0` lost.
- **Commit Count Accounting:** `180` original commits -> `178` cleaned commits (`2` commits whose entire diff became empty after secret removal—the former `c24e904` admin default password update commit and `Remove duplicate JJWT dependency declarations from pom.xml`—were automatically pruned by `git-filter-repo`).

---

## 7. Secret Scanning & Git Integrity Verification Results
- **Gitleaks / TruffleHog Availability:** Neither `gitleaks` nor `trufflehog` binary is installed locally; verification was performed using a complete blob-level & commit-message Python secret scanner across all `178` rewritten commits plus the entire clean working tree.
- **Historical Path Removal Check:**
  - `git log --all --oneline -- frontend/.env` -> **EMPTY**
  - `git log --all --oneline -- backend/.env` -> **EMPTY**
  - `git log --all --oneline -- creds.txt` -> **EMPTY**
- **Redacted Secret Scan Across All 178 Commits & Working Tree:**
  - **0** exposed Brevo (`xkeysib-`), Resend (`re_`), Supabase (`sb_*`), private key, hardcoded password (`DermaAline#...`), or Spring fallback secret hits remaining.
  - Only 1 benign documentation pattern match appeared: `docs/DATABASE_RECOVERY.md` literal placeholder `jdbc:postgresql://...` (`sha256:00ec5dbcff`), containing zero credentials or hostnames.
- **Git Integrity Verification:** `git fsck --full` passed with **exit code `0`** (`reflog` expired and `git gc --prune=now` completed).

---

## 8. Application Test & Build Results (Executed Inside Clean Repository)
1. **Backend Suite (`mvn -f "C:\Users\APURV\OneDrive\Desktop\derma-aline-clean-repo-20261207\backend\pom.xml" clean test`):**
   - **PASSED:** **`Tests run: 99, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `31.734 s`).
2. **Frontend Dependencies, Lint & Production Build (`npm install`, `npm run lint`, `npm run build` in `derma-aline-clean-repo-20261207\frontend`):**
   - **PASSED:** `190` packages audited (**`0` vulnerabilities**), `eslint .` exited `0`, Vite 8.3.8 production bundle built cleanly in `1.37s` (`2220` modules transformed).

---

## 9. Manual GitHub Remote Synchronization Instructions (Awaiting Your Approval)

> **Important Consequence Notice:** Replacing rewritten history on `origin` (`https://github.com/Apurv-dwivedi/derma_aline.git`) changes every commit hash (`main` moves from `e35d506...` to `4ee9895...`). Wait for all collaborators to stop pushing before replacing `main`, and ensure you **never** merge old `e35d506` commits back into the rewritten branch.

1. **Pre-Push Verification in Clean Repository:**
   ```powershell
   cd "C:\Users\APURV\OneDrive\Desktop\derma-aline-clean-repo-20261207"
   git log --oneline -n 10
   git show-ref
   ```
   Verify only `refs/heads/main` (`4ee9895`) will be updated.
2. **Stage & Commit Your Verified Security/Audit Fixes (Optional Before or After Remote Sync):**
   ```powershell
   git status
   git add -A
   git commit -m "Harden security, guest booking OTP, Flyway V5/V6, step-up destructive auth, pagination, and cleanup report"
   ```
3. **Replace Affected Remote Branch Safely (Single Targeted Ref Only):**
   ```powershell
   git push --force-with-lease=main:e35d506aebc31c6b3cc08b1633ae04553d9f458e origin main
   ```
   *(If branch protection prevents force-push on `main` temporarily, disable "Do not allow force pushes" in GitHub Repo Settings -> Branches for `main`, push, and immediately re-enable branch protection.)*
4. **Verify GitHub Remote After Pushing:**
   - Check GitHub -> Commits to confirm old commits (`dac8e34`, `b733897`, `c24e904`, `f4408c1`) are gone / unreachable.
   - *(Recommended)* Change repository visibility to **Private** under GitHub -> Settings -> Danger Zone if public source access is not required, or contact GitHub Support to purge cached views/PR objects if any PRs/forks referenced old SHAs.
5. **Collaborator & Local Workspace Resynchronization (Prevent Reintroducing Old History):**
   Every developer/machine must **delete old clones or re-clone fresh**—never `git pull` / `git merge` into old clones:
   ```powershell
   git clone https://github.com/Apurv-dwivedi/derma_aline.git derma-aline-fresh
   ```
   *(Or replace your working directory cleanly after confirming your remote `main` matches `4ee9895` + new hardening commit.)*

---

## 10. Remaining Manual Actions
1. Approve and execute the targeted `git push --force-with-lease` on `origin main` from `C:\Users\APURV\OneDrive\Desktop\derma-aline-clean-repo-20261207` (after committing the uncommitted security/audit updates if desired).
2. Confirm repository visibility preference (**Private** vs **Public**) on GitHub and confirm `gitleaks` in CI (GitHub Actions secret scanning / push protection) is enabled.
3. Deploy the audited backend & frontend manually to Render and Vercel after taking a `pg_dump` backup as detailed in `PRODUCTION_READINESS_REPORT.md`.
4. Retain `C:\Users\APURV\OneDrive\Desktop\derma-aline-security-backup-20261207` safely offline until remote synchronization and production verification succeed, and never upload it to GitHub.
