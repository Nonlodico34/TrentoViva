Set-Location -Path $PSScriptRoot

$localProps = Join-Path $PSScriptRoot "src\main\resources\application-local.properties"
$stripeProc = $null
$webhookSecret = $null

# Start Stripe CLI webhook listener if installed
if (Get-Command "stripe" -ErrorAction SilentlyContinue) {
    $outLog = Join-Path $env:TEMP "trentoviva-stripe-out.log"
    $errLog = Join-Path $env:TEMP "trentoviva-stripe-err.log"
    Remove-Item $outLog, $errLog -Force -ErrorAction SilentlyContinue

    Write-Host "[TrentoViva] Avvio Stripe CLI webhook listener..." -ForegroundColor Cyan
    $stripeProc = Start-Process -FilePath "stripe" `
        -ArgumentList "listen", "--events", "payment_intent.succeeded,payment_intent.payment_failed,charge.refunded", "--forward-to", "http://localhost:8080/api/payments/stripe/webhook" `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -NoNewWindow -PassThru

    # Poll up to 10s for Stripe CLI to emit whsec_
    for ($i = 0; $i -lt 20; $i++) {
        Start-Sleep -Milliseconds 500
        $logs = (Get-Content $outLog, $errLog -Raw -ErrorAction SilentlyContinue) -join "`n"
        if ($logs -match "(whsec_[A-Za-z0-9]+)") {
            $webhookSecret = $Matches[1]
            Write-Host "[TrentoViva] Webhook secret acquisito: $webhookSecret" -ForegroundColor Green
            break
        }
        if ($stripeProc.HasExited) {
            Write-Host "[TrentoViva] Stripe CLI terminato inaspettatamente." -ForegroundColor Red
            break
        }
    }
}

try {
    $mvnArgs = @("spring-boot:run")
    if (Test-Path $localProps) {
        $mvnArgs += "-Dspring-boot.run.profiles=local"
    }
    if ($webhookSecret) {
        $mvnArgs += "-Dspring-boot.run.arguments=--stripe.webhook.secret=$webhookSecret"
    }
    & .\mvnw.cmd @mvnArgs
} finally {
    if ($stripeProc -and -not $stripeProc.HasExited) {
        Write-Host "[TrentoViva] Arresto Stripe CLI..." -ForegroundColor Yellow
        Stop-Process -Id $stripeProc.Id -Force -ErrorAction SilentlyContinue
    }
}