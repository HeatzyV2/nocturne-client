# Nocturne - Now Playing helper.
# Reads the Windows media session (Spotify or any player) and prints one JSON line per update on stdout.
# Read-only: it never controls playback. It exits when the game process (ParentPid) is gone.
param([int]$ParentPid = 0)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]

$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
	$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
} | Select-Object -First 1

function Await($op, [Type]$type) {
	$task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
	if (-not $task.Wait(3000)) { throw 'timeout' }
	return $task.Result
}

function Escape([string]$s) {
	if ($null -eq $s) { return '' }
	return ($s -replace '\\', '\\' -replace '"', '\"' -replace "`r", ' ' -replace "`n", ' ' -replace "`t", ' ')
}

$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$lastKey = ''
# WinRT streams arrive as plain COM objects in PowerShell 5.1, so their interface members are reached by reflection.
$readerCtor = [Windows.Storage.Streams.DataReader].GetConstructor(@([Windows.Storage.Streams.IInputStream]))

while ($true) {
	try {
		$sessions = @($manager.GetSessions())
		$session = $sessions | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
		if ($null -eq $session) { $session = $manager.GetCurrentSession() }
		if ($null -eq $session) {
			[Console]::Out.WriteLine('{"active":false}')
		} else {
			$props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
			$timeline = $session.GetTimelineProperties()
			$playback = $session.GetPlaybackInfo()
			$key = "$($props.Title)|$($props.Artist)|$($props.AlbumTitle)"
			$art = ''
			if ($key -ne $lastKey -and $null -ne $props.Thumbnail) {
				try {
					$stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
					$size = [uint32]([Windows.Storage.Streams.IRandomAccessStream].GetProperty('Size').GetValue($stream))
					if ($size -gt 0 -and $size -lt 2000000) {
						$source = [Windows.Storage.Streams.IRandomAccessStream].GetMethod('GetInputStreamAt').Invoke($stream, @([uint64]0))
						$reader = $readerCtor.Invoke(@($source))
						$read = Await ($reader.LoadAsync($size)) ([uint32])
						$bytes = New-Object byte[] $read
						$reader.ReadBytes($bytes)
						$art = [Convert]::ToBase64String($bytes)
					}
				} catch { $art = '' }
				$lastKey = $key
			}
			$playing = if ($playback.PlaybackStatus -eq 'Playing') { 'true' } else { 'false' }
			$pos = [long]$timeline.Position.TotalMilliseconds
			$end = [long]$timeline.EndTime.TotalMilliseconds
			$updated = [long]($timeline.LastUpdatedTime.ToUnixTimeMilliseconds())
			$line = '{"active":true,"app":"' + (Escape $session.SourceAppUserModelId) + '","title":"' + (Escape $props.Title) +
				'","artist":"' + (Escape $props.Artist) + '","album":"' + (Escape $props.AlbumTitle) + '","playing":' + $playing +
				',"position":' + $pos + ',"duration":' + $end + ',"updated":' + $updated + ',"now":' + [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
			if ($art -ne '') { $line += ',"art":"' + $art + '"' }
			[Console]::Out.WriteLine($line + '}')
		}
		[Console]::Out.Flush()
	} catch {
		[Console]::Out.WriteLine('{"active":false,"error":"' + (Escape $_.Exception.Message) + '"}')
		[Console]::Out.Flush()
	}
	Start-Sleep -Milliseconds 700
	if ($ParentPid -gt 0 -and -not (Get-Process -Id $ParentPid -ErrorAction SilentlyContinue)) { break }
}
