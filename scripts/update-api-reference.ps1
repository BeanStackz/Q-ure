[CmdletBinding()]
param(
    [Uri]$ApiBaseUrl = [Uri]"http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$specificationUrl = "$($ApiBaseUrl.AbsoluteUri.TrimEnd('/'))/v3/api-docs"
$outputPath = [System.IO.Path]::GetFullPath(
    (Join-Path $PSScriptRoot "..\openapi.json")
)

try {
    $response = Invoke-WebRequest `
        -Method Get `
        -Uri $specificationUrl `
        -Headers @{ Accept = "application/json" }
    $document = $response.Content | ConvertFrom-Json

    if (-not $document.paths -or -not $document.components.schemas) {
        throw "The response is not a complete OpenAPI document."
    }

    [System.IO.File]::WriteAllText(
        $outputPath,
        $response.Content,
        (New-Object System.Text.UTF8Encoding($false))
    )
    Write-Output "Updated offline API specification: $outputPath"
}
catch {
    Write-Error "Could not update openapi.json from $specificationUrl. Start the backend and verify that /v3/api-docs is available. $($_.Exception.Message)"
    exit 1
}
