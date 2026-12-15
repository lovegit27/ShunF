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
  if [ -z "$value" ]; then bad "$name 未设置"; else ok "$name 已设置"; fi
}

check_set SHUNLU_TOKEN_SECRET
secret_len=${#SHUNLU_TOKEN_SECRET}
if [ "${SHUNLU_TOKEN_SECRET:-}" != "" ] && [ "$secret_len" -lt 32 ]; then
  bad "SHUNLU_TOKEN_SECRET 长度不足 32 字节（当前 $secret_len）"
else
  ok "SHUNLU_TOKEN_SECRET 长度 >= 32"
fi

for name in SHUNLU_WS_ORIGINS SHUNLU_CORS_ORIGINS; do
  val="${!name:-}"
  if [ -z "$val" ] || [ "$val" = "*" ] || printf '%s' "$val" | grep -qE '(^|,) *\* *($|,)'; then
    bad "$name 必须为明确域名白名单，不能为空或 *"
  elif ! printf '%s' "$val" | grep -q '^https://'; then
    bad "$name 应使用 https:// 域名"
  else
    ok "$name = $val"
  fi
done

check_set SPRING_DATASOURCE_URL
check_set SPRING_DATASOURCE_USERNAME
check_set SPRING_DATASOURCE_PASSWORD

api="${VITE_API_BASE:-}"
if [ -z "$api" ] || ! printf '%s' "$api" | grep -q '^https://'; then
  bad "VITE_API_BASE 必须为 https:// 地址（当前: ${api:-未设置}）"
else
  ok "VITE_API_BASE = $api"
fi

if [ "$FAIL" -ne 0 ]; then
  printf '生产配置检查失败：%d 项\n' "$FAIL"
  exit 1
fi
printf '生产配置检查通过\n'
