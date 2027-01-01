# FreeBuildStick

Debug stick utilisable en survie sur un serveur Paper, qui respecte les plugins de protection.
Il ne marche que dans une zone (claim, plot, île ou région) où le joueur peut construire.

## Utilisation

- Clic gauche : choisir la propriété à modifier
- Clic droit : valeur suivante (accroupi : valeur précédente)
- Accroupi + clic gauche : libérer un bloc figé

Blocs modifiables : barrières, vitres, murs, escaliers, blocs de champignon, piliers et terre cuite émaillée.
La liste se règle dans `config.yml`.

## Commandes

| Commande | Permission |
|---|---|
| `/fbstick` : obtenir un debug stick | `freebuildstick.use` |
| `/fbstick give [joueur]`, `info`, `reload` | `freebuildstick.admin` |

Les OP ont ces deux permissions de base.
`freebuildstick.bypass` rend le debug stick normal de Minecraft, **sans aucune protection**. Personne ne l'a de base.

## Flag `debug-stick`

| Plugin | De base | Réglage | Permission du joueur |
|---|---|---|---|
| WorldGuard | désactivé | `/rg flag <région> debug-stick allow` | celles de WorldGuard |
| RedProtect | activé | menu `/rp flag` | `redprotect.flag.debug-stick` |
| PlotSquared | activé | `/plot flag set debug-stick <true/false>` | `plots.set.flag.debug-stick` (et `.true` / `.false`) |
| BentoBox (BSkyBlock) | activé | `/island settings`, onglet Settings | |

Dans WorldGuard, `deny` bloque le stick même dans un claim placé dans la région. `__global__` ne compte pas comme une zone.

Les modifications sont enregistrées dans CoreProtect s'il est installé.

## Versions testées

- Paper 26.3 : WorldGuard, RedProtect, PlotSquared, BSkyBlock et CoreProtect
- Paper 26.4.1 : les mêmes, avec WorldGuard 7.0.22 et FastAsyncWorldEdit 2.16.4-SNAPSHOT (la 2.15.5 ne démarre pas sur cette version)

## Compiler

Java 21 ou plus récent et Maven :

```
mvn package
```

Le fichier à installer est dans `target/`.
