#!/usr/bin/env bash
# Menu de test curl des services back de MediLabSolution.
# Variables surchargeables : USER_URL, CASE_URL, NOTE_URL, PROCESS_URL, EMAIL, PASSWORD

USER_URL="${USER_URL:-http://localhost:8081}"
CASE_URL="${CASE_URL:-http://localhost:8082}"
NOTE_URL="${NOTE_URL:-http://localhost:8083}"
PROCESS_URL="${PROCESS_URL:-http://localhost:8084}"
EMAIL="${EMAIL:-admin@medilabo.com}"
PASSWORD="${PASSWORD:-Admin123!}"
TOKEN=""

# $1 = methode, $2 = url, $3 = corps JSON (optionnel)
call() {
  local method="$1" url="$2" body="$3"
  local args=(-s -i -X "$method" "$url" -H "Content-Type: application/json")
  [ -n "$TOKEN" ] && args+=(-H "Authorization: Bearer $TOKEN")
  [ -n "$body" ] && args+=(-d "$body")
  echo ">>> curl ${args[*]}"
  curl "${args[@]}"
  echo -e "\n"
}

ask() { # $1 = libelle, $2 = valeur par defaut
  local v
  read -rp "$1 [$2] : " v
  echo "${v:-$2}"
}

login() {
  local resp
  resp=$(curl -s -X POST "$USER_URL/auth/login" -H "Content-Type: application/json" \
    -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}")
  TOKEN=$(echo "$resp" | sed -n 's/.*"token"[ ]*:[ ]*"\([^"]*\)".*/\1/p')
  if [ -n "$TOKEN" ]; then echo "Token obtenu."; else echo "Echec login : $resp"; fi
  echo
}

menu_user() {
  while true; do
    echo "=== 1 - back-user ($USER_URL) ==="
    echo "1) POST   /auth/login"
    echo "2) GET    /api/users"
    echo "3) GET    /api/users/{id}"
    echo "4) POST   /api/users"
    echo "5) PUT    /api/users/{id}"
    echo "6) DELETE /api/users/{id}"
    echo "0) Retour"
    read -rp "Choix : " c
    case $c in
      1) login ;;
      2) call GET "$USER_URL/api/users" ;;
      3) id=$(ask "id" 1); call GET "$USER_URL/api/users/$id" ;;
      4) call POST "$USER_URL/api/users" '{"firstName":"Jean","lastName":"Dupont","email":"jean.dupont@medilabo.com","password":"Passw0rd!","role":"USER"}' ;;
      5) id=$(ask "id" 1); call PUT "$USER_URL/api/users/$id" '{"firstName":"Jean","lastName":"Martin","email":"jean.dupont@medilabo.com","role":"MEDIC"}' ;;
      6) id=$(ask "id" 1); call DELETE "$USER_URL/api/users/$id" ;;
      0) return ;;
      *) echo "Choix invalide" ;;
    esac
  done
}

menu_case() {
  while true; do
    echo "=== 2 - back-case ($CASE_URL) ==="
    echo "1) GET  /cases              (CaseController)"
    echo "2) POST /cases              (CaseController)"
    echo "3) PUT  /cases/{id}         (CaseController)"
    echo "4) GET  /api/process/{id}   (ProcessController)"
    echo "0) Retour"
    read -rp "Choix : " c
    case $c in
      1) call GET "$CASE_URL/cases" ;;
      2) call POST "$CASE_URL/cases" '{"firstName":"Alice","lastName":"Durand","dateNaissance":"1990-05-12","sexe":"F","adresse":null,"phoneNumber":"0600000000","status":"ACTIVE"}' ;;
      3) id=$(ask "id" 1); call PUT "$CASE_URL/cases/$id" '{"firstName":"Alice","lastName":"Durand","dateNaissance":"1990-05-12","sexe":"F","adresse":null,"phoneNumber":"0611111111","status":"ACTIVE"}' ;;
      4) id=$(ask "id" 1); call GET "$CASE_URL/api/process/$id" ;;
      0) return ;;
      *) echo "Choix invalide" ;;
    esac
  done
}

menu_note() {
  while true; do
    echo "=== 3 - back-note ($NOTE_URL) ==="
    echo "1) GET    /api/notes"
    echo "2) GET    /api/notes/patient/{patientId}"
    echo "3) POST   /api/notes"
    echo "4) PUT    /api/notes/{id}"
    echo "5) DELETE /api/notes/{id}"
    echo "0) Retour"
    read -rp "Choix : " c
    case $c in
      1) call GET "$NOTE_URL/api/notes" ;;
      2) id=$(ask "patientId" 1); call GET "$NOTE_URL/api/notes/patient/$id" ;;
      3) call POST "$NOTE_URL/api/notes" '{"patientId":1,"patientNote":"Le patient presente une hemoglobine A1C elevee."}' ;;
      4) id=$(ask "id (note)" ""); call PUT "$NOTE_URL/api/notes/$id" '{"patientId":1,"patientNote":"Note mise a jour."}' ;;
      5) id=$(ask "id (note)" ""); call DELETE "$NOTE_URL/api/notes/$id" ;;
      0) return ;;
      *) echo "Choix invalide" ;;
    esac
  done
}

menu_process() {
  while true; do
    echo "=== 4 - back-noteProcess ($PROCESS_URL) ==="
    echo "1) POST /api/process"
    echo "0) Retour"
    read -rp "Choix : " c
    case $c in
      1) call POST "$PROCESS_URL/api/process" '{"patientId":1,"patientNote":"Hemoglobine A1C, Taille, Poids, Fumeur"}' ;;
      0) return ;;
      *) echo "Choix invalide" ;;
    esac
  done
}

while true; do
  echo "================ MediLabSolution - tests curl ================"
  if [ -n "$TOKEN" ]; then echo "Token : defini"; else echo "Token : aucun (option L)"; fi
  echo "1 - back-user"
  echo "2 - back-case"
  echo "3 - back-note"
  echo "4 - back-noteProcess"
  echo "L - Login (recuperer le token JWT)"
  echo "0 - Quitter"
  read -rp "Choix : " choice
  case $choice in
    1) menu_user ;;
    2) menu_case ;;
    3) menu_note ;;
    4) menu_process ;;
    [Ll]) login ;;
    0) exit 0 ;;
    *) echo "Choix invalide" ;;
  esac
done
