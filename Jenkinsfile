// ============================================================
// BizConnect 백엔드 자동 배포
//   main 에 push → (2분 이내) 이미지 빌드 → backend 컨테이너 교체 → 기동 확인
// 비밀값은 서버의 ~/bizconnect/docker/.env 에만 있고, 이 파일에는 넣지 않음
// ============================================================
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 30, unit: 'MINUTES')
    }

    // GitHub 가 서버에 접속할 수 없는 환경이라 webhook 대신 2분마다 새 커밋 확인
    triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        IMAGE      = 'bizconnect-be'
        SERVICE    = 'backend'
        CONTAINER  = 'bizconnect-backend'
        DEPLOY_DIR = "${env.BIZ_HOME}/docker"
    }

    stages {
        stage('Build image') {
            steps {
                sh 'docker build -t $IMAGE:$BUILD_NUMBER -t $IMAGE:latest .'
            }
        }

        stage('Deploy') {
            steps {
                // backend 만 새 이미지로 교체 (DB, Redis, frontend 는 그대로)
                sh 'docker compose --project-directory "$DEPLOY_DIR" up -d --no-deps --force-recreate $SERVICE'
            }
        }

        stage('Health check') {
            steps {
                sh '''
                    for i in $(seq 1 40); do
                      if docker logs $CONTAINER 2>&1 | grep -q "Started BizConnectApplication"; then
                        echo "backend 기동 확인 (약 $((i*3))초)"; exit 0
                      fi
                      if [ "$(docker inspect -f '{{.State.Status}}' $CONTAINER)" != "running" ]; then
                        echo "backend 컨테이너가 종료됨"; break
                      fi
                      sleep 3
                    done
                    echo "=== backend 로그 (마지막 80줄) ==="
                    docker logs --tail 80 $CONTAINER 2>&1
                    exit 1
                '''
            }
        }
    }

    post {
        always {
            // 빌드 번호 이미지는 최근 3개만 남김 (되돌릴 때 사용)
            sh '''
                docker images $IMAGE --format '{{.Tag}}' | grep -E '^[0-9]+$' | sort -rn | tail -n +4 \
                  | xargs -r -I{} docker rmi $IMAGE:{} >/dev/null 2>&1 || true
                docker image prune -f >/dev/null 2>&1 || true
            '''
        }
    }
}
