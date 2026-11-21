@echo off
REM German C1 Mastery v1.1.0 Release Script
REM Run this from PowerShell as Administrator or in CMD as Admin

cd /d D:\APP\german-c1-mastery

echo ========================================
echo  German C1 Mastery v1.1.0 Release
echo ========================================
echo.

REM Clean any stale git locks from sandbox
if exist .git\index.lock del /F /Q .git\index.lock
if exist .git\HEAD.lock del /F /Q .git\HEAD.lock
echo [+] Cleaned git locks

REM Pull latest changes (includes my commit)
echo [+] Pulling from origin...
git pull origin main

REM Stage all remaining files
echo [+] Staging files...
git add -A

REM Commit workflow and asset updates
echo [+] Committing...
git commit -m "v1.1.0: workflows, assets, and remaining source updates"

REM Create release tag
echo [+] Creating tag v1.1.0...
git tag v1.1.0

REM Push everything
echo [+] Pushing to GitHub...
git push origin main --tags

echo.
echo ========================================
echo  DONE! Check your GitHub releases:
echo  https://github.com/Andrew10n1/german-c1-mastery/releases/tag/v1.1.0
echo ========================================
pause
