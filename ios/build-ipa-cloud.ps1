# Автоматическая облачная сборка и скачивание готового MuslimDailyPlanner.ipa (без Mac)
# Запускать из корня Muslim Daily Planner:
#   powershell -ExecutionPolicy Bypass -File .\ios\build-ipa-cloud.ps1

$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

Write-Host "=== 1. Проверка авторизации GitHub CLI ===" -ForegroundColor Cyan
& gh auth status 2>$null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Войдите в бесплатный аккаунт GitHub в браузере:" -ForegroundColor Yellow
    & gh auth login --web -p https
}

if (-not (Test-Path ".git")) {
    Write-Host "=== 2. Инициализация приватного GitHub-репозитория для сборки IPA ===" -ForegroundColor Cyan
    & git init -b main
    & git add .
    & git commit -m "feat: Muslim Daily Planner iOS & Android release"
    & gh repo create muslim-daily-planner-build --private --source=. --remote=origin --push
} else {
    Write-Host "=== 2. Отправка свежих изменений в GitHub ===" -ForegroundColor Cyan
    & git add ios .github PLATFORMS.md AGENTS.md
    & git commit -m "chore(ios): build IPA release" --allow-empty
    & git push -u origin HEAD
}

Write-Host "=== 3. Запуск облачного macOS Xcode 16 сборщика (.ipa) ===" -ForegroundColor Cyan
& gh workflow run ios.yml
Start-Sleep -Seconds 5
$runId = (& gh run list --workflow=ios.yml --limit 1 --json databaseId -q ".[0].databaseId").Trim()
Write-Host "Ожидание сборки Run #$runId (обычно 2–3 минуты)..." -ForegroundColor Cyan
& gh run watch $runId --exit-status

New-Item -ItemType Directory -Force -Path "ios\dist" | Out-Null
& gh run download $runId -n MuslimDailyPlanner-IPA -D "ios\dist" --clobber
Write-Host "`nГОТОВО! Файл IPA сохранён в: $(Resolve-Path 'ios\dist\MuslimDailyPlanner.ipa')" -ForegroundColor Green
