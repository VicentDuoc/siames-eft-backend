# Windows PowerShell 5.1. Guardar junto a identidad.jar y tienda.jar.
$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
# Busca un JDK 21 sin alterar la configuracion global de Windows.
$candidates=@()
if($env:JAVA_HOME){$candidates+=Join-Path $env:JAVA_HOME 'bin\java.exe'}
$candidates+=@(Get-Command java.exe -All -ErrorAction SilentlyContinue | ForEach-Object {$_.Source})
foreach($base in @("$env:LOCALAPPDATA\Programs\Eclipse Adoptium","$env:ProgramFiles\Eclipse Adoptium","$env:ProgramFiles\Java")){
 $candidates+=@(Get-ChildItem "$base\jdk-21*\bin\java.exe" -ErrorAction SilentlyContinue | ForEach-Object {$_.FullName})
}
$java=$null
foreach($candidate in $candidates){
 if(!(Test-Path -LiteralPath $candidate)){continue}
 $homeDir=Split-Path (Split-Path $candidate -Parent) -Parent
 $release=Join-Path $homeDir 'release'
 if((Test-Path $release) -and (Select-String -Path $release -Pattern '^JAVA_VERSION="21([."]|$)' -Quiet)){
  $java=$candidate
  break
 }
}
$jobsLocal=@{}
$old=@{}
$keys='DB_PASSWORD','DB_USER','DB_URL','JWT_SECRET_BASE64','SEED_ADMIN_PASSWORD','SEED_CUSTOMER_PASSWORD','SEED_SELLER_PASSWORD','SPRING_PROFILES_ACTIVE'
foreach($k in $keys){$old[$k]=[Environment]::GetEnvironmentVariable($k,'Process')}
try {
 if(!$java){throw 'Selecciona el directorio del JDK 21 en JAVA_HOME y vuelve a iniciar.'}
 $jars=@{}
 foreach($m in 'identidad','tienda'){
  $jars[$m]="$m.jar"
  if(!(Test-Path "$m.jar")){$jars[$m]="$m/target/siames-$m-2.0.0.jar"}
 }
 $web=Test-Path 'web/index.html'
 foreach($file in @($jars.Values)){
  if(!(Test-Path -LiteralPath $file)){throw "Falta $file. Usa Inicio o ejecuta mvn clean package desde el backend."}
 }
 & $java -version
 $busy=Get-NetTCPConnection -State Listen -LocalPort 8080,8081 -ErrorAction SilentlyContinue
 if($busy){$busy | Format-Table LocalPort,OwningProcess;throw 'Hay un puerto ocupado. Comprueba si ya esta abierto Siames antes de iniciar otra copia.'}
 $tcp=[Net.Sockets.TcpClient]::new()
 try {$tcp.Connect('127.0.0.1',3306)} catch {throw 'MySQL no responde en 127.0.0.1:3306. Revisa el servicio MySQL.'} finally {$tcp.Dispose()}
 $dir=New-Item -ItemType Directory -Path (Join-Path $PSScriptRoot ('logs-'+(Get-Date -Format yyyyMMdd-HHmmss)))
 Write-Host "Registros locales en $($dir.FullName)"
 $b=New-Object byte[] 32
 [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
 $env:JWT_SECRET_BASE64=[Convert]::ToBase64String($b)
 $env:SEED_ADMIN_PASSWORD='DemoAdm26'
 $env:SEED_CUSTOMER_PASSWORD='DemoCli26'
 $env:SEED_SELLER_PASSWORD='DemoVen26'
 $env:SPRING_PROFILES_ACTIVE='default'
 foreach($m in 'identidad','tienda'){
  $env:DB_USER="siames_$m"
  $env:DB_URL="jdbc:mysql://127.0.0.1:3306/siames_${m}?sslMode=PREFERRED&serverTimezone=UTC"
  $p=Read-Host "Clave MySQL de siames_$m (cuenta del servicio)" -AsSecureString
  $env:DB_PASSWORD=[Net.NetworkCredential]::new('local',$p).Password
  $opts=@('-jar',$jars[$m])
  if($m -eq 'tienda' -and $web){$opts+='--spring.web.resources.static-locations=file:./web/'}
  $out=Join-Path $dir.FullName "$m.log"
  $err=Join-Path $dir.FullName "$m-error.log"
  $jobsLocal[$m]=Start-Process -FilePath $java -ArgumentList $opts -WorkingDirectory $PSScriptRoot -RedirectStandardOutput $out -RedirectStandardError $err -PassThru -WindowStyle Hidden
  Remove-Item Env:DB_PASSWORD
  $p.Dispose()
 }
 Write-Host 'Comprobando ambos servicios. Puede tardar hasta dos minutos...'
 $ports=@{identidad=8081;tienda=8080}
 $up=@{}
 $limit=(Get-Date).AddSeconds(120)
 do {
  $pending=$false
  foreach($m in 'identidad','tienda'){
   $up[$m]=$false
   if($jobsLocal[$m].HasExited){continue}
   try {$r=Invoke-RestMethod "http://127.0.0.1:$($ports[$m])/api/v1/health" -TimeoutSec 2; $up[$m]=($r.status -eq 'UP')} catch {}
   if(!$up[$m]){$pending=$true}
  }
  if($pending){Start-Sleep 2}
 } while($pending -and (Get-Date) -lt $limit)
 foreach($m in 'identidad','tienda'){
  if($up[$m]){Write-Host "$m UP en $($ports[$m])" -ForegroundColor Green;continue}
  Write-Host "$m sin respuesta. Revisa estas lineas:" -ForegroundColor Yellow
  $lines=Get-Content -Path (Join-Path $dir.FullName "$m*.log") -ErrorAction SilentlyContinue
  $matchesLocal=$lines | Select-String 'Access denied|Communications link failure|Public Key Retrieval|Unknown database|Caused by:|ERROR|APPLICATION FAILED|Exception in thread|Unable to access jarfile'
  if($matchesLocal){$matchesLocal | Select-Object -First 10 | ForEach-Object {Write-Host $_.Line}}
  else {$lines | Select-Object -Last 12 | ForEach-Object {Write-Host $_}}
 }
 if($up.identidad -and $up.tienda){if($web){Start-Process 'http://127.0.0.1:8080/'}else{Write-Host 'APIs listas. Abre el frontend con npm run dev en su repositorio.'}}
 else {Write-Host 'Si aparece Access denied, verifica la clave de esa cuenta MySQL. No compartas claves ni tokens.'}
} catch {Write-Host $_.Exception.Message -ForegroundColor Yellow}
finally {
 foreach($k in $keys){[Environment]::SetEnvironmentVariable($k,$old[$k],'Process')}
 if($jobsLocal.Count){
  Write-Host 'Mantiene los servicios abiertos mientras usas la tienda. No cierres esta ventana.'
  Read-Host 'Pulsa ENTER solo cuando quieras detener los procesos de esta prueba' | Out-Null
  foreach($proc in $jobsLocal.Values){if(!$proc.HasExited){$proc.Kill()}}
 }
}
