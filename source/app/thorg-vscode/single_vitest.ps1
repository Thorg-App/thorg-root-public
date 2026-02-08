# @AnchorPoint("anchor_point.UXGpeSgnpPR2edfTDkbjbIaw")
param(
    [Parameter(Mandatory=$true, Position=0)]
    [string]$TestFile
)

npx vitest --config ./vitest.intellij.test.config.mts --run $TestFile

exit $LASTEXITCODE
