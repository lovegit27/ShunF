# 破冰链路端到端冒烟测试：完成订单 → 感谢 → 互谢结缘 → 邀约 → 接受好友 → 标签可见性
# 说明：后端统一返回 HTTP 200 + body.code（0 成功，非 0 失败），故断言看 code。
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$fail = 0

function Show($name, $ok, $detail) {
    if ($ok) { Write-Output ("PASS  " + $name + "  " + $detail) }
    else { Write-Output ("FAIL  " + $name + "  " + $detail); $script:fail++ }
}

# 统一按 UTF-8 解码响应，避免 PowerShell 把 UTF-8 当 Latin-1 解析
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
    return $text | ConvertFrom-Json
}

function Post($url, $body, $token) { return Call 'POST' $url $body $token }
function Get2($url, $token) { return Call 'GET' $url $null $token }

function NewUser($name, $gender, $building, $room, $tags, $vis) {
    $r = Post '/api/auth/register' @{
        nickname = $name; password = '12345678'; gender = $gender
        building = $building; room = $room; tags = $tags; tagVisibility = $vis
    } $null
    return @{ token = $r.data.token; user = $r.data.user }
}

function NewCompletedOrder($poster, $runner, $items, $showTags) {
    $o = Post '/api/orders' @{ stallId = 1; items = $items; estPrice = 18; tip = 0; expectTime = '12:00'; showTagsAfter = $showTags } $poster.token
    $id = $o.data.id
    Post ("/api/orders/$id/accept") $null $runner.token | Out-Null
    Post ("/api/orders/$id/deliver") $null $runner.token | Out-Null
    Post ("/api/orders/$id/confirm") @{ actualPrice = 18 } $poster.token | Out-Null
    return $id
}

$stamp = (Get-Date).ToString('HHmmss')

# ---------- 第 1 组：完成 → 感谢 → 互谢结缘 ----------
Write-Output '--- 第 1 组：完成 → 感谢 → 互谢结缘 ---'
$a = NewUser ("甲$stamp") '男' '3栋' '512' @('王者荣耀', '健身') 'after'
$b = NewUser ("乙$stamp") '男' '3栋' '608' @('王者荣耀', '摄影') 'after'
$o1 = NewCompletedOrder $a $b '麻辣香锅' $true

$social = (Get2 ("/api/orders/$o1/social") $a.token).data
Show '订单已完成' ($social.completed -eq $true) ""
Show '完成后对方标签可见' (($social.partnerTags -join ',') -eq '王者荣耀,摄影') ("partnerTags=" + ($social.partnerTags -join ','))
Show '共同爱好' (($social.sharedTags -join ',') -eq '王者荣耀') ("sharedTags=" + ($social.sharedTags -join ','))
Show '可表达感谢' ($social.canThanks -eq $true) ""

$t1 = Post ("/api/orders/$o1/thanks") @{ type = '感谢'; message = '谢啦兄弟，下次我带你' } $a.token
Show '甲表达感谢' ($t1.code -eq 0 -and $t1.data.type -eq '感谢') ("code=" + $t1.code + " type=" + $t1.data.type)
$afterOne = (Get2 ("/api/orders/$o1/social") $a.token).data
Show '单向感谢未结缘' ($afterOne.areFriends -eq $false) ""
Show '感谢后不可再发' ($afterOne.canThanks -eq $false) ""

$dup = Post ("/api/orders/$o1/thanks") @{ type = '感谢' } $a.token
Show '重复感谢被拒(409)' ($dup.code -eq 409) ("code=" + $dup.code + " msg=" + $dup.msg)

Post ("/api/orders/$o1/thanks") @{ type = '点赞'; message = '下次还找你' } $b.token | Out-Null
$afterBoth = (Get2 ("/api/orders/$o1/social") $a.token).data
Show '互谢即结缘' ($afterBoth.areFriends -eq $true) ("source=" + $afterBoth.friendSource)
Show '结缘来源带档口' ($afterBoth.friendSource -like '*麻辣香锅*') ("source=" + $afterBoth.friendSource)
Show '本单感谢记录=2' ($afterBoth.thanks.Count -eq 2) ("thanks=" + $afterBoth.thanks.Count)

$friendsA = (Get2 '/api/friends/mine' $a.token).data
Show '甲好友统计=1' ($friendsA.count -eq 1) ("count=" + $friendsA.count + " partner=" + $friendsA.friends[0].partnerName)

$msgB = (Get2 '/api/messages/mine' $b.token).data
Show '乙收到感谢=1' ($msgB.thanksReceived.items.Count -eq 1) ("thanksReceived=" + $msgB.thanksReceived.items.Count)

# ---------- 第 2 组：邀约 → 接受 → 好友 ----------
Write-Output '--- 第 2 组：邀约 → 接受 → 好友 ---'
$c = NewUser ("丙$stamp") '女' '7栋' '301' @('健身', '音乐') 'after'
$d = NewUser ("丁$stamp") '女' '7栋' '405' @('健身', '考研') 'after'
$o2 = NewCompletedOrder $c $d '黄焖鸡米饭' $true

$invite = Post '/api/invites' @{ orderId = $o2; type = '健身'; message = '一起去操场跑两圈？' } $c.token
Show '邀约发起成功' ($invite.code -eq 0 -and $invite.data.status -eq '待回应') ("status=" + $invite.data.status + " id=" + $invite.data.id)

$dupInv = Post '/api/invites' @{ orderId = $o2; type = '开黑' } $c.token
Show '重复邀约被拒(409)' ($dupInv.code -eq 409) ("code=" + $dupInv.code)

$msgD = (Get2 '/api/messages/mine' $d.token).data
Show '丁收到待回应邀约=1' ($msgD.pendingCount -eq 1) ("pendingCount=" + $msgD.pendingCount)

$byOther = Post ("/api/invites/" + $invite.data.id + "/accept") $null $c.token
Show '发起方不能自己接受(403)' ($byOther.code -eq 403) ("code=" + $byOther.code)

$acc = Post ("/api/invites/" + $invite.data.id + "/accept") $null $d.token
Show '丁接受邀约' ($acc.code -eq 0 -and $acc.data.status -eq '已接受') ("status=" + $acc.data.status)

$friendsC = (Get2 '/api/friends/mine' $c.token).data
Show '邀约接受即结缘' ($friendsC.count -eq 1) ("count=" + $friendsC.count + " source=" + $friendsC.friends[0].stallName)

$again = Post ("/api/invites/" + $invite.data.id + "/accept") $null $d.token
Show '重复回应被拒(400)' ($again.code -eq 400) ("code=" + $again.code)

$friendInv = Post '/api/invites' @{ orderId = $o2; type = '约饭' } $c.token
Show '已是好友再邀约被拒(409)' ($friendInv.code -eq 409) ("code=" + $friendInv.code)

# ---------- 第 3 组：标签可见性 ----------
Write-Output '--- 第 3 组：标签可见性 ---'
$e = NewUser ("戊$stamp") '男' '3栋' '201' @('动漫') 'never'
$f = NewUser ("己$stamp") '男' '3栋' '202' @('动漫', '篮球') 'after'
$o3 = NewCompletedOrder $e $f '兰州拉面' $true

$s3 = (Get2 ("/api/orders/$o3/social") $f.token).data
Show 'never 方标签对他人隐藏' ($s3.partnerTags.Count -eq 0) ("partnerTags=" + $s3.partnerTags.Count)

$upd = Post '/api/auth/profile' @{ tags = @('动漫', '摄影'); tagVisibility = 'always' } $e.token
Show '改可见性生效' ($upd.code -eq 0 -and $upd.data.tagVisibility -eq 'always') ("visibility=" + $upd.data.tagVisibility)

$s3b = (Get2 ("/api/orders/$o3/social") $f.token).data
Show 'always 后标签可见' ($s3b.partnerTags -contains '动漫') ("partnerTags=" + ($s3b.partnerTags -join ','))

# 下单方按单关闭标签展示
$g = NewUser ("庚$stamp") '男' '3栋' '211' @('跑步') 'always'
$h = NewUser ("辛$stamp") '男' '3栋' '212' @('跑步') 'always'
$o4 = NewCompletedOrder $g $h '自选快餐' $false
$s4 = (Get2 ("/api/orders/$o4/social") $h.token).data
Show '按单关闭后下单方标签隐藏' ($s4.partnerTags.Count -eq 0) ("partnerTags=" + $s4.partnerTags.Count)

# 未完成订单不进入破冰
$mid = (Post '/api/orders' @{ stallId = 1; items = '螺蛳粉'; estPrice = 13 } $g.token).data.id
$notDone = Post ("/api/orders/$mid/thanks") @{ type = '感谢' } $h.token
Show '未完成单不能感谢(非 0)' ($notDone.code -ne 0) ("code=" + $notDone.code + " msg=" + $notDone.msg)

Write-Output ''
if ($fail -eq 0) { Write-Output 'ALL PASSED' } else { Write-Output ("FAILED: " + $fail); exit 1 }
