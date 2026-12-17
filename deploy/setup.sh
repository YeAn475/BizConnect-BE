#!/usr/bin/env bash
# ============================================================
# 배포 폴더 준비 (처음 한 번, 설정 파일이 바뀌었을 때 다시 실행)
#   bash ~/bizconnect/repo/BizConnect-BE/deploy/setup.sh
#
# 만드는 구조:
#   ~/bizconnect/
#   ├── repo/                       소스 (git clone, 이미지 빌드용)
#   ├── docker/                     실행 관련
#   │   ├── docker-compose.yml
#   │   ├── .env
#   │   ├── mariadb/{conf.d, init, data}
#   │   └── redis/{redis.conf, data}
#   └── logs/                       로그
#       ├── back/     app.log, error.log
#       ├── front/    access.log, error.log
#       ├── mariadb/  error.log, slow.log
#       └── redis/    redis.log
# ============================================================
set -euo pipefail

BIZ_HOME="${BIZ_HOME:-$HOME/bizconnect}"
DOCKER_DIR="$BIZ_HOME/docker"
LOG_DIR="$BIZ_HOME/logs"
DEPLOY_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BE_REPO="$(cd "$DEPLOY_DIR/.." && pwd)"
DDL_FILE="$BE_REPO/src/main/java/com/springboot/bizconnect/DDL.txt"

echo "배포 루트: $BIZ_HOME"

mkdir -p "$DOCKER_DIR"/mariadb/{conf.d,init,data} \
         "$DOCKER_DIR"/redis/data \
         "$LOG_DIR"/{back,front,mariadb,redis}

cp "$DEPLOY_DIR/docker-compose.yml"            "$DOCKER_DIR/docker-compose.yml"
cp "$DEPLOY_DIR/mariadb/conf.d/bizconnect.cnf" "$DOCKER_DIR/mariadb/conf.d/bizconnect.cnf"
cp "$DDL_FILE"                                 "$DOCKER_DIR/mariadb/init/01-ddl.sql"
cp "$DEPLOY_DIR/redis/redis.conf"              "$DOCKER_DIR/redis/redis.conf"

if [ ! -f "$DOCKER_DIR/.env" ]; then
  cp "$DEPLOY_DIR/.env.example" "$DOCKER_DIR/.env"
  sed -i "s#^BIZ_HOME=.*#BIZ_HOME=$BIZ_HOME#" "$DOCKER_DIR/.env"
  chmod 600 "$DOCKER_DIR/.env"
  echo ">> $DOCKER_DIR/.env 를 만들었습니다. 비밀값을 채운 뒤 docker compose up 하세요."
else
  echo ">> 기존 .env 는 그대로 둡니다."
fi

# 컨테이너 사용자에 맞춰 폴더 소유자 지정
#   mariadb, redis 컨테이너 = uid 999 / backend = uid 1000(dgh06) / nginx = root
sudo chown -R 999:999 "$LOG_DIR"/mariadb "$LOG_DIR"/redis "$DOCKER_DIR"/redis/data
chown -R "$(id -u)":"$(id -g)" "$LOG_DIR"/back "$LOG_DIR"/front

if [ -n "$(ls -A "$DOCKER_DIR/mariadb/data" 2>/dev/null)" ]; then
  echo ">> docker/mariadb/data 에 기존 DB 가 있어서 DDL 은 실행되지 않습니다. (처음부터 다시 하려면 data 를 비우세요)"
fi

echo "완료."
