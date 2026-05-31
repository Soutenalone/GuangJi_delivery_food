$body = @{username="testuser"; password="123456"} | ConvertTo-Json -Compress
$resp = Invoke-RestMethod -Uri "http://localhost:8090/api/auth/login" -Method POST -ContentType "application/json" -Body $body
$token = $resp.data.token
Write-Host "Token: $token"
$token | Out-File -FilePath "E:\making-rubbish\Delivery-Guang-project\springBootBase\token.txt" -Encoding utf8
