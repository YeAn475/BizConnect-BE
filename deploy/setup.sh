#!/usr/bin/env bash
# ============================================================
# 배포 폴더 준비 (처음 한 번, 설정 파일이 바뀌었을 때 다시 실행)
#   bash ~/bizconnect/repo/BizConnect-BE/deploy/setup.sh
#
# 만드는 구조:
#   ~/bizconnect/
#   ├── docker-compose.yml, .env
#   ├── back/logs
#   ├── front/logs
#   ├── redis/{redis.conf, data, logs}
#   └── mariadb/{conf.d, init, data, logs}
# ============================================================
set -euo pipefail

BIZ_HOME="${BIZ_HOME:-$HOME/bizconnect}"
DEPLOY_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BE_REPO="$(cd "$DEPLOY_DIR/.." && pwd)"
DDL_FILE="$BE_REPO/src/main/java/com/springboot/bizconnect/DDL.txt"

echo "배포 루트: $BIZ_HOME"

mkdir -p "$BIZ_HOME"/back/logs \
         "$BIZ_HOME"/front/logs \
         "$BIZ_HOME"/redis/{data,logs} \
         "$BIZ_HOME"/mariadb/{data,logs,init,conf.d}

cp "$DEPLOY_DIR/docker-compose.yml"            "$BIZ_HOME/docker-compose.yml"
cp "$DEPLOY_DIR/redis/redis.conf"              "$BIZ_HOME/redis/redis.conf"
cp "$DEPLOY_DIR/mariadb/conf.d/bizconnect.cnf" "$BIZ_HOME/mariadb/conf.d/bizconnect.cnf"
cp "$DDL_FILE"                                 "$BIZ_HOME/mariadb/init/01-ddl.sql"

if [ ! -f "$BIZ_HOME/.env" ]; then
  cp "$DEPLOY_DIR/.env.example" "$BIZ_HOME/.env"
  sed -i "s#^BIZ_HOME=.*#BIZ_HOME=$BIZ_HOME#" "$BIZ_HOME/.env"
  chmod 600 "$BIZ_HOME/.env"
  echo ">> $BIZ_HOME/.env 를 만들었습니다. 비밀값을 채운 뒤 docker compose up 하세요."
else
  echo ">> 기존 .env 는 그대로 둡니다."
fi

# 컨테이너 사용자에 맞춰 폴더 소유자 지정
#   mariadb, redis 컨테이너 = uid 999 / backend = uid 1000(dgh06) / nginx = root
sudo chown -R 999:999 "$BIZ_HOME"/mariadb/logs "$BIZ_HOME"/redis/data "$BIZ_HOME"/redis/logs
chown -R "$(id -u)":"$(id -g)" "$BIZ_HOME"/back/logs "$BIZ_HOME"/front/logs

if [ -n "$(ls -A "$BIZ_HOME/mariadb/data" 2>/dev/null)" ]; then
  echo ">> mariadb/data 에 기존 DB 가 있어서 DDL 은 실행되지 않습니다. (처음부터 다시 하려면 data 를 비우세요)"
fi

echo "완료."
