#!/usr/bin/env bash
# ============================================================
# MySQL 备份：mysqldump 压缩 + 按天保留
# 用法：MYSQL_USER=root MYSQL_PASSWORD=*** [MYSQL_HOST=127.0.0.1] \
#       [MYSQL_DATABASE=shunlu] bash scripts/backup-mysql.sh [backup_dir]
# 建议每日 cron 执行；恢复示例见 README「部署」章节。
# ============================================================
set -euo pipefail

BACKUP_DIR="${1:-backups}"
KEEP_DAYS="${BACKUP_KEEP_DAYS:-14}"
DB_NAME="${MYSQL_DATABASE:-shunlu}"
DB_HOST="${MYSQL_HOST:-127.0.0.1}"
DB_PORT="${MYSQL_PORT:-3306}"
DB_USER="${MYSQL_USER:-root}"

mkdir -p "$BACKUP_DIR"
file="$BACKUP_DIR/shunlu-$(date +%Y%m%d-%H%M%S).sql.gz"

MYSQL_PWD="${MYSQL_PASSWORD:-}" mysqldump \
  --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
  --single-transaction --routines --triggers --databases "$DB_NAME" \
  | gzip > "$file"

find "$BACKUP_DIR" -type f -name 'shunlu-*.sql.gz' -mtime "+$KEEP_DAYS" -delete
echo "backup: $file"
