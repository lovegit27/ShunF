#!/usr/bin/env bash
# ============================================================
# 生产配置检查：在部署前验证必填环境变量与安全约束
# 用法：set -a; . ./.env; set +a; bash scripts/check-prod-env.sh
# ============================================================
set -u

FAIL=0
ok() { printf '  PASS %s\n' "$1"; }
bad() { printf '  FAIL %s\n' "$1"; FAIL=$((FAIL + 1)); }

check_set() {
  local name="$1" value="${!1:-}"
  if [ -z "$value" ] || [[ "$value" == replace-with-* ]]; then
    bad "$name 未设置或仍为示例值"
  else
    ok "$name 已设置"
  fi
}

check_set SHUNLU_TOKEN_SECRET
secret=${SHUNLU_TOKEN_SECRET:-}
secret_len=${#secret}
if [ "$secret_len" -lt 32 ]; then
  bad "SHUNLU_TOKEN_SECRET 长度不足 32 字节（当前 $secret_len）"
else
  ok "SHUNLU_TOKEN_SECRET 长度 >= 32"
fi

is_origin() {
  [[ "$1" =~ ^https://[A-Za-z0-9.-]+(:[0-9]+)?$ ]] &&
    [[ ! "$1" =~ (^https://|\.)example\.com(:[0-9]+)?$ ]]
}

for name in SHUNLU_WS_ORIGINS SHUNLU_CORS_ORIGINS; do
  val="${!name:-}"
  if [ -z "$val" ] || [ "$val" = "*" ] || printf '%s' "$val" | grep -qE '(^|,) *\* *($|,)'; then
    bad "$name 必须为明确域名白名单，不能为空或 *"
  else
    IFS=',' read -ra origins <<< "$val"
    for origin in "${origins[@]}"; do
      is_origin "$origin" && ok "$name 来源有效" || bad "$name 须逐项填写真实 HTTPS 来源，逗号间不加空格"
    done
  fi
done

if [[ "${1:-}" == "--compose" ]]; then
  # Compose 从 MYSQL_* 生成后端的数据源参数。
  check_set MYSQL_PASSWORD
  check_set MYSQL_ROOT_PASSWORD
else
  check_set SPRING_DATASOURCE_URL
  check_set SPRING_DATASOURCE_USERNAME
  check_set SPRING_DATASOURCE_PASSWORD
fi

api="${VITE_API_BASE:-}"
if ! is_origin "$api"; then
  bad "VITE_API_BASE 必须为真实 HTTPS 来源"
else
  ok "VITE_API_BASE = $api"
fi

if [ "$FAIL" -ne 0 ]; then
  printf '生产配置检查失败：%d 项\n' "$FAIL"
  exit 1
fi
printf '生产配置检查通过\n'
