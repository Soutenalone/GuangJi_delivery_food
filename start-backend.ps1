$env:Path = [System.Environment]::GetEnvironmentVariable("Path","Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path","User")
$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = "D:\________________Newsofe\maven\apache-maven-3.9.14\bin\mvn.cmd"
$psi.Arguments = "spring-boot:run"
$psi.WorkingDirectory = "E:\making-rubbish\Delivery-Guang-project\springBootBase"
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$psi.UseShellExecute = $false
$psi.CreateNoWindow = $true
$p = [System.Diagnostics.Process]::Start($psi)
Write-Output "Started PID: $($p.Id)"
Start-Sleep -Seconds 15
$stdout = $p.StandardOutput.ReadToEnd()
$stderr = $p.StandardError.ReadToEnd()
Set-Content -Path "backend-stdout.txt" -Value $stdout
Set-Content -Path "backend-stderr.txt" -Value $stderr
Write-Output "Done. Check backend-stdout.txt and backend-stderr.txt"
