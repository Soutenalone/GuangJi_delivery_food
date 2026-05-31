$headers = @{
    "Content-Type" = "text/event-stream"
    "Token" = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiI0LVVTRVIiLCJpYXQiOjE3NzQ2MTQwNzksImV4cCI6MTc3NDcwMDQ3OX0.test"
}
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8090/api/ai/chat/stream?message=你好" -Headers $headers -TimeoutSec 30
    Write-Host "Status: $($response.StatusCode)"
    Write-Host "Body: $($response.Content)"
} catch {
    Write-Host ("Error: " + $response.StatusCode)
}
