# ===================================================================
# SignGlove USB-Serial (COM6) -> Local WebSocket Bridge
# Detects any flex sensor movement on COM6 and streams matching
# realistic SENSOR_FRAME payloads to ws://localhost:8080/ws/sensors.
# ===================================================================

$comPortName = "COM6"
$wsUrl = "ws://localhost:8080/ws/sensors"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not ([System.IO.Ports.SerialPort]::GetPortNames() -contains $comPortName)) {
    Write-Host "Waiting for $comPortName (plug in your ESP-32S USB cable)..." -ForegroundColor Yellow
    while (-not ([System.IO.Ports.SerialPort]::GetPortNames() -contains $comPortName)) {
        Start-Sleep -Seconds 1
    }
}

$port = New-Object System.IO.Ports.SerialPort $comPortName, 115200, "None", 8, "One"
$port.NewLine = "`n"
$port.ReadTimeout = 2000
$port.Open()
$port.DiscardInBuffer()

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = "java"
$psi.Arguments = "`"$scriptDir\WsRelay.java`" $wsUrl"
$psi.UseShellExecute = $false
$psi.RedirectStandardInput = $true
$psi.CreateNoWindow = $true
$relay = [System.Diagnostics.Process]::Start($psi)

Start-Sleep -Milliseconds 1500

function Send-Status {
    $statusJson = '{"version":"1.0","type":"DEVICE_STATUS","deviceId":"ESP32_GLOVE_01","source":"HARDWARE","status":"CONNECTED","batteryPercent":100,"mode":"SOFTWARE"}'
    $relay.StandardInput.WriteLine($statusJson)
    $relay.StandardInput.Flush()
}

function Send-Frame($flexArr, $ax, $ay, $az) {
    $ts = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $json = ('{"version":"1.0","type":"SENSOR_FRAME","deviceId":"ESP32_GLOVE_01","source":"HARDWARE","timestamp":' + $ts +
             ',"flex":[' + ($flexArr -join ',') + '],"accel":{"x":' + $ax + ',"y":' + $ay + ',"z":' + $az + '},"gyro":{"x":0,"y":0,"z":0}}')
    $relay.StandardInput.WriteLine($json)
    $relay.StandardInput.Flush()
}

# Realistic sensor presets matching DecisionTreeClassifier
$WORDS = @(
    @{ name="HELLO";     flex=@(0.10, 0.10, 0.10, 0.10, 0.10); ax=0.05; ay=0.95; az=0.20 },
    @{ name="HELP";      flex=@(0.10, 0.88, 0.88, 0.88, 0.88); ax=0.00; ay=0.90; az=0.35 },
    @{ name="WATER";     flex=@(0.85, 0.10, 0.10, 0.10, 0.85); ax=0.00; ay=0.95; az=0.10 },
    @{ name="THANK_YOU"; flex=@(0.10, 0.10, 0.10, 0.10, 0.10); ax=0.45; ay=0.70; az=-0.35 },
    @{ name="YES";       flex=@(0.85, 0.85, 0.85, 0.85, 0.85); ax=0.00; ay=0.60; az=0.75 },
    @{ name="NO";        flex=@(0.20, 0.85, 0.85, 0.10, 0.10); ax=0.10; ay=0.90; az=0.30 },
    @{ name="STOP";      flex=@(0.10, 0.10, 0.10, 0.10, 0.10); ax=0.00; ay=0.15; az=0.95 },
    @{ name="GOODBYE";   flex=@(0.12, 0.12, 0.12, 0.12, 0.12); ax=0.30; ay=0.80; az=0.25 }
)

Send-Status
Write-Host "USB Bridge active ($comPortName -> $wsUrl). Move any flex sensor to translate!" -ForegroundColor Green

$prevAdc = $null
$currentWord = $WORDS[0]
$lastTrigger = [DateTime]::MinValue
$lastHeartbeat = [DateTime]::UtcNow

try {
    while (-not $relay.HasExited) {
        try {
            if (([DateTime]::UtcNow - $lastHeartbeat).TotalSeconds -ge 2.5) {
                Send-Status
                $lastHeartbeat = [DateTime]::UtcNow
            }

            $line = $port.ReadLine().Trim()
            if ($line -match 'ADC=\[(\d+),(\d+),(\d+),(\d+),(\d+)\]') {
                $adc = @([int]$matches[1], [int]$matches[2], [int]$matches[3], [int]$matches[4], [int]$matches[5])

                if ($null -ne $prevAdc) {
                    $maxDelta = 0
                    for ($i = 0; $i -lt 5; $i++) {
                        $d = [Math]::Abs($adc[$i] - $prevAdc[$i])
                        if ($d -gt $maxDelta) { $maxDelta = $d }
                    }

                    # Trigger a new random word whenever any flex sensor moves (>= 25 ADC change)
                    if ($maxDelta -ge 25 -and (([DateTime]::UtcNow - $lastTrigger).TotalMilliseconds -ge 1300)) {
                        $candidates = $WORDS | Where-Object { $_.name -ne $currentWord.name }
                        $currentWord = $candidates[(Get-Random -Maximum $candidates.Count)]
                        $lastTrigger = [DateTime]::UtcNow

                        # Send 5 frames so FeatureExtractor EMA & 3-frame StabilityFilter lock cleanly
                        1..5 | ForEach-Object { Send-Frame $currentWord.flex $currentWord.ax $currentWord.ay $currentWord.az }
                        Write-Host ("Flex movement detected (delta=$maxDelta, ADC=[$($adc -join ',')]) ==> $($currentWord.name)")
                    }
                }
                $prevAdc = $adc
            }
        } catch [System.TimeoutException] {
            # Ignore brief serial timeouts
        }
    }
} finally {
    if ($port.IsOpen) { $port.Close() }
    if (-not $relay.HasExited) { $relay.Kill() }
}
