# ============================================================
# Jenkins (서버의 Docker 를 그대로 사용해서 이미지 빌드 + docker compose 배포)
# ============================================================
FROM jenkins/jenkins:lts-jdk21

USER root
# Docker CLI + buildx + compose (데몬은 설치하지 않음. 서버의 /var/run/docker.sock 사용)
RUN apt-get update \
 && apt-get install -y --no-install-recommends ca-certificates curl gnupg tzdata \
 && install -m 0755 -d /etc/apt/keyrings \
 && curl -fsSL https://download.docker.com/linux/debian/gpg -o /etc/apt/keyrings/docker.asc \
 && echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/debian $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
      > /etc/apt/sources.list.d/docker.list \
 && apt-get update \
 && apt-get install -y --no-install-recommends docker-ce-cli docker-buildx-plugin docker-compose-plugin \
 && rm -rf /var/lib/apt/lists/*

USER jenkins
# 파이프라인에 필요한 플러그인 (설치 마법사에서 추천 플러그인도 같이 설치하면 됨)
RUN jenkins-plugin-cli --plugins git workflow-aggregator pipeline-stage-view credentials-binding
