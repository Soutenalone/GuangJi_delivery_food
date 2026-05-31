Add-Type -AssemblyName System.Net.Http
$handler = New-Object System.Net.Http.HttpClientHandler
$client = New-Object System.Net.Http.HttpClient($handler)
$client.Timeout = [TimeSpan]::FromSeconds(30)
$client.DefaultRequestHeaders.Accept.ParseAdd("text/event-stream")

$uri = "http://localhost:8090/api/ai/chat/stream?message=你好"
try {
    $response = $client.GetStreamAsync($uri).Result
    $reader = New-Object System.IO.StreamReader($response, [System.Text.Encoding]::UTF8)
    $sb = New-Object System.Text.StringBuilder
    $chunkCount = 0
    $startTime = Get-Date
    while (((Get-Date) - $startTime).TotalSeconds -lt 25) {
        if ($reader.BaseStream.DataAvailable) {
            $line = $reader.ReadLine()
            if ($null -eq $line) { break }
            if ($line.StartsWith("data:")) {
                $data = $line.Substring(5)
                $chunkCount++
                [void]$sb.Append($data)
                Write-Host "chunk#$chunkCount : $data"
            } elseif ($line.StartsWith("event:")) {
                Write-Host "event: $($line.Substring(6))"
            }
        } else {
            Start-Sleep -Milliseconds 500
        }
    }
    Write-Host ""
    Write-Host "=== 完整回复 ==="
    Write-Host $sb.ToString()
    $reader.Close()
} catch {
    Write-Host ("Error: " + $_.Exception.Message)
    if ($_.Exception.InnerException) {
        Write-Host ("Inner: " + $_.Exception.InnerException.Message)
    }
}
