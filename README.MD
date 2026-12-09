# Green Code : écrire du logiciel sobre

## 1. Définition

Le **green code** (ou *code écoresponsable*, *green software*) désigne l'ensemble des pratiques de conception et de développement qui visent à **réduire l'impact environnemental d'un logiciel** sur tout son cycle de vie : consommation d'énergie, émissions de CO₂, usage de ressources matérielles (CPU, mémoire, stockage, réseau) et obsolescence des équipements.

Il s'inscrit dans des notions plus larges :

| Terme | Périmètre |
|---|---|
| **Green IT** | Impact de tout le numérique (matériel, datacenters, réseaux, usages) |
| **Écoconception de services numériques** | Démarche globale : besoin, fonctionnalités, UX, architecture, code, hébergement |
| **Green code** | Partie "développement" : algorithmes, requêtes, structures de données, choix techniques |
| **Green AI** | Réduction de l'empreinte de l'entraînement et de l'inférence des modèles d'IA |

> Le green code n'est pas "optimiser pour optimiser". L'objectif est de **faire la même chose (ou le strict nécessaire) avec moins de ressources**.

---

## 2. Pourquoi c'est un sujet : quelques ordres de grandeur

Les chiffres varient selon les études et les périmètres ; il faut les lire comme des ordres de grandeur.

- Le numérique représente environ **2 à 4 % des émissions mondiales de gaz à effet de serre**, avec une tendance à la hausse.
- Les **datacenters** consomment de l'ordre de **1 à 2 % de l'électricité mondiale**, part en croissance notamment avec l'IA générative.
- Pour l'utilisateur final, **la fabrication des équipements** (smartphones, ordinateurs, serveurs) pèse la **majorité de l'empreinte carbone** du numérique (en France, les études ADEME/Arcep l'estiment à environ les trois quarts ou plus).

**Conséquence importante pour les développeurs** : un logiciel gourmand pousse au renouvellement du matériel (obsolescence logicielle). Un logiciel sobre **prolonge la durée de vie des appareils**, ce qui est souvent le levier le plus efficace.

---

## 3. Intérêts écologiques

1. **Moins d'énergie consommée** : moins de cycles CPU, moins de requêtes, moins de données transférées.
2. **Moins d'émissions de gaz à effet de serre** : directement (électricité) et indirectement (fabrication du matériel).
3. **Allongement de la durée de vie des terminaux** : une application qui tourne bien sur un vieux téléphone évite un achat neuf.
4. **Réduction de la pression sur les ressources** : métaux rares, eau (refroidissement des datacenters), terres, etc.
5. **Moins de serveurs à produire et à héberger** : si le code est efficace, on dimensionne plus petit.
6. **Réduction des déchets électroniques (DEEE)**.

---

## 4. Intérêts économiques

1. **Réduction des coûts d'infrastructure** : moins de CPU/RAM/stockage/bande passante = factures cloud plus basses (FinOps et GreenOps vont de pair).
2. **Meilleures performances** : temps de réponse réduits, application plus fluide, meilleure expérience utilisateur.
3. **Meilleure conversion et rétention** : les sites rapides convertissent mieux et font moins fuir les utilisateurs.
4. **Scalabilité facilitée** : une application économe encaisse mieux les pics de charge.
5. **Autonomie mobile** : moins de consommation batterie, un critère de satisfaction important.
6. **Maintenabilité** : supprimer le code et les fonctionnalités inutiles réduit aussi la dette technique.
7. **Image de marque et appels d'offres** : de plus en plus de clients et marchés publics exigent des critères RSE ou d'écoconception.
8. **Anticipation réglementaire** (voir plus bas).

---

## 5. Autres intérêts

- **Accessibilité et inclusion** : une application légère fonctionne mieux sur les connexions lentes (zones rurales, pays à faible débit) et les appareils modestes.
- **Performance perçue** : les bonnes pratiques de sobriété recoupent souvent celles du web performance et de l'accessibilité.
- **Éthique et responsabilité professionnelle** : prise en compte de l'impact de ses choix techniques.
- **Attractivité employeur** : sens du métier et engagement RSE valorisés par les équipes.
- **Sécurité** : moins de dépendances et de surface applicative, donc moins de vulnérabilités potentielles.

---

## 6. Principes clés du green code

1. **Éviter le superflu** : la meilleure ligne de code est celle qu'on n'écrit pas. Questionner d'abord le besoin et les fonctionnalités.
2. **Réduire le volume de données** : transférées, stockées, traitées.
3. **Optimiser les parties chaudes**, mais mesurer avant (pas d'optimisation prématurée).
4. **Choisir des algorithmes et structures de données adaptés** (complexité).
5. **Mutualiser et mettre en cache** intelligemment.
6. **Ne faire tourner les ressources que si nécessaire** (mise en veille, autoscaling, arrêt des environnements inutilisés).
7. **Prolonger la durée de vie** : compatibilité avec d'anciens appareils et versions.
8. **Mesurer** : sans mesure, impossible de prouver un gain.

---

## 7. Bonnes pratiques concrètes

### Backend (exemple Java / Spring Boot)

- **Requêtes SQL/JPA** : éviter le problème du **N+1**, utiliser `JOIN FETCH`, projections (DTO) plutôt que des entités complètes, **pagination** systématique sur les listes.
- **Index** adaptés en base de données, suppression des requêtes redondantes.
- **Cache** (Spring Cache, Caffeine, Redis) pour les données peu changeantes.
- **Dépendances** : retirer les starters et bibliothèques inutilisés pour réduire taille, mémoire et temps de démarrage.
- **Concurrence** : threads virtuels (Java 21+) pour mieux utiliser les ressources sur les charges I/O.
- **Images natives (GraalVM)** quand le démarrage rapide et la faible empreinte mémoire sont critiques.
- **Logs** : niveau adapté en production, éviter la verbosité excessive.
- **Compression** des réponses HTTP (gzip/brotli) et payloads JSON minimalistes.
- **Tâches planifiées** : les exécuter quand c'est utile (et si possible quand l'électricité est moins carbonée).

### Frontend (exemple Angular)

- **Lazy loading** des modules / routes et **`@defer`** pour différer les blocs non essentiels.
- **Tree-shaking** et analyse de la taille du bundle (`source-map-explorer`, `webpack-bundle-analyzer`).
- **Change detection `OnPush`** et usage des **signals** pour limiter les recalculs inutiles.
- **`trackBy` / `track`** dans les boucles de rendu.
- **Images** : formats modernes (WebP/AVIF), bonnes dimensions, `loading="lazy"`, `NgOptimizedImage`.
- **Polices** : limiter le nombre de fontes et de graisses, privilégier les polices système si possible.
- **Éviter les requêtes inutiles** : debounce sur les recherches, annulation des requêtes obsolètes (`switchMap`), mise en cache HTTP.
- **Pas d'animations ou de vidéos en autoplay** sans nécessité.
- **Limiter les bibliothèques tierces** (une grosse lib pour une seule fonction est un mauvais calcul).

### Architecture et infrastructure

- **Dimensionnement juste** (right-sizing) des conteneurs et des VM.
- **Autoscaling** et extinction des environnements de dev/test hors horaires.
- **Hébergement** dans des régions à mix électrique peu carboné et chez des fournisseurs transparents sur leur énergie.
- **CDN** pour rapprocher le contenu des utilisateurs et réduire les transferts.
- **CI/CD** : éviter les pipelines redondants, utiliser le cache de dépendances, ne relancer que ce qui est impacté.
- **Rétention des données** : politique de purge et d'archivage, pas de stockage "au cas où".

---

## 8. Appliquer le green code sur MediLabSolutions

MediLabSolutions est composé de 5 services Spring Boot (`gateway`, `back-user`, `back-case`, `back-note`, `back-noteProcess`), d'un front Angular, de PostgreSQL (auth, case) et MongoDB (notes), orchestrés par `docker/docker-compose.yml`.

### Backend

- **Dépendances** : auditer les `pom.xml` (`mvn dependency:analyze`) et retirer les starters inutilisés dans chaque microservice.
- **Données** : paginer `GET /notes` et les listes de patients/cas, utiliser des projections (DTO), indexer `patId` côté MongoDB et éviter le N+1 entre `back-note` et `back-case`.
- **Appels inter-services** : mettre en cache (Caffeine) les infos patient appelées par `back-note` vers `back-case`, et limiter les appels vers `back-noteProcess`.
- **Ressources** : activer les threads virtuels (Java 25), `server.compression.enabled=true`, logs en `INFO`/`WARN` en production.
- **Mesure** : exploiter les endpoints Actuator déjà présents (mémoire, CPU, temps de réponse).

### Frontend

- Routes en **lazy loading**, composants `OnPush`/signals, `track` dans les `@for`.
- Analyser le bundle (`ng build --stats-json`) et ne conserver que les librairies nécessaires.
- `debounceTime` + `switchMap` sur les recherches de patients et de notes.

### Docker et infrastructure

- Fixer les versions d'images (`mongo:latest`, `mongo-express:latest` et `dockhand:latest` sont à éviter) et préférer les images `-alpine`/JRE légères avec **builds multi-étapes**.
- Définir `mem_limit`/`cpus` par service (right-sizing) ; Java en `-XX:MaxRAMPercentage`.
- Ne lancer `mongo-express` et `dockhand` que par profil `dev` (`profiles:`), jamais en production.
- Réduire la fréquence des healthchecks une fois les services démarrés ; mutualiser le cache Maven/npm dans la CI.
- Purger le seeder (`APP_RESET`) et les données de démo hors environnement de test.


