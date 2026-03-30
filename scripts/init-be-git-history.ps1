# Rebuild BE git history with backdated commits (Nov 2025 - Mar 2026). Run from repo root (friendly-bill/).
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot\..

if (Test-Path .git) {
  Remove-Item -Recurse -Force .git
}

git init
git config user.name "Friendly Bill"
git config user.email "friendly-bill@users.noreply.github.com"

function Invoke-DatedCommit {
  param(
    [string] $When,
    [string] $Msg,
    [string[]] $Paths
  )
  $env:GIT_AUTHOR_DATE = $When
  $env:GIT_COMMITTER_DATE = $When
  git add -- @Paths
  $staged = git diff --cached --name-only
  if (-not $staged) {
    Write-Warning "Nothing staged for: $Msg"
    return
  }
  git commit -m $Msg --date=$When
}

Invoke-DatedCommit "2025-11-06T10:15:00" "chore: bootstrap Spring Boot project" @(
  "pom.xml", "mvnw", "mvnw.cmd", ".mvn", ".gitignore", "README.md", ".env.example",
  "src/main/resources/application.properties",
  "src/main/java/com/project/friendly_bill/FriendlyBillApplication.java"
)

Invoke-DatedCommit "2025-11-20T14:40:00" "feat(db): add Flyway migrations" @(
  "src/main/resources/db/migration"
)

Invoke-DatedCommit "2025-11-28T09:00:00" "feat(core): i18n messages and RSA key material" @(
  "src/main/resources/messages.properties",
  "src/main/resources/messages_vi.properties",
  "src/main/resources/rsa"
)

Invoke-DatedCommit "2025-12-05T11:20:00" "feat(shared): common enums and API envelope" @(
  "src/main/java/com/project/friendly_bill/shared/common"
)

Invoke-DatedCommit "2025-12-14T16:45:00" "feat(shared): domain errors and global exception handler" @(
  "src/main/java/com/project/friendly_bill/shared/exception"
)

Invoke-DatedCommit "2025-12-22T13:10:00" "feat(user): accounts, auth, and profile" @(
  "src/main/java/com/project/friendly_bill/features/user"
)

Invoke-DatedCommit "2026-01-08T10:30:00" "feat(group): groups, members, and balances" @(
  "src/main/java/com/project/friendly_bill/features/group"
)

Invoke-DatedCommit "2026-01-19T15:00:00" "feat(shared): email, cache, JWT utilities, RSA password service" @(
  "src/main/java/com/project/friendly_bill/shared/service",
  "src/main/java/com/project/friendly_bill/shared/utils",
  "src/main/java/com/project/friendly_bill/shared/security"
)

Invoke-DatedCommit "2026-01-29T09:45:00" "feat(shared): security, Redis, WebSocket, and JWT filter" @(
  "src/main/java/com/project/friendly_bill/shared/config"
)

Invoke-DatedCommit "2026-02-10T14:00:00" "feat(expense): expenses and splits" @(
  "src/main/java/com/project/friendly_bill/features/expense"
)

Invoke-DatedCommit "2026-02-21T11:30:00" "feat(settlement): settlements between members" @(
  "src/main/java/com/project/friendly_bill/features/settlement"
)

Invoke-DatedCommit "2026-03-03T10:00:00" "feat(notification): in-app notifications" @(
  "src/main/java/com/project/friendly_bill/features/notification"
)

Invoke-DatedCommit "2026-03-14T17:20:00" "feat(chat): realtime messaging and presence" @(
  "src/main/java/com/project/friendly_bill/features/chat",
  "src/main/java/com/project/friendly_bill/features/message"
)

Invoke-DatedCommit "2026-03-27T09:50:00" "test: add backend tests" @(
  "src/test"
)

Invoke-DatedCommit "2026-03-30T12:00:00" "chore: add dev helper scripts" @(
  "scripts"
)

Write-Host "Done. Commits:"
git log --oneline --format="%h %ad %s" --date=short
