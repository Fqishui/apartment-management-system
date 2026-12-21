# Apartment system - finance module smoke test (API + permission matrix)
# ASCII ONLY on purpose: the file may be parsed as ANSI by PowerShell 5.
# Usage (from project root):
#   powershell -NoProfile -ExecutionPolicy Bypass -File apartment-system\scripts\finance-smoke.ps1
# Notes:
#   - Backend always answers HTTP 200 with a business `code` in the JSON body.
#   - HTTP calls only. No database connection, no credentials beyond demo logins.

param(
    [string]$BaseUrl = 'http://127.0.0.1:8080'
)

# ---------- console + socket settings ----------
try {
    [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
    $OutputEncoding = [System.Text.Encoding]::UTF8
} catch {
    # host may not support changing console encoding
}
$ProgressPreference = 'SilentlyContinue'
[System.Net.ServicePointManager]::DefaultConnectionLimit = 32
[System.Net.ServicePointManager]::Expect100Continue = $false

$script:pass = 0
$script:fail = 0
$script:skip = 0
$script:lastBillStatus = ''
$script:residual = New-Object System.Collections.ArrayList

function Write-Line {
    param([string]$Text)
    Write-Host $Text
}

# Single HTTP entry point: decode the response body as UTF-8 (PS5 would use Latin-1).
function Call-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token,
        $Body
    )

    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }

    $request = @{
        Uri             = "$BaseUrl$Path"
        Method          = $Method
        Headers         = $headers
        UseBasicParsing = $true
        TimeoutSec      = 30
    }

    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 6 -Compress
        $request['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
        $request['ContentType'] = 'application/json; charset=utf-8'
    }

    try {
        $response = Invoke-WebRequest @request
        $bytes = $response.RawContentStream.ToArray()
        $text = [System.Text.Encoding]::UTF8.GetString($bytes)
        $result = $text | ConvertFrom-Json
    } catch {
        $errResp = $_.Exception.Response
        if ($null -ne $errResp) {
            try {
                $stream = $errResp.GetResponseStream()
                $reader = New-Object System.IO.StreamReader($stream, [System.Text.Encoding]::UTF8)
                $errText = $reader.ReadToEnd()
                $reader.Close()
                $result = $errText | ConvertFrom-Json
                Write-Line ("HTTP {0,-6} {1,-52} http={2} code={3} {4}" -f $Method, $Path, [int]$errResp.StatusCode, $result.code, $result.message)
                return $result
            } catch {
                # body was not JSON, fall through
            }
        }
        Write-Line ("ERR  {0,-6} {1,-52} request failed: {2}" -f $Method, $Path, $_.Exception.Message)
        return $null
    }

    $code = $result.code
    $message = $result.message
    $state = 'BIZ'
    if ($code -eq 200) { $state = 'OK ' }
    Write-Line ("{0} {1,-6} {2,-52} code={3,-4} {4}" -f $state, $Method, $Path, $code, $message)
    return $result
}

function Expect {
    param(
        [string]$Label,
        $Actual,
        [object[]]$Expected
    )

    $matched = $false
    foreach ($item in $Expected) {
        if ($Actual -eq $item) { $matched = $true }
    }
    if ($matched) {
        $script:pass++
        Write-Line ("      [PASS] {0} (expected {1}, actual {2})" -f $Label, ($Expected -join '/'), $Actual)
    } else {
        $script:fail++
        Write-Line ("      [FAIL] {0} (expected {1}, actual {2})" -f $Label, ($Expected -join '/'), $Actual)
    }
}

function Expect-Different {
    param(
        [string]$Label,
        $Actual,
        $Unexpected
    )

    if ($Actual -ne $Unexpected) {
        $script:pass++
        Write-Line ("      [PASS] {0} (expected != {1}, actual {2})" -f $Label, $Unexpected, $Actual)
    } else {
        $script:fail++
        Write-Line ("      [FAIL] {0} (expected != {1}, actual {2})" -f $Label, $Unexpected, $Actual)
    }
}

function Expect-AtLeast {
    param(
        [string]$Label,
        $Actual,
        $Min
    )

    if ([double]$Actual -ge [double]$Min) {
        $script:pass++
        Write-Line ("      [PASS] {0} (expected >= {1}, actual {2})" -f $Label, $Min, $Actual)
    } else {
        $script:fail++
        Write-Line ("      [FAIL] {0} (expected >= {1}, actual {2})" -f $Label, $Min, $Actual)
    }
}

# A case that cannot run again because demo data already moved on (not a defect).
function Skip-Line {
    param(
        [string]$Label,
        [string]$Why
    )
    $script:skip++
    Write-Line ("      [SKIP] {0}: {1}" -f $Label, $Why)
}

function Get-Code {
    param($Result)
    if ($null -eq $Result) { return 'NO_RESPONSE' }
    return $Result.code
}

function Get-Message {
    param($Result)
    if ($null -eq $Result) { return 'NO_RESPONSE' }
    return [string]$Result.message
}

# Create a manual WATER bill for the given period; on conflict reuse the existing bill.
# Sets $script:lastBillStatus so callers can tell PENDING from already used bills.
function New-TestBill {
    param(
        [string]$Period,
        [long]$OwnerId,
        [long]$RoomId,
        [string]$Token
    )

    $body = @{
        ownerId = $OwnerId
        roomId  = $RoomId
        feeType = 'WATER'
        period  = $Period
        amount  = 0.01
        dueDate = "$Period-10"
        remark  = 'smoke'
    }
    $created = Call-Api -Method 'POST' -Path '/api/operator/bills' -Token $Token -Body $body
    if ((Get-Code $created) -eq 200) {
        $script:lastBillStatus = 'PENDING'
        return [long]$created.data
    }

    Write-Line ("      NOTE create refused (code={0} {1}), try to reuse an existing bill" -f (Get-Code $created), (Get-Message $created))
    $existing = Call-Api -Method 'GET' -Path "/api/operator/bills?feeType=WATER&period=$Period&pageNum=1&pageSize=10" -Token $Token
    foreach ($row in @($existing.data.list)) {
        if ([long]$row.roomId -eq $RoomId) {
            $script:lastBillStatus = [string]$row.billStatus
            Write-Line ("      NOTE found bill id={0} status={1}" -f $row.id, $row.billStatus)
            return [long]$row.id
        }
    }
    $script:lastBillStatus = ''
    return 0
}

# Current bill status, read through the operator bill list (feeType + period + id).
function Get-BillStatus {
    param(
        [long]$Id,
        [string]$FeeType,
        [string]$Period,
        [string]$Token
    )

    $list = Call-Api -Method 'GET' -Path "/api/operator/bills?feeType=$FeeType&period=$Period&pageNum=1&pageSize=20" -Token $Token
    foreach ($row in @($list.data.list)) {
        if ([long]$row.id -eq $Id) { return [string]$row.billStatus }
    }
    return 'UNKNOWN'
}

# Find a refund request id by requestNo inside an operator refund list.
function Get-RefundId {
    param(
        [string]$RequestNo,
        [string]$Status,
        [string]$Token
    )

    $path = '/api/operator/refunds?pageNum=1&pageSize=100'
    if ($Status) { $path = "/api/operator/refunds?status=$Status&pageNum=1&pageSize=100" }
    $list = Call-Api -Method 'GET' -Path $path -Token $Token
    foreach ($row in @($list.data.list)) {
        if ([string]$row.requestNo -eq $RequestNo) { return [long]$row.id }
    }
    return 0
}

# Fire N identical POST requests at the same time from separate runspaces.
function Invoke-ConcurrentPost {
    param(
        [string]$Path,
        [string]$Token,
        [int]$Count
    )

    $uri = "$BaseUrl$Path"
    $codes = @()
    $pool = [runspacefactory]::CreateRunspacePool(1, $Count)
    $pool.Open()
    $gate = New-Object System.Threading.ManualResetEventSlim($false)
    $jobs = @()

    $worker = {
        param($u, $t, $g)
        [void]$g.Wait(10000)
        try {
            $r = Invoke-WebRequest -Uri $u -Method POST -Headers @{ Authorization = "Bearer $t" } -UseBasicParsing -TimeoutSec 30
            $txt = [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
            return [string](($txt | ConvertFrom-Json).code)
        } catch {
            try {
                $er = $_.Exception.Response
                $sr = New-Object System.IO.StreamReader($er.GetResponseStream(), [System.Text.Encoding]::UTF8)
                $t2 = $sr.ReadToEnd()
                $sr.Close()
                return [string](($t2 | ConvertFrom-Json).code)
            } catch {
                return 'ERR'
            }
        }
    }

    for ($i = 0; $i -lt $Count; $i++) {
        $ps = [powershell]::Create()
        $ps.RunspacePool = $pool
        [void]$ps.AddScript($worker).AddArgument($uri).AddArgument($Token).AddArgument($gate)
        $jobs += [pscustomobject]@{ PS = $ps; Handle = $ps.BeginInvoke() }
    }

    $gate.Set()
    foreach ($job in $jobs) {
        $out = $job.PS.EndInvoke($job.Handle)
        foreach ($item in @($out)) {
            if ($null -ne $item) { $codes += [string]$item }
        }
        $job.PS.Dispose()
    }
    $gate.Dispose()
    $pool.Close()
    $pool.Dispose()
    return , $codes
}

$stamp = Get-Date -Format 'yyyyMMddHHmmss'

Write-Line '========== 1. Login and role =========='
$adminLogin = Call-Api -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'admin'; password = '123456'; role = 'ADMIN' }
Expect 'admin login' (Get-Code $adminLogin) 200
Expect 'admin role' $adminLogin.data.role 'ADMIN'

$operatorLogin = Call-Api -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'operator02'; password = '123456'; role = 'OPERATOR' }
Expect 'operator02 login' (Get-Code $operatorLogin) 200
Expect 'operator02 role' $operatorLogin.data.role 'OPERATOR'

$ownerLogin = Call-Api -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'zhangwei'; password = '123456'; role = 'OWNER' }
Expect 'zhangwei login' (Get-Code $ownerLogin) 200
Expect 'zhangwei role' $ownerLogin.data.role 'OWNER'

$adminToken = $adminLogin.data.token
$operatorToken = $operatorLogin.data.token
$ownerToken = $ownerLogin.data.token

if (-not $adminToken -or -not $operatorToken -or -not $ownerToken) {
    Write-Line ''
    Write-Line 'ABORT: login token missing, cannot continue.'
    exit 1
}

Write-Line ''
Write-Line '========== 2. Permission matrix =========='
$r = Call-Api -Method 'GET' -Path '/api/operator/fee-rules' -Token $ownerToken
Expect 'owner -> /api/operator/fee-rules is 403' (Get-Code $r) 403

$r = Call-Api -Method 'GET' -Path '/api/admin/finance/overview' -Token $ownerToken
Expect 'owner -> /api/admin/finance/overview is 403' (Get-Code $r) 403

$r = Call-Api -Method 'GET' -Path '/api/admin/finance/overview' -Token $operatorToken
Expect 'operator -> /api/admin/finance/overview is 403' (Get-Code $r) 403

$r = Call-Api -Method 'GET' -Path '/api/operator/fee-rules' -Token $operatorToken
Expect 'operator -> /api/operator/fee-rules is 200' (Get-Code $r) 200

$r = Call-Api -Method 'GET' -Path '/api/admin/finance/overview' -Token $adminToken
Expect 'admin -> /api/admin/finance/overview is 200' (Get-Code $r) 200

Write-Line ''
Write-Line '========== 3. Data ownership =========='
$ownerBills = Call-Api -Method 'GET' -Path '/api/owner/bills?pageNum=1&pageSize=10' -Token $ownerToken
Expect 'owner bill page is 200' (Get-Code $ownerBills) 200
$ownerBillRows = @($ownerBills.data.list)
$ownerBillId = 0
if ($ownerBillRows.Count -gt 0) {
    $ownerBillId = [long]$ownerBillRows[0].id
    Write-Line ("      zhangwei bill id={0} period={1} feeType={2} status={3}" -f $ownerBillRows[0].id, $ownerBillRows[0].period, $ownerBillRows[0].feeType, $ownerBillRows[0].billStatus)
}

if ($ownerBillId -gt 0) {
    $linaLogin = Call-Api -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'lina'; password = '123456'; role = 'OWNER' }
    Expect 'lina login' (Get-Code $linaLogin) 200
    $linaToken = $linaLogin.data.token
    $cross = Call-Api -Method 'GET' -Path "/api/owner/bills/$ownerBillId" -Token $linaToken
    $crossCode = Get-Code $cross
    Expect 'other owner bill detail is 403 or 404' $crossCode @(403, 404)
    Write-Line ("      INFO lina reading zhangwei bill {0} -> code={1} message={2}" -f $ownerBillId, $crossCode, (Get-Message $cross))
} else {
    $script:fail++
    Write-Line '      [FAIL] zhangwei owns no bill, ownership case cannot run'
}

Write-Line ''
Write-Line '========== 4. Batch generate idempotency =========='
$billTotalBefore = Call-Api -Method 'GET' -Path '/api/admin/finance/bills?pageNum=1&pageSize=10' -Token $adminToken
Write-Line ("      INFO bill total before generate = {0}" -f $billTotalBefore.data.total)

$gen1 = Call-Api -Method 'POST' -Path '/api/operator/bills/generate' -Token $operatorToken -Body @{ period = '2026-12'; dueDate = '2026-12-10' }
Expect 'generate round 1 is 200' (Get-Code $gen1) 200
Write-Line ("      INFO round 1 generated={0} skipped={1} missing={2}" -f $gen1.data.generated, $gen1.data.skipped, $gen1.data.missingCount)
Expect 'generate round 1 generated=0' $gen1.data.generated 0

$gen2 = Call-Api -Method 'POST' -Path '/api/operator/bills/generate' -Token $operatorToken -Body @{ period = '2026-12'; dueDate = '2026-12-10' }
Expect 'generate round 2 is 200' (Get-Code $gen2) 200
Write-Line ("      INFO round 2 generated={0} skipped={1} missing={2}" -f $gen2.data.generated, $gen2.data.skipped, $gen2.data.missingCount)
Expect 'generate round 2 generated=0' $gen2.data.generated 0

$billTotalAfter = Call-Api -Method 'GET' -Path '/api/admin/finance/bills?pageNum=1&pageSize=10' -Token $adminToken
Write-Line ("      INFO bill total after generate = {0}" -f $billTotalAfter.data.total)

Write-Line ''
Write-Line '========== 5. Duplicate payment confirmation =========='
$billId1 = New-TestBill -Period '1999-01' -OwnerId 4 -RoomId 1 -Token $operatorToken
if ($billId1 -gt 0) {
    [void]$script:residual.Add([pscustomobject]@{ Id = $billId1; Period = '1999-01'; Status = $script:lastBillStatus })
}

$orderNo1 = ''
if ($billId1 -le 0) {
    $script:fail++
    Write-Line '      [FAIL] test bill 1999-01 unavailable (no bill id returned)'
} elseif ($script:lastBillStatus -ne 'PENDING') {
    Skip-Line 'duplicate payment confirmation' ("bill {0} is {1}, needs the cleanup SQL before a clean re-run" -f $billId1, $script:lastBillStatus)
} else {
    $pay1 = Call-Api -Method 'POST' -Path "/api/owner/bills/$billId1/pay" -Token $ownerToken -Body @{ requestKey = "smoke-repeat-$stamp" }
    Expect 'pay bill 1999-01 is 200' (Get-Code $pay1) 200
    $orderNo1 = [string]$pay1.data.orderNo
    Write-Line ("      INFO orderNo={0} billNo={1} amount={2}" -f $orderNo1, $pay1.data.billNo, $pay1.data.amount)

    if ($orderNo1) {
        $confirm1 = Call-Api -Method 'POST' -Path "/api/owner/payments/$orderNo1/confirm" -Token $ownerToken
        Expect 'first confirm is 200' (Get-Code $confirm1) 200
        Write-Line ("      INFO recordNo={0} paidAt={1}" -f $confirm1.data.recordNo, $confirm1.data.paidAt)

        $confirm2 = Call-Api -Method 'POST' -Path "/api/owner/payments/$orderNo1/confirm" -Token $ownerToken
        Expect-Different 'second confirm is not 200' (Get-Code $confirm2) 200
        Write-Line ("      INFO second confirm -> code={0} message={1}" -f (Get-Code $confirm2), (Get-Message $confirm2))
    } else {
        $script:fail++
        Write-Line '      [FAIL] pay did not return orderNo'
    }
}

Write-Line ''
Write-Line '========== 6. Concurrent payment confirmation =========='
$billId2 = New-TestBill -Period '1999-02' -OwnerId 4 -RoomId 1 -Token $operatorToken
if ($billId2 -gt 0) {
    [void]$script:residual.Add([pscustomobject]@{ Id = $billId2; Period = '1999-02'; Status = $script:lastBillStatus })
}

if ($billId2 -le 0) {
    $script:fail++
    Write-Line '      [FAIL] test bill 1999-02 unavailable (no bill id returned)'
} elseif ($script:lastBillStatus -ne 'PENDING') {
    Skip-Line 'concurrent payment confirmation' ("bill {0} is {1}, needs the cleanup SQL before a clean re-run" -f $billId2, $script:lastBillStatus)
} else {
    $pay2 = Call-Api -Method 'POST' -Path "/api/owner/bills/$billId2/pay" -Token $ownerToken -Body @{ requestKey = "smoke-concurrent-$stamp" }
    Expect 'pay bill 1999-02 is 200' (Get-Code $pay2) 200
    $orderNo2 = [string]$pay2.data.orderNo
    Write-Line ("      INFO orderNo2={0}" -f $orderNo2)

    if ($orderNo2) {
        $codes = Invoke-ConcurrentPost -Path "/api/owner/payments/$orderNo2/confirm" -Token $ownerToken -Count 5
        Write-Line ("      INFO concurrent codes = {0}" -f ($codes -join ', '))
        $okCount = 0
        foreach ($c in $codes) {
            if ($c -eq '200') { $okCount++ }
        }
        Expect 'concurrent confirm success count' $okCount 1
        Expect 'concurrent confirm response count' @($codes).Count 5
    } else {
        $script:fail++
        Write-Line '      [FAIL] pay did not return orderNo2'
    }
}

Write-Line ''
Write-Line '========== 7. Cancel protection for a paid bill =========='
if ($billId1 -gt 0) {
    $status1 = Get-BillStatus -Id $billId1 -FeeType 'WATER' -Period '1999-01' -Token $operatorToken
    Write-Line ("      INFO bill {0} status={1}" -f $billId1, $status1)
    if ($status1 -eq 'PAID' -or $status1 -eq 'REFUNDING' -or $status1 -eq 'REFUNDED') {
        $cancel = Call-Api -Method 'PUT' -Path "/api/operator/bills/$billId1/cancel?remark=test" -Token $operatorToken
        Expect-Different 'cancel paid bill is not 200' (Get-Code $cancel) 200
        Write-Line ("      INFO cancel paid bill -> code={0} message={1}" -f (Get-Code $cancel), (Get-Message $cancel))
    } else {
        Skip-Line 'cancel paid bill' ("bill {0} is {1}, not a paid bill anymore" -f $billId1, $status1)
    }
} else {
    $script:fail++
    Write-Line '      [FAIL] no test bill available for the cancel case'
}

Write-Line ''
Write-Line '========== 8. Admin summary consistency =========='
$adminOverview = Call-Api -Method 'GET' -Path '/api/admin/finance/overview' -Token $adminToken
Expect 'admin finance overview is 200' (Get-Code $adminOverview) 200
Write-Line ("      INFO totalReceivable={0} totalReceived={1} pendingCount={2} overdueCount={3}" -f $adminOverview.data.totalReceivable, $adminOverview.data.totalReceived, $adminOverview.data.pendingCount, $adminOverview.data.overdueCount)

$adminBills = Call-Api -Method 'GET' -Path '/api/admin/finance/bills?pageNum=1&pageSize=100' -Token $adminToken
Expect 'admin finance bills is 200' (Get-Code $adminBills) 200
$billTotal = [long]$adminBills.data.total
$billRows = @($adminBills.data.list).Count
Write-Line ("      INFO admin bills total={0} rows={1}" -f $billTotal, $billRows)
if ($billTotal -le 100) {
    Expect 'admin bills total equals row count' $billRows $billTotal
} else {
    Write-Line '      SKIP total check: total > 100'
}

Write-Line ''
Write-Line '========== 9. Refund (whole bill) =========='
$refundBillId = 33
$refundPeriod = '1999-01'

# 9.1 unpaid bill cannot be refunded
$unpaidApply = Call-Api -Method 'POST' -Path '/api/owner/bills/16/refund-request' -Token $ownerToken -Body @{ reason = 'smoke refund'; requestKey = "smoke-refund-16-$stamp" }
Expect 'refund request on unpaid bill 16 is 409' (Get-Code $unpaidApply) 409
Write-Line ("      INFO -> code={0} message={1}" -f (Get-Code $unpaidApply), (Get-Message $unpaidApply))

# 9.2 another owner's bill is invisible
if (-not $linaToken) {
    $linaLogin2 = Call-Api -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'lina'; password = '123456'; role = 'OWNER' }
    $linaToken = $linaLogin2.data.token
}
$crossApply = Call-Api -Method 'POST' -Path "/api/owner/bills/$refundBillId/refund-request" -Token $linaToken -Body @{ reason = 'smoke refund'; requestKey = "smoke-refund-cross-$stamp" }
Expect 'other owner refund request on bill 33 is 404' (Get-Code $crossApply) 404
Write-Line ("      INFO -> code={0} message={1}" -f (Get-Code $crossApply), (Get-Message $crossApply))

$refundStatusStart = Get-BillStatus -Id $refundBillId -FeeType 'WATER' -Period $refundPeriod -Token $operatorToken
Write-Line ("      INFO bill {0} status before refund cases = {1}" -f $refundBillId, $refundStatusStart)

$requestNo1 = ''
$pendingId1 = 0
if ($refundStatusStart -eq 'REFUNDED' -or $refundStatusStart -eq 'REFUNDING') {
    Skip-Line 'refund apply / reject flow' ("bill {0} is {1}, needs the cleanup SQL before a clean re-run" -f $refundBillId, $refundStatusStart)
} else {
    # 9.3 normal apply on a paid bill
    $apply1 = Call-Api -Method 'POST' -Path "/api/owner/bills/$refundBillId/refund-request" -Token $ownerToken -Body @{ reason = 'smoke refund'; requestKey = "smoke-refund-33-$stamp" }
    Expect 'refund apply on paid bill 33 is 200' (Get-Code $apply1) 200
    $requestNo1 = [string]$apply1.data.requestNo
    Write-Line ("      INFO requestNo={0} requestStatus={1} amount={2}" -f $requestNo1, $apply1.data.requestStatus, $apply1.data.amount)
    Expect 'bill 33 becomes REFUNDING' (Get-BillStatus -Id $refundBillId -FeeType 'WATER' -Period $refundPeriod -Token $operatorToken) 'REFUNDING'

    # 9.4 duplicate apply is refused
    $applyDup = Call-Api -Method 'POST' -Path "/api/owner/bills/$refundBillId/refund-request" -Token $ownerToken -Body @{ reason = 'smoke refund'; requestKey = "smoke-refund-33-dup-$stamp" }
    Expect 'duplicate refund apply is 409' (Get-Code $applyDup) 409
    Write-Line ("      INFO -> code={0} message={1}" -f (Get-Code $applyDup), (Get-Message $applyDup))

    # 9.5 operator sees the pending request
    $pendingId1 = Get-RefundId -RequestNo $requestNo1 -Status 'PENDING' -Token $operatorToken
    Expect-Different 'pending refund visible in operator list' $pendingId1 0
    Write-Line ("      INFO operator refund id={0}" -f $pendingId1)

    # 9.6 reject restores the bill to PAID
    if ($pendingId1 -gt 0) {
        $reject = Call-Api -Method 'POST' -Path "/api/operator/refunds/$pendingId1/reject?remark=smoke%20reject" -Token $operatorToken
        Expect 'reject refund is 200' (Get-Code $reject) 200
        Expect 'bill 33 back to PAID after reject' (Get-BillStatus -Id $refundBillId -FeeType 'WATER' -Period $refundPeriod -Token $operatorToken) 'PAID'

        # 9.7 apply again after rejection
        $apply2 = Call-Api -Method 'POST' -Path "/api/owner/bills/$refundBillId/refund-request" -Token $ownerToken -Body @{ reason = 'smoke refund again'; requestKey = "smoke-refund-33-again-$stamp" }
        Expect 'refund apply after reject is 200' (Get-Code $apply2) 200
        $requestNo2 = [string]$apply2.data.requestNo
        Write-Line ("      INFO requestNo2={0}" -f $requestNo2)

        $pendingId2 = Get-RefundId -RequestNo $requestNo2 -Status 'PENDING' -Token $operatorToken
        Expect-Different 'second pending refund visible in operator list' $pendingId2 0
        Write-Line ("      INFO operator refund id2={0}" -f $pendingId2)

        # 9.8 concurrent approve, only one may win
        if ($pendingId2 -gt 0) {
            $approveCodes = Invoke-ConcurrentPost -Path "/api/operator/refunds/$pendingId2/approve" -Token $operatorToken -Count 5
            Write-Line ("      INFO approve codes = {0}" -f ($approveCodes -join ', '))
            $approveOk = 0
            foreach ($c in $approveCodes) {
                if ($c -eq '200') { $approveOk++ }
            }
            Expect 'concurrent approve success count' $approveOk 1
            Expect 'concurrent approve response count' @($approveCodes).Count 5
            Expect 'bill 33 is REFUNDED after approve' (Get-BillStatus -Id $refundBillId -FeeType 'WATER' -Period $refundPeriod -Token $operatorToken) 'REFUNDED'
        } else {
            $script:fail++
            Write-Line '      [FAIL] second pending refund id not found'
        }

        # 9.9 a refunded bill rejects further refunds and cannot be cancelled
        $apply3 = Call-Api -Method 'POST' -Path "/api/owner/bills/$refundBillId/refund-request" -Token $ownerToken -Body @{ reason = 'smoke refund final'; requestKey = "smoke-refund-33-final-$stamp" }
        Expect 'refund apply on REFUNDED bill is 409' (Get-Code $apply3) 409
        Write-Line ("      INFO -> code={0} message={1}" -f (Get-Code $apply3), (Get-Message $apply3))

        $cancelRefunded = Call-Api -Method 'PUT' -Path "/api/operator/bills/$refundBillId/cancel?remark=test" -Token $operatorToken
        Expect-Different 'cancel REFUNDED bill is not 200' (Get-Code $cancelRefunded) 200
        Write-Line ("      INFO -> code={0} message={1}" -f (Get-Code $cancelRefunded), (Get-Message $cancelRefunded))
    } else {
        $script:fail++
        Write-Line '      [FAIL] pending refund id not found'
    }
}

Write-Line ''
Write-Line '========== 10. Admin refund aggregation =========='
$adminOverview2 = Call-Api -Method 'GET' -Path '/api/admin/finance/overview' -Token $adminToken
Expect 'admin overview is 200 (refund fields)' (Get-Code $adminOverview2) 200
Write-Line ("      INFO refundedCount={0} refundedAmount={1}" -f $adminOverview2.data.refundedCount, $adminOverview2.data.refundedAmount)
Expect-AtLeast 'overview refundedCount' ([long]$adminOverview2.data.refundedCount) 1
Expect-AtLeast 'overview refundedAmount' ([double]$adminOverview2.data.refundedAmount) 0.01

$adminRefunds = Call-Api -Method 'GET' -Path '/api/admin/finance/refunds?pageNum=1&pageSize=100' -Token $adminToken
Expect 'admin refund list is 200' (Get-Code $adminRefunds) 200
$refundNos = @()
foreach ($row in @($adminRefunds.data.list)) {
    if ([long]$row.billId -eq $refundBillId -and [string]$row.requestStatus -eq 'APPROVED' -and $row.refundNo) {
        $refundNos += [string]$row.refundNo
    }
}
Write-Line ("      INFO approved refund rows for bill 33 = {0} ({1})" -f $refundNos.Count, ($refundNos -join ', '))
Expect-AtLeast 'admin refund rows for bill 33 with refundNo' $refundNos.Count 1

Write-Line ''
Write-Line '========== 11. Summary =========='
Write-Line ("PASS = {0}, FAIL = {1}, SKIP = {2}" -f $script:pass, $script:fail, $script:skip)

Write-Line ''
Write-Line '---------- residual test bills (no delete API) ----------'
$residualIds = @()
foreach ($item in $script:residual) {
    $residualIds += [string]$item.Id
    $liveStatus = Get-BillStatus -Id $item.Id -FeeType 'WATER' -Period $item.Period -Token $operatorToken
    Write-Line ("      bill id={0} period={1} feeType=WATER roomId=1 ownerId=4 amount=0.01 status={2}" -f $item.Id, $item.Period, $liveStatus)
}
if ($residualIds.Count -eq 0) {
    Write-Line '      none'
} else {
    $idList = $residualIds -join ','
    Write-Line ''
    Write-Line '---------- cleanup SQL for DBA (run manually, order matters for FK) ----------'
    Write-Line ("DELETE FROM refund_record WHERE bill_id IN ({0});" -f $idList)
    Write-Line ("DELETE FROM refund_request WHERE bill_id IN ({0});" -f $idList)
    Write-Line ("DELETE FROM payment_record WHERE bill_id IN ({0});" -f $idList)
    Write-Line ("DELETE FROM payment_order WHERE bill_id IN ({0});" -f $idList)
    Write-Line ("DELETE FROM bill WHERE id IN ({0});" -f $idList)
}

Write-Line ''
if ($script:fail -gt 0) {
    Write-Line 'RESULT: FAILED'
    exit 1
}
Write-Line 'RESULT: PASSED'
exit 0
