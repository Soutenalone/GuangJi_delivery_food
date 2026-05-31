$body = @{
    model = "BAAI/bge-m3"
    input = "你好"
} | ConvertTo-Json -Compress

Write-Host "=== Test embeddings with token ==="
try {
    $r = Invoke-RestMethod -Uri "https://api-inference.modelscope.cn/v1/embeddings" -Method POST -ContentType "application/json" -Headers @{"Authorization"="Bearer ms-68406115-6afd-4834-95d0-d2d147752158"} -Body $body -TimeoutSec 15 -ErrorAction Stop
    Write-Host "OK - got response"
    $r | ConvertTo-Json -Depth 2
} catch {
    Write-Host ("Error /v1/embeddings: " + $_.Exception.Message)
}

Write-Host ""
Write-Host "=== Test embeddings without /v1 ==="
try {
    $r = Invoke-RestMethod -Uri "https://api-inference.modelscope.cn/embeddings" -Method POST -ContentType "application/json" -Headers @{"Authorization"="Bearer ms-68406115-6afd-4834-95d0-d2d147752158"} -Body $body -TimeoutSec 15 -ErrorAction Stop
    Write-Host "OK - got response"
    $r | ConvertTo-Json -Depth 2
} catch {
    Write-Host ("Error /embeddings: " + $_.Exception.Message)
}
