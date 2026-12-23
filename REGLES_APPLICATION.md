# Règles de développement et de mise à jour de l'application

## 1. Principe obligatoire

Toute modification de l'application doit passer par GitHub Actions.

- Aucun test requis ne doit être exécuté uniquement sur une machine locale.
- Aucun APK utilisé pour une validation, une distribution interne ou une mise en production ne doit être construit manuellement.
- Chaque génération d'APK doit être reproductible depuis une branche, une pull request ou une balise GitHub.
- Tout échec bloquant dans le workflow CI empêche la fusion ou la publication.

## 2. GitHub Actions

Avant toute fusion sur la branche principale, GitHub Actions doit au minimum exécuter :

1. les vérifications statiques et le formatage;
2. les tests unitaires;
3. les tests d'intégration applicables;
4. les tests métier liés aux sommes, soldes et opérations financières;
5. la compilation de l'application;
6. la génération d'un APK;
7. les contrôles de sécurité essentiels;
8. les tests d'installation et de mise à niveau de l'APK sur Android.

Les résultats des tests doivent être conservés comme artefacts du workflow. Les APK de test peuvent être nommés avec le numéro de build, le commit et la version.

Un workflow de release distinct doit être utilisé pour les APK destinés à la distribution. Il doit vérifier que la balise et le numéro de version sont valides, produire une sortie signée et publier uniquement après approbation.

## 3. Création et protection des clés — avant la phase 0

Toutes les clés nécessaires doivent être créées, testées et sauvegardées avant tout développement de phase 0 ou toute première construction publiée.

### 3.1 Identité Android immuable

Avant le premier build distribuable, définir et verrouiller :

- l'identifiant unique du paquet Android, par exemple `com.organisation.application`;
- une clé de signature de release Android;
- si la publication passe par Google Play, une clé de téléversement distincte de la clé de signature Play App Signing;
- l'alias de clé, les mots de passe du keystore et les versions d'autorité de certification.

Le paquet Android et la stratégie de signature ne doivent jamais changer dans une même ligne de mise à jour.

### 3.2 Stockage des secrets

Les secrets suivants sont à maintenir dans les secrets GitHub protégés ou dans un environnement GitHub approuvé :

- `ANDROID_KEYSTORE_BASE64`;
- `ANDROID_KEYSTORE_PASSWORD`;
- `ANDROID_KEY_PASSWORD`;
- `ANDROID_KEY_ALIAS`;
- `ANDROID_PACKAGE_NAME`;
- la clé publique des mises à jour OTA ou de mise à jour alternative, si cette fonction est utilisée;
- les identifiants de distribution nécessaires.

La clé privée OTA, la clé de signature Android, les mots de passe du keystore et les certificats privés ne doivent jamais être envoyés dans le dépôt, les journaux GitHub Actions, les APK ou une issue.

Les fichiers keystore `.jks` ou `.keystore` doivent être conservés en plusieurs sauvegardes chiffrées hors du dépôt. Chaque sauvegarde doit avoir un propriétaire identifié, une rotation documentée et une procédure de récupération.

### 3.3 Invariants de mise à jour

Pour empêcher les mises à jour en conflit :

- le `applicationId` reste identique pour toute la durée de vie du produit;
- le certificat de signature reste identique sauf migration explicitement planifiée;
- `versionCode` augmente strictement à chaque APK distribué;
- `versionName` suit une règle documentée et correspond au contenu publié;
- les nouvelles mises à jour vérifient leur signature avec la même clé publique;
- les mises à jour OTA ne peuvent pas contourner la signature Android;
- une migration depuis une autre signature nécessite un nouveau paquet ou une procédure séparée validée avant publication;
- chaque build vérifie son paquet, son certificat, sa version et son somme de contrôle avant publication.

## 4. Gestion fiable de l'argent

Toute règle financière doit utiliser :

- des entiers représentant la plus petite unité de monnaie, par exemple les centimes;
- une devise explicite sur chaque montant;
- des opérations atomiques;
- des transactions enregistrées et immuables;
- des identifiants d'opération uniques pour éviter les doubles applications;
- des soldes calculés ou vérifiés depuis le journal des transactions;
- des arrondis déterministes sans virgule flottante;
- des contrôles d'autorisation avant toute modification de solde;
- des journaux d'audit avec date, utilisateur, opération, montant, devise et résultat.

Les tests financiers doivent couvrir au minimum :

- ajout et retrait;
- solde insuffisant;
- opération répétée;
- annulation et remboursement;
- concurrence;
- montant nul, négatif ou hors limites;
- changement de devise;
- arrondi;
- incohérence volontaire entre journal et solde;
- perte ou reprise de connexion pendant une opération.

Une opération déjà appliquée doit retourner le même résultat sans créer une seconde transaction.

## 5. Qualité et sécurité des build

- Aucun secret ne doit apparaître dans le code, les logs, les captures ou les artefacts.
- Les dépendances doivent être verrouillées ou résolues depuis un registre vérifiable.
- Chaque release doit produire un résumé de build contenant la version, le commit, le nom du workflow, les résultats de tests, le sha256 de l'APK et la date UTC.
- Les artefacts non fiables doivent expirer selon une durée courte.
- Les environnements de release doivent exiger une revue humaine ou une règle de protection.
- Une mise à jour ne doit jamais devenir la source par défaut tant que sa signature, sa compatibilité et ses tests ne sont pas validés.

## 6. Procédure de release

Avant une release :

1. vérifier que tous les secrets requis existent;
2. vérifier que les clés sont celles prévues;
3. exécuter les tests sur GitHub Actions;
4. générer l'APK signé avec GitHub Actions;
5. contrôler son identité de paquet, sa signature, sa version et son sha256;
6. tester une installation propre et une mise à niveau depuis la version précédente;
7. obtenir l'approbation de release;
8. publier puis surveiller les erreurs et les anomalies financières;

Toute mise à niveau critique doit avoir un plan de retour arrière. Une clé perdue ou suspectée doit être remplacée uniquement avec une procédure de migration documentée avant toute nouvelle publication.
