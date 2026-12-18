# BizConnect 배포 (Docker Compose)

서버: Ubuntu (WSL2) + Docker. MobaXterm 으로 SSH 접속해서 진행합니다.

## 구성

```
~/bizconnect/
├── repo/                         소스 (git clone, 이미지 빌드용)
│   ├── BizConnect-BE/
│   └── BizConnect-FE/
├── docker/                       실행 관련
│   ├── docker-compose.yml        ← deploy/docker-compose.yml 복사본
│   ├── .env                      ← 운영 비밀값 (git 에 올리지 않음)
│   ├── mariadb/{conf.d/, init/01-ddl.sql, data/}
│   └── redis/{redis.conf, data/}
└── logs/                         로그
    ├── back/     app.log, error.log (날짜별로 나뉘고 30일 보관)
    ├── front/    access.log, error.log (Nginx)
    ├── mariadb/  error.log, slow.log
    └── redis/    redis.log
```

| 컨테이너 | 이미지 | 외부 포트 |
|---|---|---|
| bizconnect-frontend | bizconnect-fe (Nginx) | 80 |
| bizconnect-backend | bizconnect-be (Spring Boot, 내장 Tomcat) | 없음 (Nginx 가 /api, /ws 전달) |
| bizconnect-mariadb | mariadb:11.8 | 127.0.0.1:13306 (서버 안에서만) |
| bizconnect-redis | redis:7.4-alpine | 없음 |

## 처음 배포

```bash
# 1. 소스 받기
mkdir -p ~/bizconnect/repo && cd ~/bizconnect/repo
git clone https://github.com/YeAn475/BizConnect-BE.git
git clone https://github.com/YeAn475/BizConnect-FE.git

# 2. 배포 폴더 만들기 (docker/, logs/ 생성 + 설정 파일, DDL 복사)
bash ~/bizconnect/repo/BizConnect-BE/deploy/setup.sh

# 3. 비밀값 채우기
openssl rand -base64 48        # JWT_SECRET 에 넣을 값
nano ~/bizconnect/docker/.env

# 4. 이미지 빌드
docker build -t bizconnect-be:latest ~/bizconnect/repo/BizConnect-BE
docker build -t bizconnect-fe:latest ~/bizconnect/repo/BizConnect-FE

# 5. 실행
cd ~/bizconnect/docker
docker compose up -d
docker compose ps              # 4개 모두 Up, mariadb/redis 는 (healthy)
```

브라우저에서 `http://<서버IP>` 로 접속합니다.
처음 실행할 때 MariaDB 가 DDL 을 실행하므로 backend 가 뜨기까지 20~30초 걸립니다.

## 외부 접속 주소 (Cloudflare Tunnel)

공유기 포트포워딩 없이 `tunnel` 컨테이너가 HTTPS 주소를 만들어 줍니다.

```bash
docker logs bizconnect-tunnel 2>&1 | grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' | tail -1
```

임시 주소는 tunnel 컨테이너가 재시작될 때마다 바뀝니다.
도메인을 연결하면 `.env` 에 `CLOUDFLARE_TUNNEL_TOKEN=토큰`, `CLOUDFLARE_TUNNEL_ARGS=run` 을 넣고
`docker compose up -d tunnel` 하면 고정 주소로 바뀝니다.

## 자동 배포 (Jenkins)

`main` 에 push 하면 Jenkins 가 2분 안에 감지해서 이미지 빌드 → 컨테이너 교체 → 기동 확인까지 합니다.
(GitHub 가 서버로 접속할 수 없는 네트워크라 webhook 대신 2분마다 확인)

```bash
# Jenkins 실행 (처음 한 번)
cd ~/bizconnect/docker/jenkins && docker compose up -d --build
cat ~/bizconnect/docker/jenkins/home/secrets/initialAdminPassword   # 첫 로그인 비밀번호
```

1. 서버 PC 브라우저에서 `http://localhost:9090` → 위 비밀번호 입력 → 추천 플러그인 설치 → 관리자 계정 생성
2. Jenkins 관리 → Credentials → GitHub 아이디 + 토큰(Contents: Read-only) 등록
3. 새 Item → Pipeline → 이름 `bizconnect-backend`
   - Pipeline script from SCM → Git → `https://github.com/YeAn475/BizConnect-BE.git`, Credentials 선택, 브랜치 `*/main`
   - 저장 후 **지금 빌드** 한 번 실행 (이후부터 2분마다 자동 확인)
4. 같은 방법으로 `bizconnect-frontend` (`BizConnect-FE.git`)

Jenkins 로그: `~/bizconnect/logs/jenkins/jenkins.log`, 빌드별 로그는 Jenkins 화면에서 확인.
이전 버전으로 되돌리기: `docker tag bizconnect-be:<빌드번호> bizconnect-be:latest && docker compose up -d --no-deps --force-recreate backend`

## 코드가 바뀌었을 때 (수동 배포)

```bash
cd ~/bizconnect/repo/BizConnect-BE && git pull
docker build -t bizconnect-be:latest .
cd ~/bizconnect/docker && docker compose up -d backend

cd ~/bizconnect/repo/BizConnect-FE && git pull
docker build -t bizconnect-fe:latest .
cd ~/bizconnect/docker && docker compose up -d frontend
```

설정 파일(docker-compose.yml, redis.conf, DB 설정)이 바뀌었으면 `setup.sh` 를 다시 실행한 뒤 `docker compose up -d`.
(`.env` 와 DB 데이터는 덮어쓰지 않습니다.)

## 로그 보기

```bash
tail -f ~/bizconnect/logs/back/app.log
tail -f ~/bizconnect/logs/back/error.log
tail -f ~/bizconnect/logs/front/access.log
sudo tail -f ~/bizconnect/logs/redis/redis.log      # redis/mariadb 로그는 컨테이너 사용자(uid 999) 소유라 sudo 필요
sudo tail -f ~/bizconnect/logs/mariadb/error.log
cd ~/bizconnect/docker && docker compose logs -f backend   # 콘솔 로그 (최근 30MB 만 보관)
```

## 자주 쓰는 명령

```bash
cd ~/bizconnect/docker
docker compose ps                     # 상태
docker compose restart backend        # 재시작
docker compose down                   # 전체 중지 (데이터, 로그는 남음)
docker exec -it bizconnect-mariadb mariadb -u root -p bizconnect   # DB 접속
```

## DB 를 처음부터 다시 만들기 (데이터 전부 삭제)

```bash
cd ~/bizconnect/docker && docker compose down
sudo rm -rf ~/bizconnect/docker/mariadb/data/*
bash ~/bizconnect/repo/BizConnect-BE/deploy/setup.sh   # 최신 DDL 복사
docker compose up -d
```

## 주의

- DDL 은 `docker/mariadb/data` 가 비어 있을 때 한 번만 실행됩니다. 이후 DDL 변경은 직접 ALTER 해야 합니다.
- 최초 운영관리자 `admin` 의 비밀번호는 DDL 에 들어 있는 값입니다. 배포 직후 로그인해서 바로 변경하세요.
- `.env` 는 `chmod 600` 상태로 두고, 내용을 git 이나 메신저에 올리지 마세요.
