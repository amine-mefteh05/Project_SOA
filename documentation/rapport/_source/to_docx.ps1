# Convertit rapport.html en Compte_Rendu_ParkSmart_AI.docx avec Word (images intégrées, A4, mode Page),
# puis exporte un PDF de contrôle du DOCX (pour vérifier le rendu Word).
param([string]$CheckPdf = "")
$ErrorActionPreference = "Stop"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$html = Join-Path $here "rapport.html"
$docx = Join-Path (Split-Path -Parent $here) "Compte_Rendu_ParkSmart_AI.docx"

$log = Join-Path $env:TEMP "to_docx.log"
function L($m) { Add-Content -Path $log -Value ("{0:HH:mm:ss} {1}" -f (Get-Date), $m) }
Set-Content -Path $log -Value "start"
$word = New-Object -ComObject Word.Application
L "word created"
$word.Visible = $false
$word.DisplayAlerts = 0
try {
    $doc = $word.Documents.Open($html, $false, $true)
    L "opened"
    $doc.ActiveWindow.View.Type = 3              # wdPrintView
    $doc.PageSetup.PaperSize = 7                 # wdPaperA4
    $doc.PageSetup.TopMargin = 51; $doc.PageSetup.BottomMargin = 51
    $doc.PageSetup.LeftMargin = 48; $doc.PageSetup.RightMargin = 48
    $n = 0
    foreach ($s in @($doc.InlineShapes)) {
        if ($s.LinkFormat -ne $null) {
            $s.LinkFormat.SavePictureWithDocument = $true
            $s.LinkFormat.BreakLink()
            $n++
        }
    }
    L "images $n"
    $doc.SaveAs2($docx, 16)
    L "saved"                      # wdFormatDocumentDefault
    $pages = $doc.ComputeStatistics(2)           # wdStatisticPages
    $doc.Close($false)
    Write-Output "DOCX : $docx  (images integrees : $n, pages Word : $pages)"
    if ($CheckPdf -ne "") {
        $d2 = $word.Documents.Open($docx, $false, $true)
        L "reopened"
        $d2.ExportAsFixedFormat($CheckPdf, 17)
        L "exported"   # wdExportFormatPDF
        $d2.Close($false)
        Write-Output "PDF de controle : $CheckPdf"
    }
} finally {
    $word.Quit()
}
