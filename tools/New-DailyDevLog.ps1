$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$logDir = Join-Path $projectRoot "开发日志"
$today = Get-Date -Format "yyyy-MM-dd"
$logFile = Join-Path $logDir "$today.md"

if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir | Out-Null
}

if (Test-Path $logFile) {
    Write-Host "今日开发日志已存在：$logFile"
    exit 0
}

$content = @"
# $today 开发日志

## 今日目标

- 

## 已完成事项

- 

## 验证记录

- 

## 待办事项

- 

## 问题与风险

- 

## 下一步计划

- 
"@

Set-Content -Path $logFile -Value $content -Encoding UTF8
Write-Host "已创建今日开发日志：$logFile"

