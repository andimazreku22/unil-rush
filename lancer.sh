#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
command -v java >/dev/null && command -v javac >/dev/null || { echo 'JDK 17+ requis (java et javac).'; exit 1; }
command -v docker >/dev/null || { echo 'Docker et Docker Compose v2 requis.'; exit 1; }
if docker info >/dev/null 2>&1; then D=(docker); else D=(sudo docker); fi
"${D[@]}" info >/dev/null
"${D[@]}" compose version
printf '\n=== 1/4 Compilation et tests du Domain, Service et WebApp ===\n'
(cd UnilRushService && bash mvnw -f ../UnilRushDomain/pom.xml clean install && bash mvnw clean package)
(cd UnilRushWebApp && bash mvnw clean package)
mkdir -p StudyBuddyDocker/deployments
cp UnilRushService/target/UnilRushService-1.0-SNAPSHOT.war StudyBuddyDocker/deployments/
cp UnilRushWebApp/target/UnilRushWebApp-1.0-SNAPSHOT.war StudyBuddyDocker/deployments/
cd StudyBuddyDocker
printf '\n=== 2/4 MySQL ===\n'
"${D[@]}" compose up -d db
ready=0
for ((i=0;i<90;i++)); do
  if "${D[@]}" compose exec -T db mysql --protocol=TCP -h127.0.0.1 -ubuddy -psoar studybuddy -e 'SELECT 1' >/dev/null 2>&1; then ready=1; break; fi
  sleep 2
done
if [[ "$ready" != 1 ]]; then "${D[@]}" compose logs --tail=80 db; exit 1; fi
printf '\n=== 3/4 Schema et donnees fictives ===\n'
"${D[@]}" compose exec -T db mysql -ubuddy -psoar studybuddy < init-db/01-schema.sql
"${D[@]}" compose exec -T db mysql -ubuddy -psoar studybuddy < init-db/02-demo-data.sql
printf '\n=== 4/4 Payara ===\n'
"${D[@]}" compose up -d --force-recreate payara
"${D[@]}" compose ps
address=$("${D[@]}" compose port payara 8080)
printf '\nAttendre le deploiement dans les logs Payara, puis ouvrir :\nhttp://%s/UnilRushWebApp-1.0-SNAPSHOT/\n' "$address"
printf 'Logs : cd StudyBuddyDocker && docker compose logs -f payara (sudo si necessaire).\n'
