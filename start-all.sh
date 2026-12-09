#!/usr/bin/env bash
# Menu de lancement : back-ends (./mvnw spring-boot:run), front Angular (ng serve), containers dev.
# Usage : ./start-all.sh
# Les logs sont écrits dans ./logs/<module>.log
# Un module situé ailleurs peut être indiqué via une variable d'environnement,
# ex : BACK_CASE_DIR=/mnt/c/PROJETS/OpenClassRooms/MediLabSolution/back-case ./start-all.sh
#      FRONT_DIR=/chemin/vers/front   DEV_COMPOSE_DIR=/chemin/vers/app-dev

set -u

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT/logs"
mkdir -p "$LOG_DIR"

# Ordre de démarrage : back-ends d'abord, gateway, puis le front
MODULES=(back-user back-note back-noteprocess back-case gateway front)
# Délai (s) entre chaque démarrage pour laisser le module précédent s'initialiser
DELAY="${START_DELAY:-10}"
# Délai max (s) pour qu'un module s'arrête avant arrêt forcé
STOP_TIMEOUT="${STOP_TIMEOUT:-30}"
# Dossier du docker-compose des containers dev
DEV_DIR="${DEV_COMPOSE_DIR:-$ROOT/app/app-dev}"

declare -A STARTED=()     # module -> PID (= id du groupe de processus)
SELECTED=()               # résultat de pick_modules
DEV_STARTED=false

resolve_dir() {
  local module="$1"
  local var="$(echo "$module" | tr '[:lower:]-' '[:upper:]_')_DIR"
  echo "${!var:-$ROOT/$module}"
}

# Vrai si le module a été lancé par le script et tourne encore
is_running() {
  local pid="${STARTED[$1]:-}"
  [[ -n "$pid" ]] && kill -0 -- "-$pid" 2>/dev/null
}

start_module() {
  local module="$1" dir cmd

  if is_running "$module"; then
    echo "[DÉJÀ LANCÉ] $module"
    return
  fi

  dir="$(resolve_dir "$module")"
  if [[ ! -d "$dir" ]]; then
    echo "[SKIP] $module : dossier introuvable ($dir)"
    return
  fi

  if [[ "$module" == "front" ]]; then
    if [[ ! -f "$dir/package.json" ]]; then
      echo "[SKIP] $module : package.json introuvable dans $dir"
      return
    fi
    if command -v ng >/dev/null 2>&1; then cmd=(ng serve); else cmd=(npx ng serve); fi
  else
    if [[ ! -f "$dir/mvnw" ]]; then
      echo "[SKIP] $module : mvnw introuvable dans $dir"
      return
    fi
    [[ -x "$dir/mvnw" ]] || chmod +x "$dir/mvnw"
    cmd=(./mvnw spring-boot:run)
  fi

  echo "[START] $module  (logs : $LOG_DIR/$module.log)"
  # setsid : nouveau groupe de processus pour pouvoir tout arrêter proprement
  (cd "$dir" && exec setsid "${cmd[@]}") >"$LOG_DIR/$module.log" 2>&1 &
  STARTED[$module]=$!

  # Pas besoin d'attendre après le front (dernier de la liste)
  if [[ "$module" != "front" ]]; then sleep "$DELAY"; fi
}

# Arrête les modules donnés (TERM pour tous, puis attente, puis KILL si nécessaire)
stop_modules() {
  local module pid i
  local -a targets=()

  for module in "$@"; do
    [[ -n "${STARTED[$module]:-}" ]] && targets+=("$module")
  done
  [[ ${#targets[@]} -eq 0 ]] && return

  for module in "${targets[@]}"; do
    echo "[STOP] $module"
    # Tue tout le groupe de processus (mvnw + JVM Spring Boot, ng + node)
    kill -TERM -- "-${STARTED[$module]}" 2>/dev/null || kill -TERM "${STARTED[$module]}" 2>/dev/null
  done

  for module in "${targets[@]}"; do
    pid="${STARTED[$module]}"
    for ((i = 0; i < STOP_TIMEOUT; i++)); do
      kill -0 -- "-$pid" 2>/dev/null || break
      sleep 1
    done
    if kill -0 -- "-$pid" 2>/dev/null; then
      echo "[KILL] $module ne répond pas, arrêt forcé"
      kill -KILL -- "-$pid" 2>/dev/null
    fi
    wait "$pid" 2>/dev/null
    unset "STARTED[$module]"
  done
}

start_all() {
  for module in "${MODULES[@]}"; do start_module "$module"; done
  echo ">>> Démarrage terminé. Suivre les logs : tail -f $LOG_DIR/<module>.log"
}

# Affiche la liste à cocher et remplit SELECTED avec les modules choisis
pick_modules() {
  local n=${#MODULES[@]} cursor=0 key i mark ptr suffix
  local -a checked=()
  SELECTED=()
  for ((i = 0; i < n; i++)); do checked[i]=false; done

  while true; do
    clear
    echo "$1"
    echo "↑/↓ : naviguer   ESPACE : cocher/décocher   ENTRÉE : valider"
    echo
    for ((i = 0; i < n; i++)); do
      mark="[ ]"; ptr="  "; suffix=""
      [[ ${checked[i]} == true ]] && mark="[x]"
      [[ $i -eq $cursor ]] && ptr="> "
      is_running "${MODULES[i]}" && suffix="  (en cours)"
      echo "$ptr$mark ${MODULES[i]}$suffix"
    done

    IFS= read -rsn1 key
    case "$key" in
      $'\x1b')
        read -rsn2 key
        [[ "$key" == "[A" ]] && cursor=$(( (cursor - 1 + n) % n ))
        [[ "$key" == "[B" ]] && cursor=$(( (cursor + 1) % n ))
        ;;
      " ")
        if [[ ${checked[cursor]} == true ]]; then checked[cursor]=false; else checked[cursor]=true; fi
        ;;
      "")
        break
        ;;
    esac
  done

  clear
  for ((i = 0; i < n; i++)); do
    [[ ${checked[i]} == true ]] && SELECTED+=("${MODULES[i]}")
  done
}

start_selected() {
  pick_modules "== Démarrer des services =="
  if [[ ${#SELECTED[@]} -eq 0 ]]; then echo "Aucun service sélectionné."; return; fi
  for module in "${SELECTED[@]}"; do start_module "$module"; done
}

restart_selected() {
  pick_modules "== Redémarrer des services =="
  if [[ ${#SELECTED[@]} -eq 0 ]]; then echo "Aucun service sélectionné."; return; fi
  stop_modules "${SELECTED[@]}"
  for module in "${SELECTED[@]}"; do start_module "$module"; done
  echo ">>> Redémarrage terminé."
}

stop_selected() {
  pick_modules "== Arrêter des services =="
  if [[ ${#SELECTED[@]} -eq 0 ]]; then echo "Aucun service sélectionné."; return; fi

  local module any=false
  for module in "${SELECTED[@]}"; do
    if is_running "$module"; then any=true; else echo "[INFO] $module n'est pas lancé"; fi
  done
  $any || return

  stop_modules "${SELECTED[@]}"
  echo ">>> Arrêt terminé."
}

start_dev() {
  if [[ ! -d "$DEV_DIR" ]]; then
    echo "[SKIP] containers dev : dossier introuvable ($DEV_DIR)"
    return
  fi
  echo "[START] containers dev ($DEV_DIR)"
  if (cd "$DEV_DIR" && docker compose up -d); then
    DEV_STARTED=true
  else
    echo "[ERREUR] docker compose up a échoué"
  fi
}

stop_dev() {
  if [[ ! -d "$DEV_DIR" ]]; then
    echo "[SKIP] containers dev : dossier introuvable ($DEV_DIR)"
    return
  fi
  echo "[STOP] containers dev ($DEV_DIR)"
  if (cd "$DEV_DIR" && docker compose down); then
    DEV_STARTED=false
  else
    echo "[ERREUR] docker compose down a échoué"
  fi
}

list_services() {
  local module pid state
  echo
  printf "%-18s %-10s %s\n" "MODULE" "ÉTAT" "PID"
  printf "%-18s %-10s %s\n" "------" "----" "---"
  for module in "${MODULES[@]}"; do
    pid="${STARTED[$module]:-}"
    if is_running "$module"; then
      state="EN COURS"
    elif [[ -n "$pid" ]]; then
      state="ARRÊTÉ"   # lancé par le script mais le processus a disparu (crash ?)
    else
      state="-"
    fi
    printf "%-18s %-10s %s\n" "$module" "$state" "${pid:--}"
  done

  echo
  if [[ -d "$DEV_DIR" ]]; then
    echo "Containers dev :"
    (cd "$DEV_DIR" && docker compose ps --format 'table {{.Service}}\t{{.Status}}\t{{.Ports}}') 2>/dev/null \
      || echo "  (docker compose indisponible)"
  fi
}

show_logs() {
  local n=${#MODULES[@]} i choice target file
  echo
  echo "Logs de quel service ?"
  for ((i = 0; i < n; i++)); do
    echo "  $((i + 1)) - ${MODULES[i]}"
  done
  echo "  d - containers dev"
  echo "  q - retour"
  read -rp "Choix : " choice

  case "$choice" in
    q|"") return ;;
    d)
      [[ -d "$DEV_DIR" ]] || { echo "[SKIP] dossier introuvable ($DEV_DIR)"; return; }
      echo ">>> docker compose logs -f (Ctrl+C pour revenir au menu)"
      trap 'true' INT
      (cd "$DEV_DIR" && docker compose logs -f --tail 50)
      trap stop_all INT TERM
      ;;
    *)
      if ! [[ "$choice" =~ ^[0-9]+$ ]] || (( choice < 1 || choice > n )); then
        echo "Choix invalide."; return
      fi
      target="${MODULES[choice - 1]}"
      file="$LOG_DIR/$target.log"
      [[ -f "$file" ]] || { echo "Pas encore de log pour $target."; return; }
      echo ">>> tail -f $file (Ctrl+C pour revenir au menu)"
      trap 'true' INT
      tail -n 50 -f "$file"
      trap stop_all INT TERM
      ;;
  esac
}



stop_all() {
  echo
  echo ">>> Arrêt de tous les services..."
  if (( ${#STARTED[@]} > 0 )); then stop_modules "${!STARTED[@]}"; fi
  if $DEV_STARTED; then
    echo ">>> Arrêt des containers dev..."
    (cd "$DEV_DIR" && docker compose down)
  fi
  echo ">>> Terminé."
  exit 0
}
trap stop_all INT TERM

while true; do
  echo
  echo "============ Menu ============"
  echo "1 - Démarrer tous les services"
  echo "2 - Démarrer les services sélectionnés"
  echo "3 - Redémarrer les services sélectionnés"
  echo "4 - Arrêter les services sélectionnés"
  echo "5 - Démarrer les containers dev"
  echo "6 - Arrêter les containers dev"
  echo "7 - Lister les services démarrés"
  echo "8 - Afficher les logs d'un service"
  echo "9 - Exit (arrête les services démarrés)"
  echo "=============================="
  read -rp "Choix : " choice
  case "$choice" in
    1) start_all ;;
    2) start_selected ;;
    3) restart_selected ;;
    4) stop_selected ;;
    5) start_dev ;;
    6) stop_dev ;;
    7) list_services ;;
    8) show_logs ;;
    9) stop_all ;;
    *) echo "Choix invalide." ;;
  esac
done