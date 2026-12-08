# Draws the assistant's mascot from a hand-written pixel map.
# Usage: powershell -File tools/mascot.ps1 [-Out path] [-Preview path]
# Each map row is 16 characters (the left half, mirrored to the right) or 32 characters (the whole row).
param(
	[string]$Out = (Join-Path $PSScriptRoot '..\src\main\resources\assets\civilcraft\textures\font\mascot.png'),
	[string]$Preview = ''
)
Add-Type -AssemblyName System.Drawing

$palette = New-Object 'System.Collections.Generic.Dictionary[string,string]'
$colours = @(
	'O #3b2147', 'H #ff7eb6', 'h #d94f94', 'L #ffd0e4', 'S #ffe3d2', 's #f2b9a3', 'R #ff6f91', 'W #ffffff',
	'B #2f7fe0', 'b #8fd3ff', 'M #4a5568', 'm #cbd5e0', 'C #2ec4b6', 'c #1f8f85', 'Y #ffd23f'
)
foreach ($entry in $colours) { $palette.Add($entry.Substring(0, 1), $entry.Substring(2)) }

$map = @'
................
..........OOOOOO
........OOHHHHHH
......OOHHHLLLHH
.....OHHHHLLLLHH
....OHHHHHLLLHHH
...OHHHHHHHHHHHH
...OHHHHHHHHHHHH
..OHHHHHHHHHHHHH
..OHHHHHHHHHHHHH
..OHHHHHHHHHHHSS
..OHHHhHHHHHHSSS
..OHHhHHHHHHSSSS
..OHHHHHHHSSSSSS
..OHHHHHSSSSSSSS
..OHHHHHSSSSSSSS
..OHHHHSSOOOOOSS
..OHHHHSOBBWWOSS
..OHHHHSOBBWBOSS
..OHHHHSOBBBBOSS
..OHHHHSObbbbOSS
..OHHHHSSOOOOSSS
..OHHHHSRRRSSSSS
..OHHHHHSSSSSSSS
..OHHHHHSSSSSSSS
..OHHHHHSSSSSSOR
..OHHHHHHSSSSSSO
..OHHHHHHSSSSSSS
..OHHHHHHHSSSSSS
..OHHHHHHHHSSSSS
..OHHHHHHHHHSSSS
..OHHHHHHHHHOOOO
..OHHHHHHHHHssss
..OHHHHHHHHHSSSS
..OHHHHHCCCCCWSS
.OHHHHHHCCCCCCWS
.OHHHHHCCCCCCCCW
.OHHHHCCCCYCCCCW
.OHHHCCCCCCCCCCc
OOHHCCCCCCCCCCCc
'@

# Overlays on the left half (mirrored): headset band and ear cup.
$mirrored = @(
	'rect 17 3 21 6 M', 'rect 16 4 16 5 M', 'rect 22 4 22 5 M', 'rect 17 4 18 4 m',
	'rect 9 4 15 4 M', 'rect 8 4 8 4 M', 'rect 7 4 7 4 M', 'rect 6 5 6 5 M', 'rect 5 6 5 6 M', 'rect 4 7 4 7 M', 'rect 3 8 3 15 M'
)
# Overlays on the whole picture: the wink (right eye), the microphone boom and the loose strand.
$plain = @(
	'rect 16 18 21 23 S',
	'rect 17 20 17 21 O', 'rect 18 19 18 19 O', 'rect 18 22 18 22 O', 'rect 19 18 19 18 O', 'rect 19 23 19 23 O',
	'rect 23 5 24 5 M', 'rect 25 6 25 6 M', 'rect 26 7 26 7 M', 'rect 27 8 27 8 M', 'rect 28 9 28 11 M', 'rect 26 12 27 13 m',
	'rect 0 16 0 17 O', 'rect 21 13 21 13 O'
)

$rows = $map -split "`r?`n" | Where-Object { $_ -ne '' }
$width = 32
$height = $rows.Count
$grid = New-Object 'char[,]' $height, $width
for ($y = 0; $y -lt $height; $y++) {
	$row = $rows[$y]
	if ($row.Length -eq 16) {
		$row = $row + (-join $row.ToCharArray()[15..0])
	}
	if ($row.Length -ne $width) {
		throw "Map row $y has $($row.Length) characters"
	}
	for ($x = 0; $x -lt $width; $x++) {
		$grid[$y, $x] = $row[$x]
	}
}

function Apply-Rect([string]$spec, [bool]$mirror) {
	$p = $spec.Split(' ')
	$r0 = [int]$p[1]; $c0 = [int]$p[2]; $r1 = [int]$p[3]; $c1 = [int]$p[4]; $ch = $p[5][0]
	for ($y = $r0; $y -le $r1; $y++) {
		for ($x = $c0; $x -le $c1; $x++) {
			$grid[$y, $x] = $ch
			if ($mirror) {
				$grid[$y, ($width - 1 - $x)] = $ch
			}
		}
	}
}
$mirrored | ForEach-Object { Apply-Rect $_ $true }
$plain | ForEach-Object { Apply-Rect $_ $false }

function To-Colour([string]$hex) {
	[System.Drawing.Color]::FromArgb(255, [Convert]::ToInt32($hex.Substring(1, 2), 16), [Convert]::ToInt32($hex.Substring(3, 2), 16), [Convert]::ToInt32($hex.Substring(5, 2), 16))
}

$bitmap = New-Object System.Drawing.Bitmap $width, $height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($y = 0; $y -lt $height; $y++) {
	for ($x = 0; $x -lt $width; $x++) {
		$ch = [string]$grid[$y, $x]
		if ($ch -eq '.') {
			$bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0, 0, 0, 0))
		} elseif ($palette.ContainsKey($ch)) {
			$bitmap.SetPixel($x, $y, (To-Colour $palette[$ch]))
		} else {
			throw "No colour for '$ch' at row $y column $x"
		}
	}
}
$outPath = [System.IO.Path]::GetFullPath($Out)
New-Item -ItemType Directory -Force -Path ([System.IO.Path]::GetDirectoryName($outPath)) | Out-Null
$bitmap.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
if ($Preview -ne '') {
	$scale = 12
	$big = New-Object System.Drawing.Bitmap ($width * $scale), ($height * $scale)
	$g = [System.Drawing.Graphics]::FromImage($big)
	$g.Clear([System.Drawing.Color]::FromArgb(255, 40, 40, 50))
	$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
	$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
	$g.DrawImage($bitmap, 0, 0, ($width * $scale), ($height * $scale))
	$big.Save([System.IO.Path]::GetFullPath($Preview), [System.Drawing.Imaging.ImageFormat]::Png)
	$g.Dispose(); $big.Dispose()
}
$bitmap.Dispose()
Write-Output "Wrote $outPath ($width x $height)"
