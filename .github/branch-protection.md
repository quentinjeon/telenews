# 🔒 브랜치 보호 가이드 (GitHub Settings → Branches)

`main` 브랜치에 다음 보호 규칙을 적용한다.

## 필수 규칙

- ✅ Require a pull request before merging
  - Require approvals: **최소 1명**
  - Dismiss stale pull request approvals when new commits are pushed
  - Require review from Code Owners (CODEOWNERS 적용)
- ✅ Require status checks to pass before merging
  - Require branches to be up to date before merging
  - 필수 status check:
    - `Backend (Spring Boot)` (workflow: ci.yml)
    - `Frontend (Next.js)` (workflow: ci.yml)
- ✅ Require conversation resolution before merging
- ✅ Do not allow bypassing the above settings (관리자 포함)
- ✅ Restrict who can push to matching branches → 관리자만 직접 push 허용

## 권장 추가 규칙

- ✅ Require linear history (squash / rebase merge만 허용)
- ✅ Block force pushes
- ✅ Block deletions

## 자동 리뷰 봇 권장 (옵션)

- **CodeRabbit** (GitHub App, 무료): PR 자동 코멘트 + 한글 리뷰 지원
- **Cursor BugBot**: `.cursor/bugbot.md` 로 룰 설정
- **Gemini Code Assist**: Google 무료 PR 리뷰

설치 후 status check에 봇의 결과를 필수로 걸지는 않고, **참고용 코멘트**로만 활용한다.

## 적용 체크리스트

- [ ] `main` 브랜치 보호 규칙 위 항목대로 설정
- [ ] CODEOWNERS 가입 사용자 확인
- [ ] `feature/*` 브랜치 정책: 최소 1 리뷰 권장 (자가 머지는 hotfix/* 만 허용)
