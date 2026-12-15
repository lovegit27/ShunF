# UI 验证：造一对用户与已完成订单，注入登录态后用无头 Chrome 截图三个页面
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$pub = 'E:\ShunFood\shunlu-frontend\src\static'
$outDir = 'E:\ShunFood\scripts\.tmp'
$chrome = 'C:\Program Files\Google\Chrome\Application\chrome.exe'
New-Item -ItemType Directory -Force -Path $pub, $outDir | Out-Null

function Call($method, $url, $body, $token) {
    $h = @{}
    if ($token) { $h['Authorization'] = 'Bearer ' + $token }
    $p = @{ Uri = ($base + $url); Method = $method; Headers = $h; UseBasicParsing = $true }
    if ($null -ne $body) {
        $p['ContentType'] = 'application/json; charset=utf-8'
        $p['Body'] = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 8))
    }
    try {
        $r = Invoke-WebRequest @p
        $text = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
    } catch {
        $resp = $_.Exception.Response
        if ($null -eq $resp) { throw }
        if ($resp -is [System.Net.HttpWebResponse]) {
            $reader = New-Object System.IO.StreamReader -ArgumentList $resp.GetResponseStream(), ([Text.Encoding]::UTF8)
            $text = $reader.ReadToEnd()
            $reader.Dispose()
        } elseif ($null -ne $resp.Content) {
            $text = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        } else {
            throw
        }
    }
    return ($text | ConvertFrom-Json)
}
function Post($url, $body, $token) { return Call 'POST' $url $body $token }

function NewUser($name, $gender, $building, $room, $tags, $vis) {
    $r = Post '/api/auth/register' @{
        nickname = $name; password = '12345678'; gender = $gender
        building = $building; room = $room; tags = $tags; tagVisibility = $vis
    } $null
    return @{ token = $r.data.token; user = $r.data.user }
}

function NewCompletedOrder($poster, $runner, $items) {
    $o = Post '/api/orders' @{ stallId = 1; items = $items; estPrice = 18; tip = 0; expectTime = '12:20'; showTagsAfter = $true } $poster.token
    $id = $o.data.id
    Post ("/api/orders/$id/accept") $null $runner.token | Out-Null
    Post ("/api/orders/$id/deliver") $null $runner.token | Out-Null
    Post ("/api/orders/$id/confirm") @{ actualPrice = 18 } $poster.token | Out-Null
    return $id
}

# 造一个「已完成、双方标签互相可见、还没表达感谢」的订单
$stamp = (Get-Date).ToString('HHmmss')
$a = NewUser ("小林$stamp") '男' '3栋' '512' @('王者荣耀', '健身', '摄影') 'after'
$b = NewUser ("阿泽$stamp") '男' '3栋' '608' @('王者荣耀', '篮球') 'after'
$orderId = NewCompletedOrder $a $b '麻辣香锅（微辣）+ 米饭'
Post ("/api/orders/$orderId/thanks") @{ type = '感谢'; message = '谢啦！下次我顺路带你' } $a.token | Out-Null
$inv = Post '/api/invites' @{ orderId = $orderId; type = '开黑'; message = '晚上一起上分？' } $a.token

function WriteBootstrap($file, $token, $user, $hashTarget) {
    $payload = @{ token = $token; user = $user } | ConvertTo-Json -Depth 6 -Compress
    $seed = [guid]::NewGuid().ToString('N')
    # 带上查询串才会整页重载；hash 单独变化不会触发路由重载
    $target = '/?seed=' + $seed + $hashTarget
    $html = @"
<!DOCTYPE html><html><head><meta charset="utf-8"><title>verify</title></head><body>
<script>
var p = $payload;
localStorage.setItem('shunlu_token', p.token);
localStorage.setItem('shunlu_user', JSON.stringify(p.user));
location.replace('$target');
</script></body></html>
"@
    Set-Content -Path $file -Value $html -Encoding UTF8
}

WriteBootstrap "$pub\__v-order.html" $a.token $a.user "/#/pages/order/order?id=$orderId"
WriteBootstrap "$pub\__v-message.html" $b.token $b.user '/#/pages/message/message'
WriteBootstrap "$pub\__v-profile.html" $a.token $a.user '/#/pages/profile/profile'

function Shot($name, $url, $size) {
    $png = Join-Path $outDir ($name + '.png')
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    # Chrome 把截图日志写到 stderr，这里一并吞掉，避免被当成脚本错误
    & $chrome --headless=new --disable-gpu --no-sandbox --hide-scrollbars --force-device-scale-factor=1 `
        --log-level=3 --window-size=$size --virtual-time-budget=15000 --screenshot="$png" $url 2>&1 | Out-Null
    $ErrorActionPreference = $prev
    if (Test-Path $png) { Write-Output ("SHOT  " + $name + "  " + (Get-Item $png).Length + " bytes") }
    else { Write-Output ("SHOT-FAIL " + $name) }
}

Shot 'order' 'http://localhost:5173/static/__v-order.html' '520,1500'
Shot 'message' 'http://localhost:5173/static/__v-message.html' '520,1200'

# 让 B 接受邀约，这样 A 的「我的」页才有结缘卡片可看
Post ("/api/invites/" + $inv.data.id + "/accept") $null $b.token | Out-Null

Shot 'profile' 'http://localhost:5173/static/__v-profile.html' '520,1500'

# 清掉注入登录态用的临时页面
Get-ChildItem (Join-Path $pub '__v-*.html') -ErrorAction SilentlyContinue | Remove-Item -Force
Write-Output ("ORDER_ID=" + $orderId)
Write-Output ("ORDER_ID=" + $orderId)
