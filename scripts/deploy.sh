#!/usr/bin/env bash
# IT Help Desk - otomatik deployment script'i (Linux / macOS / Git Bash).
#
# Yaptıkları:
#   1. Ön kontroller: docker, docker compose, .env ve POSTGRES_PASSWORD
#   2. git pull --ff-only (en son kod)
#   3. Docker imajını derler
#   4. Konteynerleri üretim ayarlarıyla (docker-compose.prod.yml) başlatır
#   5. Uygulama sağlıklı (healthy) olana kadar bekler; olmazsa logları gösterip hata koduyla çıkar
#
# Kullanım:
#   ./scripts/deploy.sh                 # pull + build + up + sağlık kontrolü
#   ./scripts/deploy.sh --skip-pull     # git pull yapmadan, mevcut kodla deploy
#   ./scripts/deploy.sh --timeout 300   # sağlık kontrolü için bekleme süresi (saniye, varsayılan 180)
#   ./scripts/deploy.sh --dev           # docker-compose.prod.yml olmadan (geliştirme ayarları)
set -euo pipefail

SKIP_PULL=false
TIMEOUT="${DEPLOY_TIMEOUT:-180}"
PROD=true

usage() { sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'; }

while [[ $# -gt 0 ]]; do
  case "$1" in
    --skip-pull) SKIP_PULL=true ;;
    --timeout)   TIMEOUT="${2:?--timeout bir değer ister}"; shift ;;
    --dev)       PROD=false ;;
    -h|--help)   usage; exit 0 ;;
    *) echo "Bilinmeyen seçenek: $1" >&2; usage >&2; exit 2 ;;
  esac
  shift
done

if ! [[ "$TIMEOUT" =~ ^[0-9]+$ ]]; then
  echo "HATA: --timeout bir sayı olmalı (saniye): $TIMEOUT" >&2
  exit 2
fi

# Script nereden çağrılırsa çağrılsın repo kökünde çalış.
cd "$(dirname "$0")/.."

step() { printf '\n==> %s\n' "$*"; }
fail() { printf '\nHATA: %s\n' "$*" >&2; exit 1; }

COMPOSE=(docker compose -f docker-compose.yml)
$PROD && COMPOSE+=(-f docker-compose.prod.yml)

step "Ön kontroller"
command -v docker >/dev/null 2>&1 || fail "docker bulunamadı. Docker Desktop / Docker Engine kurun."
docker compose version >/dev/null 2>&1 || fail "'docker compose' (v2) bulunamadı."
docker info >/dev/null 2>&1 || fail "Docker çalışmıyor. Docker Desktop'ı / docker servisini başlatın."

if $PROD; then
  [[ -f .env ]] || fail ".env dosyası yok. 'cp .env.example .env' ile oluşturup şifreleri değiştirin."
  pg_pass="$(grep -E '^[[:space:]]*POSTGRES_PASSWORD=' .env | tail -n 1 | cut -d= -f2- | tr -d '\r"'"'"' ' || true)"
  case "$pg_pass" in
    "") fail ".env içinde POSTGRES_PASSWORD boş veya tanımlı değil." ;;
    change-me|helpdesk_pass) fail ".env içindeki POSTGRES_PASSWORD varsayılan değerde ('$pg_pass'). Güçlü bir şifre verin." ;;
  esac
fi
echo "Tamam (mod: $($PROD && echo production || echo development))"

if $SKIP_PULL; then
  step "git pull atlandı (--skip-pull)"
elif [[ -d .git ]]; then
  step "En son kod çekiliyor (git pull --ff-only)"
  git pull --ff-only || fail "git pull başarısız. Yerel değişiklikleri commit'leyin/stash'leyin ya da --skip-pull kullanın."
  echo "Sürüm: $(git log -1 --format='%h %s')"
else
  step "git deposu değil, pull atlandı"
fi

step "İmaj derleniyor"
"${COMPOSE[@]}" build

step "Konteynerler başlatılıyor ve sağlık kontrolü bekleniyor (en fazla ${TIMEOUT} sn)"
if ! "${COMPOSE[@]}" up -d --remove-orphans --wait --wait-timeout "$TIMEOUT"; then
  echo
  "${COMPOSE[@]}" ps || true
  echo "--- Uygulama logları (son 100 satır) ---"
  "${COMPOSE[@]}" logs --tail 100 app || true
  fail "Uygulama ${TIMEOUT} saniye içinde sağlıklı duruma geçmedi. Yukarıdaki loglara bakın."
fi

"${COMPOSE[@]}" ps

# Eski build'lerden kalan etiketsiz imajları temizle (çalışan konteynerlere dokunmaz).
docker image prune -f >/dev/null 2>&1 || true

# Yayınlanan portu compose'dan oku (APP_PORT ile değiştirilmiş olabilir).
app_port="$("${COMPOSE[@]}" port app 8080 2>/dev/null | tail -n 1 | sed 's/.*://')"
step "Deployment başarılı: http://localhost:${app_port:-8080}"
