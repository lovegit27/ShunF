#!/usr/bin/env bash
# ============================================================
# 顺路带个饭 · P0 自动化验收脚本
# 依赖：curl、jq、mysql（root/1234，库 shunlu）
# 用法：bash scripts/acceptance.sh
# 说明：所有测试账号昵称带时间戳，结束后自动清理。
# ============================================================
set -u

BASE="${BASE:-http://localhost:8080}"
DB="${DB:-mysql -uroot -p1234 -N shunlu}"
SUFFIX="$(date +%H%M%S)"
PASS=0
FAIL=0
declare -a FAILED

pass() { PASS=$((PASS + 1)); printf '  \033[32mPASS\033[0m %s\n' "$1"; }
fail() {
  FAIL=$((FAIL + 1)); FAILED+=("$1")
  printf '  \033[31mFAIL\033[0m %s\n' "$1"
  [ -n "${2:-}" ] && printf '        预期: %s\n        实际: %s\n' "$2" "$3"
}
expect() { # name expected actual
  if [ "$2" = "$3" ]; then pass "$1"; else fail "$1" "$2" "$3"; fi
}

api() { # method path token [body]
  local method="$1" path="$2" token="$3" body="${4:-}"
  if [ -n "$body" ]; then
    curl -s -X "$method" "$BASE$path" -H 'Content-Type: application/json' \
      ${token:+-H "Authorization: Bearer $token"} -d "$body"
  else
    curl -s -X "$method" "$BASE$path" \
      ${token:+-H "Authorization: Bearer $token"}
  fi
}
jget() { printf '%s' "$1" | jq -r "$2"; }
b64url() { # JWT base64url -> text
  local s="$1"
  s="${s//-/+}"
  s="${s//_//}"
  case $((${#s} % 4)) in
    2) s="$s==" ;;
    3) s="$s=" ;;
  esac
  printf '%s' "$s" | base64 -d 2>/dev/null
}

register() { # nickname gender building room tagsjson visibility
  jq -nc --arg n "$1" --arg g "$2" --arg b "$3" --arg r "$4" \
    --argjson tags "$5" --arg v "$6" \
    '{nickname:$n,password:"pass1234",gender:$g,building:$b,room:$r,tags:$tags,tagVisibility:$v}' |
    api POST /api/auth/register '' "$(cat)"
}

echo "== 注册与身份校验 =="
N_A="验收A$SUFFIX"; N_B="验收B$SUFFIX"; N_C="验收C$SUFFIX"; N_D="验收D$SUFFIX"
RA=$(register "$N_A" 男 3栋 512 '["王者荣耀","健身"]' after)
RB=$(register "$N_B" 男 3栋 608 '["王者荣耀","原神"]' after)
RC=$(register "$N_C" 女 7栋 701 '["追剧"]' after)
RD=$(register "$N_D" 男 4栋 401 '[]' after)
expect "男 3栋 注册" 0 "$(jget "$RA" .code)"
expect "男 3栋(第二人) 注册" 0 "$(jget "$RB" .code)"
expect "女 7栋 注册" 0 "$(jget "$RC" .code)"
expect "男 4栋 注册" 0 "$(jget "$RD" .code)"

TA=$(jget "$RA" .data.token); UA=$(jget "$RA" .data.user.id)
TB=$(jget "$RB" .data.token); UB=$(jget "$RB" .data.user.id)
TC=$(jget "$RC" .data.token); UC=$(jget "$RC" .data.user.id)
TD=$(jget "$RD" .data.token); UD=$(jget "$RD" .data.user.id)

BAD=$(register "验收坏楼$SUFFIX" 男 7栋 101 '[]' after)
expect "男选女生楼栋被拒" 400 "$(jget "$BAD" .code)"
BAD=$(register "验收多标签$SUFFIX" 男 3栋 101 '["a","b","c","d","e","f"]' after)
expect "标签超过 5 个被拒" 400 "$(jget "$BAD" .code)"
BAD=$(register "$N_A" 男 3栋 101 '[]' after)
expect "昵称重复被拒" 409 "$(jget "$BAD" .code)"

echo "== 认证：BCrypt 密码 + JWT =="
HASH_A=$($DB -e "SELECT password FROM users WHERE id=$UA" 2>/dev/null | tr -d '\r')
case "$HASH_A" in
  \$2a\$*|\$2b\$*|\$2y\$*) pass "注册密码以 BCrypt 存储" ;;
  *) fail "注册密码以 BCrypt 存储" "\$2a\$..." "$HASH_A" ;;
esac
expect "JWT 为三段式" 2 "$(printf '%s' "$TA" | awk -F. '{print NF-1}')"
JWT_HEADER=$(b64url "$(printf '%s' "$TA" | cut -d. -f1)")
expect "JWT alg=HS256" HS256 "$(jget "$JWT_HEADER" .alg)"
JWT_PAYLOAD=$(b64url "$(printf '%s' "$TA" | cut -d. -f2)")
expect "JWT sub=用户ID" "$UA" "$(jget "$JWT_PAYLOAD" .sub)"
expect "JWT issuer=shunlu" shunlu "$(jget "$JWT_PAYLOAD" .iss)"
expect "JWT 过期时间晚于签发" true \
  "$(printf '%s' "$JWT_PAYLOAD" | jq '.exp > .iat')"
expect "JWT 可访问受保护接口" 0 "$(api GET /api/auth/me "$TA" | jq .code)"
expect "篡改 JWT 被拒" 401 "$(api GET /api/auth/me "${TA}x" | jq .code)"
expect "旧格式 token 被拒" 401 "$(api GET /api/auth/me "YWJj.def" | jq .code)"
expect "错误密码被拒" 401 "$(curl -s -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"nickname\":\"$N_A\",\"password\":\"wrong\"}" | jq .code)"
LOGIN_A=$(curl -s -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"nickname\":\"$N_A\",\"password\":\"pass1234\"}")
expect "正确密码登录" 0 "$(jget "$LOGIN_A" .code)"
expect "登录 token 可用" 0 "$(api GET /api/auth/me "$(jget "$LOGIN_A" .data.token)" | jq .code)"

# 历史 SHA-256 密码登录后无感升级 BCrypt
LEGACY_NAME="验收旧密$SUFFIX"
LEGACY_HASH=$(printf 'shunlu::legacy123' | sha256sum | cut -d' ' -f1)
$DB -e "INSERT INTO users (nickname,password,gender,building,room,tags,tag_visibility,created_at)
VALUES ('$LEGACY_NAME','$LEGACY_HASH','男','3栋','999','[]','after',NOW())" 2>/dev/null
UL=$($DB -e "SELECT id FROM users WHERE nickname='$LEGACY_NAME'" 2>/dev/null | tr -d '\r')
LG=$(curl -s -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"nickname\":\"$LEGACY_NAME\",\"password\":\"legacy123\"}")
expect "旧 SHA-256 密码仍可登录" 0 "$(jget "$LG" .code)"
LEGACY_AFTER=$($DB -e "SELECT password FROM users WHERE id=$UL" 2>/dev/null | tr -d '\r')
case "$LEGACY_AFTER" in
  \$2a\$*|\$2b\$*|\$2y\$*) pass "登录后自动升级为 BCrypt" ;;
  *) fail "登录后自动升级为 BCrypt" "\$2a\$..." "$LEGACY_AFTER" ;;
esac
expect "升级后再次登录" 0 "$(curl -s -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"nickname\":\"$LEGACY_NAME\",\"password\":\"legacy123\"}" | jq .code)"

echo "== 发单 / 同性 / 相邻楼栋 =="
O1=$(jq -nc '{stallId:1,items:"验收麻辣香锅",estPrice:18,tip:2,room:"512",expectTime:"12:00",remark:"不要香菜",showTagsAfter:true}' |
  api POST /api/orders "$TA" "$(cat)")
O1ID=$(jget "$O1" .data.id)
expect "A 发单" 0 "$(jget "$O1" .code)"
expect "订单固化性别" 男 "$(jget "$O1" .data.gender)"

LIST_C=$(api GET "/api/orders/nearby?expand=true" "$TC")
expect "C(女) 公告板看不到男生单" 0 "$(printf '%s' "$LIST_C" | jq --argjson id "$O1ID" '[.data.items[] | select(.id==$id)] | length')"
LIST_D0=$(api GET "/api/orders/nearby?expand=false" "$TD")
expect "D 未扩楼栋看不到 3栋单" 0 "$(printf '%s' "$LIST_D0" | jq --argjson id "$O1ID" '[.data.items[] | select(.id==$id)] | length')"
LIST_D1=$(api GET "/api/orders/nearby?expand=true" "$TD")
expect "D 扩相邻楼栋看到 3栋单" 1 "$(printf '%s' "$LIST_D1" | jq --argjson id "$O1ID" '[.data.items[] | select(.id==$id)] | length')"

DET_C=$(api GET "/api/orders/$O1ID" "$TC")
expect "异性不可看订单详情" 403 "$(jget "$DET_C" .code)"
DET_D=$(api GET "/api/orders/$O1ID" "$TD")
expect "非参与者只露楼层" 5楼 "$(jget "$DET_D" .data.room)"
DET_A=$(api GET "/api/orders/$O1ID" "$TA")
expect "下单方看到完整宿舍号" 512 "$(jget "$DET_A" .data.room)"

echo "== 接单：自接/先到先得/隐私 =="
SELF=$(api POST "/api/orders/$O1ID/accept" "$TA")
expect "不能接自己的单" 400 "$(jget "$SELF" .code)"
ACC_B=$(api POST "/api/orders/$O1ID/accept" "$TB")
expect "B 接单成功" 已接单 "$(jget "$ACC_B" .data.status)"
ACC_D=$(api POST "/api/orders/$O1ID/accept" "$TD")
expect "第二人接单冲突" 409 "$(jget "$ACC_D" .code)"
DET_D2=$(api GET "/api/orders/$O1ID" "$TD")
expect "接单后非参与者仍只露楼层" 5楼 "$(jget "$DET_D2" .data.room)"
DET_B=$(api GET "/api/orders/$O1ID" "$TB")
expect "接单方看到完整宿舍号" 512 "$(jget "$DET_B" .data.room)"

echo "== 送达与确认 =="
DLV=$(api POST "/api/orders/$O1ID/deliver" "$TB")
expect "B 标记送达" 已送达 "$(jget "$DLV" .data.status)"
NEG=$(api POST "/api/orders/$O1ID/confirm" "$TA" '{"actualPrice":-1}')
expect "实付饭钱为负被拒" 400 "$(jget "$NEG" .code)"
CONF=$(api POST "/api/orders/$O1ID/confirm" "$TA" '{"actualPrice":17.50}')
expect "A 确认收货" 已完成 "$(jget "$CONF" .data.status)"
expect "实付饭钱落库" true "$(printf '%s' "$CONF" | jq '.data.actualPrice == 17.5')"
MINE_A=$(api GET /api/orders/mine "$TA")
expect "我的单（发布的）含已完成订单" 已完成 \
  "$(printf '%s' "$MINE_A" | jq -r --argjson id "$O1ID" '.data.items[] | select(.id==$id) | .status')"
expect "我的单（发布的）记录实付" true \
  "$(printf '%s' "$MINE_A" | jq --argjson id "$O1ID" '[.data.items[] | select(.id==$id) | .actualPrice == 17.5] | first')"
MINE_B=$(api GET /api/orders/mine "$TB")
expect "我的单（接单的）含已完成订单" 已完成 \
  "$(printf '%s' "$MINE_B" | jq -r --argjson id "$O1ID" '.data.items[] | select(.id==$id) | .status')"

echo "== 标签可见性（完成后展示） =="
SOC_A=$(api GET "/api/orders/$O1ID/social" "$TA")
expect "A 可见对方标签" 2 "$(jget "$SOC_A" .data.partnerTags | jq 'length')"
expect "共同爱好命中" 王者荣耀 "$(jget "$SOC_A" .data.sharedTags[0] -r)"
expect "A 自己的标签可见" 2 "$(jget "$SOC_A" .data.myTags | jq 'length')"

echo "== 邀约 → 过期 → 结缘 / 婉拒 =="
INV=$(api POST /api/invites "$TA" "$(jq -nc --argjson oid "$O1ID" '{orderId:$oid,type:"开黑",message:"一起开黑？"}')")
IID=$(jget "$INV" .data.id)
expect "A 发起邀约" 待回应 "$(jget "$INV" .data.status)"
MSG_B=$(api GET /api/messages/mine "$TB")
expect "B 收到待回应邀约" 1 "$(jget "$MSG_B" .data.pendingCount)"

# 7 天未回应 → 已过期（惰性扫描：读取消息即触发）
$DB -e "UPDATE invites SET created_at = NOW() - INTERVAL 8 DAY WHERE id=$IID" 2>/dev/null
MSG_B2=$(api GET /api/messages/mine "$TB")
expect "过期邀约不再待回应" 0 "$(jget "$MSG_B2" .data.pendingCount)"
SENT_A=$(api GET /api/invites/mine "$TA")
expect "邀约状态为已过期" 已过期 \
  "$(printf '%s' "$SENT_A" | jq -r --argjson id "$IID" '.data.sent.items[] | select(.id==$id) | .status')"
ACC_EXPIRED=$(api POST "/api/invites/$IID/accept" "$TB")
expect "过期邀约不能接受" 400 "$(jget "$ACC_EXPIRED" .code)"

# 过期后可以重新发起
INV_NEW=$(api POST /api/invites "$TA" "$(jq -nc --argjson oid "$O1ID" '{orderId:$oid,type:"开黑",message:"再约一次？"}')")
IID2=$(jget "$INV_NEW" .data.id)
expect "过期后可重新发起" 待回应 "$(jget "$INV_NEW" .data.status)"
ACC_INV=$(api POST "/api/invites/$IID2/accept" "$TB")
expect "B 接受邀约" 已接受 "$(jget "$ACC_INV" .data.status)"
FR_A=$(api GET /api/friends/mine "$TA")
expect "A 好友数 = 1" 1 "$(jget "$FR_A" .data.count)"
expect "结缘来源含档口" true "$(printf '%s' "$FR_A" | jq --argjson id "$UB" '[.data.friends[] | select(.partnerId==$id) | .stallName | contains("麻辣香锅")] | first')"
MSG_B3=$(api GET /api/messages/mine "$TB")
expect "接收方保留已处理邀约记录" 2 \
  "$(printf '%s' "$MSG_B3" | jq '[.data.invitesReceived.items[] | select(.status != "待回应")] | length')"
INV2=$(api POST /api/invites "$TA" "$(jq -nc --argjson oid "$O1ID" '{orderId:$oid,type:"约饭"}')")
expect "已是好友不能再邀约" 409 "$(jget "$INV2" .code)"

# 婉拒后不得追问（A–D 另一单）
OD=$(api POST /api/orders "$TA" "$(jq -nc '{stallId:3,items:"邀约婉拒验收",estPrice:12,room:"512",expectTime:"12:20"}')")
ODID=$(jget "$OD" .data.id)
api POST "/api/orders/$ODID/accept" "$TD" >/dev/null
api POST "/api/orders/$ODID/deliver" "$TD" >/dev/null
api POST "/api/orders/$ODID/confirm" "$TA" '{"actualPrice":12}' >/dev/null
DINV=$(api POST /api/invites "$TA" "$(jq -nc --argjson oid "$ODID" '{orderId:$oid,type:"自习",message:"一起自习？"}')")
DINV_ID=$(jget "$DINV" .data.id)
DECL=$(api POST "/api/invites/$DINV_ID/decline" "$TD")
expect "D 婉拒邀约" 已婉拒 "$(jget "$DECL" .data.status)"
REINV=$(api POST /api/invites "$TA" "$(jq -nc --argjson oid "$ODID" '{orderId:$oid,type:"自习"}')")
expect "婉拒后禁止继续追问" 409 "$(jget "$REINV" .code)"

echo "== 感谢/点赞：一人一次、互点不重复结缘 =="
TH1=$(api POST "/api/orders/$O1ID/thanks" "$TA" '{"type":"感谢","message":"谢谢啦"}')
expect "A 表达感谢" 感谢 "$(jget "$TH1" .data.type)"
TH2=$(api POST "/api/orders/$O1ID/thanks" "$TB" '{"type":"点赞"}')
expect "B 回点赞" 点赞 "$(jget "$TH2" .data.type)"
TH3=$(api POST "/api/orders/$O1ID/thanks" "$TA" '{"type":"请喝奶茶"}')
expect "同一人重复感谢被拒" 409 "$(jget "$TH3" .code)"
MSG_B=$(api GET /api/messages/mine "$TB")
expect "B 收到感谢" 1 "$(jget "$MSG_B" .data.thanksReceived.items | jq 'length')"
expect "互点不重复加好友" 1 "$(jget "$MSG_B" .data.friendCount)"

echo "== 通知持久化与未读 =="
NA=$(api GET "/api/notifications/mine?limit=100" "$TA")
expect "A 通知历史非空" true "$(printf '%s' "$NA" | jq '.data.notifications | length > 0')"
expect "A 有未读通知" true "$(printf '%s' "$NA" | jq '.data.unreadCount > 0')"
expect "A 含接单通知" true \
  "$(printf '%s' "$NA" | jq '[.data.notifications[] | select(.type=="order.accepted")] | length > 0')"
expect "通知 payload 已解析出 orderId" true \
  "$(printf '%s' "$NA" | jq '[.data.notifications[] | select(.data.orderId != null)] | length > 0')"
UC_A=$(api GET /api/notifications/unread-count "$TA")
expect "未读计数接口与列表一致" true \
  "$(printf '%s' "$NA" | jq --argjson c "$(jget "$UC_A" .data.count)" '.data.unreadCount == $c')"
NID=$(printf '%s' "$NA" | jq -r '[.data.notifications[] | select(.readAt == null)][0].id')
READ1=$(api POST /api/notifications/read "$TA" "{\"ids\":[$NID]}")
expect "单条标记已读" 1 "$(jget "$READ1" .data.updated)"
UC2=$(api GET /api/notifications/unread-count "$TA")
expect "单条已读后未读减一" true \
  "$(printf '%s' "$NA" | jq --argjson c "$(jget "$UC2" .data.count)" '.data.unreadCount == $c + 1')"
READALL=$(api POST /api/notifications/read "$TA" '{"all":true}')
expect "全部标记已读" true "$(printf '%s' "$READALL" | jq '.data.updated >= 1')"
UC3=$(api GET /api/notifications/unread-count "$TA")
expect "全部已读后未读归零" 0 "$(jget "$UC3" .data.count)"
READAGAIN=$(api POST /api/notifications/read "$TA" '{"all":true}')
expect "重复全部已读无副作用" 0 "$(jget "$READAGAIN" .data.updated)"
NB=$(api GET "/api/notifications/mine?limit=100" "$TB")
expect "离线用户通知已持久化" true \
  "$(printf '%s' "$NB" | jq '[.data.notifications[] | select(.type=="invite.new" or .type=="thanks.new")] | length >= 2')"

echo "== 举报 =="
REP=$(api POST /api/reports "$TA" "$(jq -nc --argjson oid "$O1ID" '{orderId:$oid,reason:"骚扰",detail:"验收"}')")
expect "A 举报 B" 0 "$(jget "$REP" .code)"
REP2=$(api POST /api/reports "$TA" "$(jq -nc --argjson oid "$O1ID" '{orderId:$oid,reason:"爽约"}')")
expect "同一单重复举报被拒" 409 "$(jget "$REP2" .code)"
expect "举报记录可查" 1 "$(api GET /api/reports/mine "$TA" | jq '.data | length')"

echo "== 拉黑：双向不可见/不可接单 =="
BLK=$(api POST "/api/blocks/$UB" "$TA")
expect "A 拉黑 B" 0 "$(jget "$BLK" .code)"
expect "拉黑名单可查" 1 "$(api GET /api/blocks/mine "$TA" | jq '.data | length')"
O3=$(jq -nc '{stallId:2,items:"验收黄焖鸡",estPrice:16,room:"608",expectTime:"12:30"}' | api POST /api/orders "$TB" "$(cat)")
O3ID=$(jget "$O3" .data.id)
LIST_A=$(api GET "/api/orders/nearby?expand=true" "$TA")
expect "拉黑后看不到对方新单" 0 "$(printf '%s' "$LIST_A" | jq --argjson id "$O3ID" '[.data.items[] | select(.id==$id)] | length')"
O2=$(jq -nc '{stallId:3,items:"验收螺蛳粉",estPrice:13,room:"512",expectTime:"12:10"}' | api POST /api/orders "$TA" "$(cat)")
O2ID=$(jget "$O2" .data.id)
ACC_BLK=$(api POST "/api/orders/$O2ID/accept" "$TB")
expect "拉黑后不能接对方单" 403 "$(jget "$ACC_BLK" .code)"
UNB=$(api DELETE "/api/blocks/$UB" "$TA")
expect "解除拉黑" 0 "$(jget "$UNB" .code)"
LIST_A=$(api GET "/api/orders/nearby?expand=true" "$TA")
expect "解除后重新可见" 1 "$(printf '%s' "$LIST_A" | jq --argjson id "$O3ID" '[.data.items[] | select(.id==$id)] | length')"

echo "== 爽约记录与限制 =="
for i in 1 2 3; do
  O=$(jq -nc --arg i "$i" '{stallId:1,items:("验收爽约" + $i),estPrice:10,room:"512",expectTime:"12:40"}' | api POST /api/orders "$TA" "$(cat)")
  OID=$(jget "$O" .data.id)
  api POST "/api/orders/$OID/accept" "$TD" >/dev/null
  C=$(api POST "/api/orders/$OID/cancel" "$TA" '{"reason":"验收取消"}')
  expect "A 第 $i 次接单后取消" 已取消 "$(jget "$C" .data.status)"
done
NS=$(api GET /api/no-shows/mine "$TA")
expect "爽约记录 = 3" 3 "$(jget "$NS" .data | jq 'length')"
expect "内部取消原因已记录" 验收取消 "$($DB -e "SELECT cancel_reason FROM orders WHERE id=$OID" 2>/dev/null | tr -d '\r')"
RESTRICT=$(jq -nc '{stallId:1,items:"验收受限",estPrice:10,room:"512"}' | api POST /api/orders "$TA" "$(cat)")
expect "爽约 3 次限制发单" 403 "$(jget "$RESTRICT" .code)"
ACC_D2=$(api POST "/api/orders/$O3ID/accept" "$TA")
expect "受限后不能接单" 403 "$(jget "$ACC_D2" .code)"
OK_D=$(jq -nc '{stallId:1,items:"验收正常",estPrice:10,room:"401"}' | api POST /api/orders "$TD" "$(cat)")
expect "他人不受影响" 0 "$(jget "$OK_D" .code)"

echo "== 60 分钟无人接单自动下架 =="
OE=$(jq -nc '{stallId:4,items:"验收超时",estPrice:12,room:"401",expectTime:"12:50"}' | api POST /api/orders "$TD" "$(cat)")
OEID=$(jget "$OE" .data.id)
$DB -e "UPDATE orders SET created_at = NOW() - INTERVAL 61 MINUTE WHERE id=$OEID" 2>/dev/null
LIST_B=$(api GET "/api/orders/nearby?expand=true" "$TB")
expect "过期的单不再进公告板" 0 "$(printf '%s' "$LIST_B" | jq --argjson id "$OEID" '[.data.items[] | select(.id==$id)] | length')"
printf '  等待定时任务扫描（最多 75s）...\n'
STATUS=""
for _ in $(seq 1 15); do
  STATUS=$(api GET "/api/orders/$OEID" "$TB" | jq -r '.data.status')
  [ "$STATUS" = "已下架" ] && break
  sleep 5
done
expect "定时任务标记已下架" 已下架 "$STATUS"

echo
printf '== 结果：%d passed, %d failed ==\n' "$PASS" "$FAIL"
if [ "$FAIL" -ne 0 ]; then
  printf '失败项：\n'; printf ' - %s\n' "${FAILED[@]}"
fi

echo "== 清理测试数据 =="
IDS="$UA,$UB,$UC,$UD,$UL"
$DB -e "
DELETE FROM thanks WHERE from_id IN ($IDS) OR to_id IN ($IDS);
DELETE FROM invites WHERE from_id IN ($IDS) OR to_id IN ($IDS);
DELETE FROM friendships WHERE user_a IN ($IDS) OR user_b IN ($IDS);
DELETE FROM blocks WHERE user_id IN ($IDS) OR blocked_id IN ($IDS);
DELETE FROM reports WHERE from_id IN ($IDS) OR to_id IN ($IDS);
DELETE FROM no_shows WHERE user_id IN ($IDS);
DELETE FROM notifications WHERE user_id IN ($IDS);
DELETE FROM orders WHERE buyer_id IN ($IDS) OR runner_id IN ($IDS);
DELETE FROM users WHERE id IN ($IDS);
" 2>/dev/null
echo "已删除测试账号 $IDS"

[ "$FAIL" -eq 0 ]
