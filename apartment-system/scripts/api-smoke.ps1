# 住宅公寓管理系统 - 后端接口巡检脚本（三平台三角色）
# 用法（在项目根目录执行）：
#   powershell -NoProfile -ExecutionPolicy Bypass -File apartment-system\scripts\api-smoke.ps1
# 说明：后端统一返回 HTTP 200 + body.code，业务结果一律以 code 判定
#       /api/admin/**  仅 ADMIN；/api/operator/** 允许 ADMIN 与 OPERATOR；/api/owner/** 仅 OWNER

param(
    [string]$BaseUrl = 'http://127.0.0.1:8080'
)

# ---------- 控制台按 UTF-8 输出，避免中文乱码 ----------
try {
    [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
    $OutputEncoding = [System.Text.Encoding]::UTF8
} catch {
    # 部分宿主不支持修改控制台编码，忽略即可
}
$ProgressPreference = 'SilentlyContinue'

$script:pass = 0
$script:fail = 0

function Write-Line {
    param([string]$Text)
    Write-Host $Text
}

# 统一调用：自己按 UTF-8 解码响应字节，避免 PowerShell 5 按 Latin-1 解析导致中文乱码
function Call-Api {
    param(
        [string]$Name,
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
        TimeoutSec      = 15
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

        $code = $result.code
        $message = $result.message
        $info = '空'

        if ($null -ne $result.data) {
            if ($result.data -is [System.Array]) {
                $info = "数组 $($result.data.Count) 条"
            } elseif ($result.data.PSObject.Properties.Name -contains 'list') {
                $info = "分页 total=$($result.data.total) 本页=$($result.data.list.Count)"
            } elseif ($result.data -is [string]) {
                $info = "字符串 $($result.data)"
            } elseif ($result.data -is [int] -or $result.data -is [long]) {
                $info = "数值 $($result.data)"
            } else {
                $info = '对象'
            }
        }

        $state = 'BIZ'
        if ($code -eq 200) { $state = 'OK ' }
        Write-Line ("{0} {1,-6} {2,-44} code={3,-4} {4} | {5}" -f $state, $Method, $Path, $code, $message, $info)
        return $result
    } catch {
        Write-Line ("ERR  {0,-6} {1,-44} 请求异常: {2}" -f $Method, $Path, $_.Exception.Message)
        return $null
    }
}

function Expect {
    param(
        [string]$Label,
        $Actual,
        [object[]]$Expected
    )

    if ($Expected -contains $Actual) {
        $script:pass++
        Write-Line ("      [PASS] {0}（期望 {1}，实际 {2}）" -f $Label, ($Expected -join '/'), $Actual)
    } else {
        $script:fail++
        Write-Line ("      [FAIL] {0}（期望 {1}，实际 {2}）" -f $Label, ($Expected -join '/'), $Actual)
    }
}

Write-Line '========== 1. 服务存活 =========='
$health = Call-Api -Name '健康检查' -Method 'GET' -Path '/api/health'
Expect '健康检查' $health.code 200

Write-Line ''
Write-Line '========== 2. 登录与鉴权 =========='
$adminLogin = Call-Api -Name '管理员登录' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'admin'; password = '123456'; role = 'ADMIN' }
Expect '管理员登录' $adminLogin.code 200
Expect '管理员角色识别' $adminLogin.data.role 'ADMIN'

$operatorLogin = Call-Api -Name '运营人员登录' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'operator01'; password = '123456'; role = 'OPERATOR' }
Expect '运营人员登录 operator01' $operatorLogin.code 200
Expect '运营人员角色识别' $operatorLogin.data.role 'OPERATOR'

$operator2Login = Call-Api -Name '运营人员登录' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'operator02'; password = '123456'; role = 'OPERATOR' }
Expect '运营人员登录 operator02' $operator2Login.code 200

$owner = Call-Api -Name '业主登录' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'zhangwei'; password = '123456'; role = 'OWNER' }
Expect '业主登录 zhangwei' $owner.code 200

$lina = Call-Api -Name '业主登录' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'lina'; password = '123456'; role = 'OWNER' }
Expect '业主登录 lina' $lina.code 200

Write-Line ("      token 长度={0}；审核状态={1}" -f $owner.data.token.Length, $owner.data.auditStatus)

$badPassword = Call-Api -Name '错误密码' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'zhangwei'; password = 'wrong-pwd'; role = 'OWNER' }
Expect '错误密码被拒绝' $badPassword.code 401

$ownerToAdminEntry = Call-Api -Name '业主走管理端入口' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'zhangwei'; password = '123456'; role = 'ADMIN' }
Expect '业主走管理端入口被拒绝' $ownerToAdminEntry.code 403

$operatorToOwnerEntry = Call-Api -Name '运营人员走业主端入口' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'operator01'; password = '123456'; role = 'OWNER' }
Expect '运营人员走业主端入口被拒绝' $operatorToOwnerEntry.code 403

$adminToOperatorEntry = Call-Api -Name '管理员走物业端入口' -Method 'POST' -Path '/api/auth/login' -Body @{ username = 'admin'; password = '123456'; role = 'OPERATOR' }
Expect '管理员走物业端入口被拒绝' $adminToOperatorEntry.code 403

$noToken = Call-Api -Name '无令牌访问' -Method 'GET' -Path '/api/owner/profile'
Expect '无令牌返回 401' $noToken.code 401

$fakeToken = Call-Api -Name '伪造令牌' -Method 'GET' -Path '/api/owner/profile' -Token 'invalid.token.value'
Expect '伪造令牌返回 401' $fakeToken.code 401

$adminToken = $adminLogin.data.token
$operatorToken = $operatorLogin.data.token
$ownerToken = $owner.data.token

Write-Line ''
Write-Line '========== 3. 三角色权限矩阵 =========='
Expect '业主访问管理端接口 403' (Call-Api -Name '业主访问管理端' -Method 'GET' -Path '/api/admin/overview' -Token $ownerToken).code 403
Expect '业主访问物业端接口 403' (Call-Api -Name '业主访问物业端' -Method 'GET' -Path '/api/operator/rooms?pageNum=1&pageSize=5' -Token $ownerToken).code 403

Expect '运营人员访问管理端接口 403' (Call-Api -Name '运营访问管理端' -Method 'GET' -Path '/api/admin/overview' -Token $operatorToken).code 403
Expect '运营人员访问物业端接口 200' (Call-Api -Name '运营访问物业端' -Method 'GET' -Path '/api/operator/rooms?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '运营人员访问业主端接口 403' (Call-Api -Name '运营访问业主端' -Method 'GET' -Path '/api/owner/profile' -Token $operatorToken).code 403

Expect '管理员访问管理端接口 200' (Call-Api -Name '管理员访问管理端' -Method 'GET' -Path '/api/admin/overview' -Token $adminToken).code 200
Expect '管理员访问物业端接口 200' (Call-Api -Name '管理员访问物业端' -Method 'GET' -Path '/api/operator/rooms?pageNum=1&pageSize=5' -Token $adminToken).code 200
Expect '管理员访问业主端接口 403' (Call-Api -Name '管理员访问业主端' -Method 'GET' -Path '/api/owner/profile' -Token $adminToken).code 403

Write-Line ''
Write-Line '========== 4. 业主端接口 =========='
$profile = Call-Api -Name '个人资料' -Method 'GET' -Path '/api/owner/profile' -Token $ownerToken
Expect '个人资料' $profile.code 200
Expect '中文响应解码正确' $profile.data.displayName '张伟'
Write-Line ("      displayName={0}；auditStatus={1}；phone={2}" -f $profile.data.displayName, $profile.data.auditStatus, $profile.data.phone)

Expect '楼宇列表' (Call-Api -Name '楼宇列表' -Method 'GET' -Path '/api/owner/buildings' -Token $ownerToken).code 200
Expect '房源分页' (Call-Api -Name '房源分页' -Method 'GET' -Path '/api/owner/rooms?pageNum=1&pageSize=5' -Token $ownerToken).code 200
Expect '房源按状态筛选' (Call-Api -Name '房源筛选' -Method 'GET' -Path '/api/owner/rooms?useStatus=VACANT&pageNum=1&pageSize=5' -Token $ownerToken).code 200
Expect '入住记录' (Call-Api -Name '入住记录' -Method 'GET' -Path '/api/owner/stays' -Token $ownerToken).code 200
Expect '入住中记录' (Call-Api -Name '入住中记录' -Method 'GET' -Path '/api/owner/stays?stayStatus=ACTIVE' -Token $ownerToken).code 200
Expect '申请分页' (Call-Api -Name '申请分页' -Method 'GET' -Path '/api/owner/applications?pageNum=1&pageSize=5' -Token $ownerToken).code 200
Expect '申请按状态筛选' (Call-Api -Name '申请筛选' -Method 'GET' -Path '/api/owner/applications?applicationStatus=SUBMITTED&pageNum=1&pageSize=5' -Token $ownerToken).code 200
Expect '门禁授权' (Call-Api -Name '门禁授权' -Method 'GET' -Path '/api/owner/permissions' -Token $ownerToken).code 200
Expect '公告分页' (Call-Api -Name '公告分页' -Method 'GET' -Path '/api/owner/notices?pageNum=1&pageSize=5' -Token $ownerToken).code 200

$noticePage = Call-Api -Name '公告取 id' -Method 'GET' -Path '/api/owner/notices?pageNum=1&pageSize=1' -Token $ownerToken
$noticeId = $noticePage.data.list[0].id
Expect '公告详情' (Call-Api -Name '公告详情' -Method 'GET' -Path "/api/owner/notices/$noticeId" -Token $ownerToken).code 200

Expect '访客列表' (Call-Api -Name '访客列表' -Method 'GET' -Path '/api/owner/visitors' -Token $ownerToken).code 200
Expect '车辆列表' (Call-Api -Name '车辆列表' -Method 'GET' -Path '/api/owner/vehicles' -Token $ownerToken).code 200
Expect '咨询会话列表' (Call-Api -Name '咨询会话' -Method 'GET' -Path '/api/owner/consultation/sessions' -Token $ownerToken).code 200
Expect '智能推荐选项' (Call-Api -Name '推荐选项' -Method 'GET' -Path '/api/owner/recommendations/options' -Token $ownerToken).code 200

$ask = Call-Api -Name '智能咨询提问' -Method 'POST' -Path '/api/owner/consultation/ask' -Token $ownerToken -Body @{ question = '如何提交入住申请？' }
Expect '咨询命中知识库' $ask.data.matched $true
if ($ask.data.answerText) {
    $slice = [Math]::Min(36, $ask.data.answerText.Length)
    Write-Line ("      回答摘要：{0}" -f $ask.data.answerText.Substring(0, $slice))
}

$appPage = Call-Api -Name '申请取 id' -Method 'GET' -Path '/api/owner/applications?pageNum=1&pageSize=1' -Token $ownerToken
$appId = $appPage.data.list[0].id
Expect '申请进度' (Call-Api -Name '申请进度' -Method 'GET' -Path "/api/owner/applications/$appId/progress" -Token $ownerToken).code 200
Expect '他人申请不可见' (Call-Api -Name '越权查看申请' -Method 'GET' -Path "/api/owner/applications/$appId/progress" -Token $lina.data.token).code @(403, 404)

Write-Line ''
Write-Line '========== 5. 物业运营端接口 =========='
Expect '业主账号列表' (Call-Api -Name '业主账号列表' -Method 'GET' -Path '/api/operator/owners?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '楼宇列表' (Call-Api -Name '运营端楼宇' -Method 'GET' -Path '/api/operator/buildings' -Token $operatorToken).code 200
Expect '房间列表' (Call-Api -Name '运营端房间' -Method 'GET' -Path '/api/operator/rooms?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '申请列表' (Call-Api -Name '运营端申请' -Method 'GET' -Path '/api/operator/applications?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '入住申请筛选' (Call-Api -Name '入住申请筛选' -Method 'GET' -Path '/api/operator/applications?applicationType=CHECK_IN&pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '退房申请筛选' (Call-Api -Name '退房申请筛选' -Method 'GET' -Path '/api/operator/applications?applicationType=CHECK_OUT&pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '门禁区域' (Call-Api -Name '运营端门禁区域' -Method 'GET' -Path '/api/operator/access-areas' -Token $operatorToken).code 200
Expect '门禁权限' (Call-Api -Name '运营端门禁权限' -Method 'GET' -Path '/api/operator/permissions?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '公告列表' (Call-Api -Name '运营端公告' -Method 'GET' -Path '/api/operator/notices?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '访客列表' (Call-Api -Name '运营端访客' -Method 'GET' -Path '/api/operator/visitors?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '车辆列表' (Call-Api -Name '运营端车辆' -Method 'GET' -Path '/api/operator/vehicles?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '知识分类' (Call-Api -Name '运营端知识分类' -Method 'GET' -Path '/api/operator/knowledge-categories' -Token $operatorToken).code 200
Expect '知识条目' (Call-Api -Name '运营端知识条目' -Method 'GET' -Path '/api/operator/knowledge?pageNum=1&pageSize=5' -Token $operatorToken).code 200
Expect '未命中问题' (Call-Api -Name '运营端未命中问题' -Method 'GET' -Path '/api/operator/dialogues/unmatched?pageNum=1&pageSize=5' -Token $operatorToken).code 200

$overview = Call-Api -Name '运营统计概况' -Method 'GET' -Path '/api/operator/statistics/overview?startDate=2026-01-01&endDate=2026-12-31' -Token $operatorToken
Expect '运营统计概况' $overview.code 200
Write-Line ("      房间总数={0}；已入住={1}；入住率={2}" -f $overview.data.totalRooms, $overview.data.occupiedRooms, $overview.data.occupancyRate)

Expect '楼宇入住统计' (Call-Api -Name '运营端楼宇统计' -Method 'GET' -Path '/api/operator/statistics/buildings' -Token $operatorToken).code 200
Expect '申请趋势' (Call-Api -Name '运营端申请趋势' -Method 'GET' -Path '/api/operator/statistics/trend?startDate=2026-01-01&endDate=2026-12-31' -Token $operatorToken).code 200
Expect '导出记录' (Call-Api -Name '运营端导出记录' -Method 'GET' -Path '/api/operator/statistics/exports?pageNum=1&pageSize=5' -Token $operatorToken).code 200

Write-Line ''
Write-Line '========== 6. 管理端专属接口 =========='
$adminOverview = Call-Api -Name '系统概览' -Method 'GET' -Path '/api/admin/overview' -Token $adminToken
Expect '系统概览' $adminOverview.code 200
Write-Line ("      管理员={0}；运营人员={1}；业主={2}；待审业主={3}" -f $adminOverview.data.admins, $adminOverview.data.operators, $adminOverview.data.owners, $adminOverview.data.pendingOwners)

Expect '账号列表' (Call-Api -Name '账号列表' -Method 'GET' -Path '/api/admin/accounts?pageNum=1&pageSize=10' -Token $adminToken).code 200
Expect '运营人员筛选' (Call-Api -Name '运营人员筛选' -Method 'GET' -Path '/api/admin/accounts?role=OPERATOR&pageNum=1&pageSize=10' -Token $adminToken).code 200
Expect '登录日志' (Call-Api -Name '登录日志' -Method 'GET' -Path '/api/admin/logs/login?pageNum=1&pageSize=5' -Token $adminToken).code 200
Expect '操作日志' (Call-Api -Name '操作日志' -Method 'GET' -Path '/api/admin/logs/operation?pageNum=1&pageSize=5' -Token $adminToken).code 200

Write-Line ''
Write-Line '========== 7. 异常分支 =========='
Expect '不存在的公告返回 404' (Call-Api -Name '不存在公告' -Method 'GET' -Path '/api/owner/notices/999999' -Token $ownerToken).code 404
Expect '缺少房间号校验 400' (Call-Api -Name '缺房间号' -Method 'POST' -Path '/api/owner/applications/check-in' -Token $ownerToken -Body @{ remark = '缺参数'; requestKey = 'smoke-missing-room' }).code 400
Expect '缺少请求标识校验 400' (Call-Api -Name '缺 requestKey' -Method 'POST' -Path '/api/owner/applications/check-in' -Token $ownerToken -Body @{ roomId = 2 }).code 400
Expect '手机号格式校验 400' (Call-Api -Name '资料手机号非法' -Method 'PUT' -Path '/api/owner/profile' -Token $ownerToken -Body @{ displayName = '张伟'; realName = '张伟'; phone = '123' }).code 400

Write-Line ''
Write-Line '========== 8. Finance module smoke =========='
# Run scripts\finance-smoke.ps1 as a child process and fold its result into this report.
# The finance script prints its own summary line: PASS = x, FAIL = y, SKIP = z
$script:financeExit = 0
$script:financePass = 0
$script:financeFail = 0
$script:financeSkip = 0
$script:financeFound = $false
$financeScript = Join-Path $PSScriptRoot 'finance-smoke.ps1'
if (Test-Path $financeScript) {
    $script:financeFound = $true
    Write-Line ("      INFO running {0}" -f $financeScript)
    $psExe = Join-Path $env:SystemRoot 'System32\WindowsPowerShell\v1.0\powershell.exe'
    $financeOutput = & $psExe -NoProfile -ExecutionPolicy Bypass -File $financeScript -BaseUrl $BaseUrl 2>&1
    $script:financeExit = $LASTEXITCODE
    foreach ($line in @($financeOutput)) {
        $text = [string]$line
        Write-Line $text
        if ($text -match 'PASS = (\d+), FAIL = (\d+), SKIP = (\d+)') {
            $script:financePass = [int]$Matches[1]
            $script:financeFail = [int]$Matches[2]
            $script:financeSkip = [int]$Matches[3]
        }
    }
    # Child exited badly without a parsable summary: count it as one failure so it is not silent.
    if ($script:financeExit -ne 0 -and $script:financeFail -eq 0) {
        $script:financeFail = 1
        Write-Line '      [FAIL] finance smoke exited abnormally without a summary line'
    }
} else {
    Write-Line '      [SKIP] finance-smoke.ps1 not found, finance checks skipped'
}

Write-Line ''
Write-Line '========== 汇总 =========='
Write-Line ("通过 {0} 项，失败 {1} 项" -f $script:pass, $script:fail)
if ($script:financeFound) {
    Write-Line ("收费巡检：PASS={0} FAIL={1} SKIP={2} exit={3}" -f $script:financePass, $script:financeFail, $script:financeSkip, $script:financeExit)
} else {
    Write-Line '收费巡检：SKIP（finance-smoke.ps1 不存在）'
}
$totalFail = $script:fail + $script:financeFail
Write-Line ("合计失败 {0} 项" -f $totalFail)

if ($totalFail -gt 0) {
    exit 1
}
exit 0
