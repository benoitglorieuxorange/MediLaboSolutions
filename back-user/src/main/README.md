## Configuration locale

Créer un fichier `.env` à la racine du projet contenant les variables
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, `APP_ADMIN_EMAIL` et
`APP_ADMIN_PASSWORD`. Ce fichier n'est pas versionné.

## Générer une clé pour JWT_SECRET
echo "export JWT_SECRET=$(openssl rand -base64 48)" >> ~/.bashrc && source ~/.bashrc


##Commandes Curl de test avec token

```Bash
# Login (le token est dans la réponse), la requete de login sur back-user est la suivante :
curl -i -X POST localhost:8081/auth/login -H "Content-Type: application/json" -d '{"email":"ben@exemple.com","password":"Motdepasse1!"}'

# Utiliser le token (jq doit être installé, sinon copie le token à la main)
TOKEN=$(curl -s -X POST localhost:8081/auth/login -H "Content-Type: application/json" -d '{"email":"ben@exemple.com","password":"Motdepasse1!"}' | jq -r .token)

curl -i -H "Authorization: Bearer $TOKEN" localhost:8081/users
```