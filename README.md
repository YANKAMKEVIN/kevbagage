# Coffre du taxi-brousse (kevbagage)

Casse-tête de rangement au départ du taxi-brousse. Tonton Bouc, le chauffeur, doit partir avec tout
le monde : valises, sacs, régimes de bananes, nattes roulées, cartons, colis fragiles, poulets et bidons.
Chaque bagage est un polyomino qu'on fait glisser du trottoir dans le coffre (vu en coupe) ou sur la
galerie du toit, et qu'on tourne d'un toucher. Il faut tout caser, sans laisser un trou.

Trois règles de placement entrent l'une après l'autre : le **colis fragile** voyage tout en haut (rien
au-dessus de lui), le **poulet** contre une fenêtre du coffre, le **bidon lourd** posé sur le plancher
du coffre (jamais sur le toit).

« Coffre du taxi-brousse » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevbagage/releases/latest/download/kevbagage.apk)

## Le parti pris

- aucune publicité, aucun achat, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- un fantôme montre la pose avant de lâcher : coche et contour plein si elle tient, hachures rouges,
  tirets et croix sinon, et le bandeau dit quelle règle bloque ;
- annuler, l'indice et recommencer sont gratuits et sans limite ; l'indice explique son raisonnement
  (« ce recoin n'accepte que lui », « les gros d'abord », « le coin le plus serré ») sans jouer à ta place ;
- une impasse est signalée dès qu'elle se crée (solveur en tâche de fond), un échec s'annule d'un toucher ;
- la couleur n'est jamais seule : chaque allure de bagage porte son symbole (verre à pied, tête de poulet,
  poids), les fenêtres ont leurs reflets, et la palette est testée pour les trois daltonismes.

Contenu : 60 niveaux en 6 étapes, générés puis figés et tous vérifiés par le solveur (les quatre premiers,
faits main, apprennent les gestes un par un : glisser, tourner, annuler, la galerie), puis une route sans
fin générée hors du fil principal ; un tampon au carnet toutes les 10 victoires, des nouveautés annoncées
à l'avance (fragiles, poulets, bidons, grosses malles), et un chargement du jour qui fait grandir une série.

## Le moteur

- **Plateau** : le taxi vu de côté, en lignes de caractères (`G` galerie, `C` coffre, `W` coffre contre
  la fenêtre, `.` hors chargement), au plus 64 cases (un `Long` par grille).
- **Solveur** : couverture exacte, case la plus contrainte d'abord, bagages identiques comptés une
  fois, mémoire des positions perdantes, budget de nœuds. Il compte aussi les solutions.
- **Générateur** : découpe aléatoire du taxi en morceaux (en partant du recoin le plus enfermé), puis
  règles distribuées aux morceaux qui peuvent les porter, rotation de départ et ordre mélangés.
  Hasard reproductible (`Mulberry32`), 300 essais au plus.
- **Difficulté** : taux de victoire d'un « joueur pressé » (il remplit toujours la case la plus serrée
  au hasard) ; l'outil `FigerNiveaux` choisit les niveaux de la route sur une courbe cible et les fige
  dans `CampaignData.kt` (`KEV_FIGER=1 ./gradlew :core:jvmTest --tests '*FigerNiveaux*'`).

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur, générateur, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Tous les niveaux sont vérifiés gagnables par le solveur dans les tests.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, générateur, campagne, sauvegarde, scène, palette)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
