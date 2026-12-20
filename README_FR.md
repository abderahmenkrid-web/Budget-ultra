# BUDGET PRO AI — Projet Android

Application Android native Kotlin + Jetpack Compose, interface sombre premium noir/or.

## Fonctionnalités incluses dans cette base
- Tableau de bord : revenus, dépenses, solde et taux de consommation.
- Saisie et historique des opérations.
- Enveloppes budgétaires indicatives.
- Analyses financières locales simples.
- Assistant IA connecté via une API compatible OpenAI Chat Completions.
- Paramètres de connexion IA et code PIN.
- Stockage local des paramètres.

## Important — état du livrable
Ce ZIP contient le **projet source Android**, pas un APK compilé. Il n'a pas été compilé ni testé dans un environnement Android SDK pendant sa génération. Il faudra l'ouvrir dans Code on the Go, synchroniser Gradle et corriger toute incompatibilité éventuelle avant de générer l'APK.

La biométrie est prévue dans le choix de sécurité demandé, mais l'authentification biométrique Android n'est pas encore câblée dans cette première base. Le PIN est enregistré dans les préférences locales sans chiffrement : ne pas utiliser ce prototype pour protéger des données sensibles. Les opérations de démonstration sont en mémoire et ne sont pas encore persistées. Les budgets affichés sont des plafonds d'exemple.

## Configuration IA
Dans Plus > Assistant IA et connexion, saisir :
- URL de l'API compatible OpenAI,
- clé API du fournisseur,
- identifiant du modèle.

La clé est stockée dans les préférences ordinaires de l'application dans cette version prototype. Pour une version de production, il faut la déplacer vers un backend sécurisé et ne jamais intégrer une clé secrète dans l'APK.

## Ouverture
1. Extraire le ZIP sur Android.
2. Dans Code on the Go, ouvrir le dossier `BudgetProAI`.
3. Laisser Gradle télécharger les dépendances.
4. Construire l'application (Build APK) et installer le résultat si la compilation réussit.

Configuration : AGP 8.13.2, Kotlin 2.2.20, compileSdk 35, minSdk 26.


## Comparateur de prix ajouté
- Nouvel onglet « Prix » pour tous types de produits.
- Ouverture de Sahel Search pour lancer une comparaison en ligne en Algérie.
- Saisie d'offres relevées dans les magasins physiques ou en ligne.
- Tri des offres saisies et mise en évidence du prix le plus bas.
- Vérification du prix cible.

Limites : cette version ouvre le comparateur web externe mais n'importe pas automatiquement ses résultats dans l'application. Les prix en magasin sont saisis manuellement. Les offres ajoutées sont conservées en mémoire pendant la session uniquement. Vérifier le prix final, le stock, la garantie et la livraison auprès du vendeur.


## Scanner de tickets d'achat ajouté
- Nouvel onglet « Tickets ».
- Sélection d'une photo de ticket depuis la galerie (le bouton Android permet aussi d'ouvrir une source photo si proposée par l'appareil).
- Reconnaissance de texte hors ligne sur l'appareil avec Google ML Kit Text Recognition.
- Détection indicative du commerce, du montant total et d'une catégorie.
- Écran de vérification avant l'ajout d'une dépense dans les opérations.

Limites :
- La version actuelle utilise le sélecteur d'images Android ; la prise de photo directe intégrée avec un viseur caméra dédié n'est pas encore ajoutée.
- La détection du total et de la catégorie est heuristique : l'utilisateur doit vérifier/corriger avant validation.
- Les lignes individuelles des articles ne sont pas encore ventilées automatiquement en sous-achats ; le ticket ajoute pour le moment une dépense globale.
- Les opérations sont encore en mémoire dans cette base prototype et ne sont pas persistées après fermeture.
