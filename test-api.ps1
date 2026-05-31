$body = @{
    model = "Qwen/Qwen3-Coder-480B-A35B-Instruct"
    messages = @(@{role="user"; content="你好"})
    stream = $false
} | ConvertTo-Json -Compress

try {
    $r = Invoke-RestMethod -Uri "https://api-inference.modelscope.cn/v1/chat/completions" `
        -Method POST -ContentType "application/json" `
        -Headers @{"Authorization"="Bearer ms-68406115-6afd-4834-95d0-d2d147752158"} `
        -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) `
        -TimeoutSec 15 -ErrorAction Stop
    Write-Host "HTTP: 200 OK"
    Write-Host "Response: $($r.choices[0].message.content)"
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    if ($statusCode) {
        Write-Host "HTTP: $statusCode"
    } else {
        Write-Host "Error: $($_.Exception.Message)"
    }
}
