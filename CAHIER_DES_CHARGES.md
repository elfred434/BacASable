# Cahier des charges : bac à sable Android

23 déc. 2026 · @peter

## 1. Contexte et objectifs

Le projet est une application Android en Kotlin qui permet d’installer, d’exécuter et d’observer une application suspecte dans un espace séparé des données personnelles. Le nom de travail est « BacASable ».

- **Utilisateur visé :** une personne qui veut essayer un APK douteux, ou un étudiant en cybersécurité qui veut observer son comportement.
- **Objectif 1, isoler :** l’application testée n’accède ni aux fichiers, ni aux contacts, ni aux comptes du profil personnel.
- **Objectif 2, restreindre :** permissions, réseau et exécution sont contrôlables, et coupables en un geste.
- **Objectif 3, observer :** l’utilisateur obtient un rapport lisible sur ce que l’application demande et contacte.
- **Hors périmètre :** antivirus, désinfection du téléphone, root obligatoire, garantie qu’une application est saine.

## 2. Modèle de menace et limites

Le bac à sable protège contre une application indiscrète ou malveillante « ordinaire », pas contre une faille du système Android lui-même.

| Menace | Réponse prévue | Niveau de protection |
| --- | --- | --- |
| Vol de fichiers, contacts, photos du profil personnel | Profil professionnel séparé | Fort, assuré par Android |
| Abus de permissions (caméra, micro, position, SMS) | Refus forcé par le gestionnaire du profil | Fort, à vérifier sur chaque version |
| Envoi de données sur Internet | VPN local limité au profil, coupé par défaut | Moyen |
| Attaque des autres appareils du Wi-Fi | Blocage des adresses locales par le VPN | Moyen |
| Hameçonnage par une fausse interface | Avertissement et marquage des applications testées | Faible |
| Exploitation d’une faille du noyau | Aucune | Nul : le noyau est partagé |

**Règle d’usage :** un vrai logiciel malveillant se teste sur un téléphone dédié, sans SIM, sans compte personnel, sur un réseau isolé. L’application l’affiche au premier lancement.

## 3. Choix d’architecture

La version 1 repose sur le **profil professionnel** d’Android, géré par BacASable lui-même, sans root. C’est le mécanisme des applications Shelter et Island.

*Diagram: La frontière de sécurité est le profil Android (architecture · deux profils Android)*

+ Profil personnel
  + BacASable (interface) · Choix de l'APK, analyse, rapports
  + Vos données · Photos, contacts, comptes
+ Profil professionnel isolé
  + BacASable (gestionnaire) · Permissions, suspension, VPN
  + Application suspecte · Exécutée ici uniquement
+ Noyau Linux d'Android, partagé par les deux profils · Une faille à ce niveau contourne l'isolation
+ BacASable (interface) → BacASable (gestionnaire): pilote
+ BacASable (gestionnaire) → Application suspecte

| Piste | Isolation réelle | Décision |
| --- | --- | --- |
| Profil professionnel (`DevicePolicyManager`) | Oui, comptes et stockage séparés | Retenue |
| Conteneur virtuel dans l’app (type VirtualApp) | Non : l’app invitée partage l’[identité et les permissions de l’hôte](https://arxiv.org/pdf/2010.10639) | Interdite |
| Machine virtuelle Android (AVF) | Oui, mais [API réservées au système](https://android.googlesource.com/platform/packages/modules/Virtualization/%2B/HEAD/libs/framework-virtualization/README.md) ; permission accordable par `adb` pour le développement | Recherche, plus tard |
| `isolatedProcess` | Seulement pour son propre code | Utilisée pour analyser les APK |

Contraintes à accepter : un seul profil professionnel à la fois, et certaines surcouches de fabricants peuvent le bloquer.

## 4. Exigences fonctionnelles

« Must » est obligatoire en version 1, « Should » est souhaité, « Could » vient ensuite.

| ID | Fonction | Priorité |
| --- | --- | --- |
| F1 | Vérifier la compatibilité du téléphone et créer le profil isolé, avec explications | Must |
| F2 | Importer un APK par le sélecteur de fichiers, calculer son SHA-256 | Must |
| F3 | Analyser avant installation : permissions, composants, signature, SDK visé | Must |
| F4 | Installer l’APK dans le profil isolé seulement, jamais dans le profil personnel | Must |
| F5 | Refuser par défaut les permissions sensibles ; signaler celles qu’Android ne permet pas de forcer | Must |
| F6 | Couper le réseau par défaut ; l’autoriser application par application | Must |
| F7 | Geler ou désinstaller l’application testée en un geste | Must |
| F8 | Détruire tout le profil (bouton d’urgence avec confirmation) | Must |
| F9 | Journaliser les domaines et adresses contactés | Should |
| F10 | Calculer un score de risque expliqué règle par règle | Should |
| F11 | Exporter le rapport en JSON et en PDF | Could |
| F12 | Interdire le presse-papiers et le partage entre profils | Should |

## 5. Exigences techniques et non fonctionnelles

**Pile technique**

- Kotlin, Jetpack Compose, Material 3, coroutines et Flow.
- Architecture MVVM en modules : `app`, `core-profile` (DevicePolicyManager), `core-analysis`, `core-network` (VpnService), `core-data` (Room).
- Injection avec Hilt ; `minSdk` 29 (Android 10) proposé, `targetSdk` la dernière version stable.
- Compilation par GitHub Actions, qui produit l’APK à télécharger sur le téléphone.

**Exigences non fonctionnelles**

- **Fermé par défaut :** si le VPN ou une règle échoue, le réseau reste bloqué et l’application testée est gelée.
- **Vie privée :** aucune télémétrie, aucun envoi d’APK ou de rapport sans action de l’utilisateur.
- **APK hostile :** l’analyse tourne dans un processus isolé, avec limites de taille et de temps.
- **Surface réduite :** aucun composant exporté sans nécessité.
- **Langue :** interface en français.
- **Honnêteté :** l’interface ne dit jamais « sûr » ; elle dit « aucun signal détecté ».

**Distribution :** hors Play Store au départ. Google met en place une vérification des développeurs, avec un [parcours avancé](https://android-developers.googleblog.com/2026/03/android-developer-verification.html?hl=en) pour installer les applications non vérifiées.

## 6. Phases, tests et critères d’acceptation

La phase 0 décide si le projet est faisable sur votre téléphone : rien d’autre ne commence avant.

| Phase | Contenu | Terminée quand |
| --- | --- | --- |
| 0. Preuve de faisabilité | Créer le profil, y installer un APK témoin, le geler, détruire le profil | Les quatre actions marchent sur votre téléphone |
| 1. Isolation | F1, F2, F4, F7, F8 | L’APK témoin ne lit aucun fichier ni contact personnel |
| 2. Contrôle | F5, F6, F12 | Permissions refusées et zéro connexion sortante par défaut |
| 3. Analyse | F3, F10 | Le rapport correspond au manifeste de l’APK témoin |
| 4. Observation | F9, F11 | Les domaines appelés par l’APK témoin figurent au journal |
| 5. Durcissement | Tests, revue de sécurité, documentation | Tous les tests passent, limites affichées dans l’app |

**APK témoins :** écrivez vos propres applications inoffensives qui tentent de lire les contacts, d’ouvrir une connexion, d’accéder au stockage et de rester en arrière-plan. Aucun vrai logiciel malveillant n’est nécessaire pour valider la version 1.

**À confirmer en phase 0 :** installation silencieuse dans le profil (sinon, confirmation manuelle), journal réseau, et comportement de la surcouche du fabricant.

## 7. Travailler avec le mode agent d’Arena

Connectez un dépôt GitHub au [mode agent](https://help.arena.ai/articles/5432423882-how-to-use-agent-mode) : l’agent y travaille sur une branche et ouvre une pull request. Son aide ne dit pas s’il peut compiler pour Android, d’où la compilation par GitHub Actions.

1. Créez un dépôt GitHub vide et connectez-le à l’agent.
2. Exportez ce document en Markdown ou en PDF et joignez-le.
3. Envoyez le message ci-dessous, puis avancez une phase à la fois.
4. Installez l’APK sur le téléphone, testez, renvoyez les erreurs exactes.
5. Fusionnez seulement après le test : après fusion ou fermeture de la pull request, la session ne peut plus pousser de code.

```text
Tu es développeur Android senior (Kotlin, sécurité mobile). Le cahier des charges joint
décrit une application défensive : un bac à sable fondé sur le profil professionnel Android.

Règles :
- Commence par la phase 0 uniquement, puis arrête-toi et attends mon retour.
- N'utilise pas de conteneur virtuel de type VirtualApp.
- Je n'ai qu'un téléphone Android : configure GitHub Actions pour compiler un APK debug
  téléchargeable, et vérifie que le build réussit avant d'annoncer que c'est fini.
- Si une API Android ne permet pas une exigence, dis-le avec la source, ne la simule pas.
- Crée aussi les APK témoins inoffensifs de la section 6.
- Écris un README en français avec les étapes de test sur le téléphone.
```

Ne mettez aucun mot de passe, clé de signature ou APK suspect dans la session.
