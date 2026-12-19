# FFARoles — plugin Paper (v0.13)

Serveur FFA : 8 rôles (Jujutsu Kaisen et Attack on Titan) avec des pouvoirs en 3D, un spawn en vrais blocs avec portail,
une arène carrée de 200 blocs qui se réinitialise toute seule, un kit, et un resource pack obligatoire.
Compatible 1.21.11 à 26.3 (Paper).

## Le spawn (vrais blocs, sans entités 3D)

`/setspawn` (admin) construit le spawn là où tu es ; `/setspawn air 150` le construit 150 blocs au-dessus de toi, en île flottante avec un dessous en roche. La construction prend environ 10 secondes, puis tu es téléporté sur la place d'arrivée.
- **Place d'arrivée** (sud) avec disque doré et lampadaires, **allée dorée** vers le nord entre deux bassins lumineux, jardin de cerisiers et fleurs.
- **8 niches** (4 de chaque côté), une par rôle, avec le sol de la couleur du rôle et une pergola. Dans chaque niche : un **lutrin avec un livre** (clic droit pour lire tous les pouvoirs) et **deux panneaux** (nom, univers, compétences, ultime).
- **Portail** d'obsidienne tout au nord : on entre dedans, on est téléporté **tout de suite** sur une aire d'apparition de l'arène avec un **rôle aléatoire** et le kit.
- Au spawn : pas de dégâts, pas de pouvoirs, blocs protégés (sauf pour les admins). Les joueurs réapparaissent au spawn après une mort. `/spawn` y ramène.
- Pour déplacer le spawn, refais `/setspawn` ailleurs : l'ancien reste en place, retire-le avec WorldEdit si besoin.

## Arène carrée de 200 blocs

`/arena generate [hauteur] [graine]` (admin). Exemples : `/arena generate 200` (sol à la hauteur 200, île flottante avec dessous en roche si rien ne la soutient), `/arena generate 150 12345`.
Muraille avec 4 tours, colisée central, 4 avenues dorées avec torii, 8 aires d'apparition, et 4 quartiers : volcan, cristaux, ruines, jardin de cerisiers.
Il faut au moins **62 blocs** entre le sol de l'arène et le spawn. Bordure du monde : `arena.size` (200) dans config.yml. `/setarena [taille]` change le centre.
**Réinitialisation toutes les 5 minutes** (blocs et eau) avec barre de compte à rebours ; `/arena` affiche l'état, `/arena reset` (admin) force la remise en place.

## Kit à l'entrée de l'arène (tout incassable)

Casque, plastron et bottes en diamant Protection II, pantalon en fer Protection III, épée en diamant Tranchant III, arc Puissance III, 64 flèches, 32 pommes d'or, 3 seaux d'eau, 3 seaux de lave, 5 stacks de blocs (`kit.block`). `/arena kit` (admin) pour tester.

## Les rôles

Chaque rôle : 2 compétences (clic droit, accroupi + clic droit), un ultime (touche F, jauge qui se charge en frappant et en tuant), une aura 3D, un effet 3D à chaque coup et à chaque kill.
- **Gojo** : Rouge et Bleu en orbes à pointes, Violet précédé d'un champ de cubes géants et suivi d'une tour de cristal.
- **Sukuna** : vagues tranchantes en croissant, dash tranchant, Sanctuaire (temple rouge, lames géantes dans le ciel).
- **Megumi** : chiens divins noir et blanc, saut d'ombre, Mahoraga.
- **Nobara** : clous qui marquent, résonance, pluie de clous.
- **Eren** : poing de Titan, régénération, Titan d'attaque. **Livaï** : grappin, tourbillon, frénésie. **Mikasa** : dash, esquive-contre, danse des lames. **Armin** : fumigène, plan stratégique, Titan Colossal.
`/role list` et `/role info <nom>` donnent les détails.

## Resource pack obligatoire (modèles 3D des rôles)

1. Envoie `ffaroles-pack.zip` sur ton dépôt GitHub **tel quel** (dépôt **public**).
2. Lien : `https://raw.githubusercontent.com/<ton pseudo>/<nom du dépôt>/main/ffaroles-pack.zip`
3. Dans `plugins/FFARoles/config.yml`, mets-le dans `resource-pack.url` et redémarre. Laisse `sha1` vide (le plugin connaît l'empreinte : `2aafa4b77ba10f39711a738afaaab887b5f74d9c`).
`mandatory: true` expulse ceux qui refusent (les admins ne sont jamais expulsés).

## Compiler avec GitHub (sans rien installer)

Envoie tous les fichiers de ce dossier sur ton dépôt (dont `.github/workflows/build.yml`). Onglet **Actions**, quand le run est vert, télécharge l'artefact **FFARoles** : il contient le `.jar` à mettre dans `plugins`.

## Ajouter un rôle

Crée une classe qui hérite de `Role` (voir `roles/GojoRole.java`), enregistre-la dans `FFARolesPlugin.onEnable()`. Au maximum 8 niches au spawn.
