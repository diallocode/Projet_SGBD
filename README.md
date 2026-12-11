# Projet mini-SGBD — des opérateurs relationnels aux accès disque indexés

**Binôme :** [NOM Prénom 1] — [NOM Prénom 2]
**Langage :** Java (package `bd`), sources dans `src/bd/`

Ce document décrit comment compiler et exécuter le projet, les choix de conception, les résultats des expériences, les réponses aux questions de synthèse du sujet, les limites connues et l'usage qui a été fait de l'IA.

---

## 1. Contenu du projet

| Classe | Étape | Rôle |
|---|---|---|
| `Operateur` | fournie, **modifiée** | Interface commune `open()` / `next()` / `close()` |
| `Tuple`, `TableMemoire`, `FullScanTableMemoire`, `FiltreEgalite` | fournies | Tuple d'entiers, table en mémoire, scan mémoire, filtre d'égalité |
| `Projection` | 1 | Ne garde que certains attributs, dans l'ordre demandé, doublons conservés |
| `JointureDoubleBoucle` | 2 | Équi-jointure par boucles imbriquées |
| `TableDisque` | 3 | Création du fichier binaire, écriture des tuples, métadonnées |
| `FullScanDisque` | 3 | Parcours séquentiel d'une `TableDisque` (implémente `Operateur`) |
| `TamponTuples`, `FullScanDisque_4` | 4 | Lecture par blocs et trois compteurs |
| `IndexHachage` | 5 | Index par hachage en mémoire sur un attribut |
| `JointureIndex` | 6 | Jointure qui utilise l'index de la relation de droite |
| `Main1` | tous | Exemples d'exécution des opérateurs |
| `Experiences` | tests et mesures | Tests des cas limites et expériences des étapes 4 et 6 |

**Modification de l'interface `Operateur`.** Les lectures sur fichier peuvent échouer, donc `next()` déclare `throws IOException` et `open()` déclare `throws FileNotFoundException`. `close()` n'a pas changé. Conséquence : le code appelant (`Main1`, `Projection`, `FiltreEgalite`, `JointureDoubleBoucle`) doit propager ou traiter ces exceptions. `FullScanDisque_4` et `JointureIndex` les traitent en interne et n'en exposent aucune.

---

## 2. Compilation et exécution

Prérequis : un JDK (les tests et mesures ont été faits avec OpenJDK 21).

```bash
# depuis la racine du projet (le dossier qui contient src/)
mkdir -p out
javac -d out $(find src -name "*.java")

# exemples d'exécution de tous les opérateurs
java -cp out bd.Main1

# tests des cas limites + expériences des étapes 4 et 6
java -cp out bd.Experiences
```

Avec IntelliJ ou VS Code : ouvrir le projet, puis lancer `bd.Main1` (ou `bd.Experiences`).

Les programmes créent des fichiers dans le répertoire courant : `fichier` et `fichier_2` pour `Main1` ; `t_*`, `exp_*`, `j_*` pour `Experiences`. Ils peuvent être supprimés sans risque et sont réécrits à chaque exécution.

---

## 3. Exemples d'exécution

Les tables étant générées par `randomize`, les valeurs changent à chaque exécution. La structure des résultats, elle, est stable.

**Plan d'exécution affiché par `toString()` (étape de départ) :**

```
FiltreEgalite(FiltreEgalite(FullScan(Table 0), ATT2=5), ATT3=4)
```

**Jointure double boucle** (colonne 3 de la gauche = colonne 1 de la droite). Les attributs gauches viennent en premier, puis les droits :

```
A0 : 8 A1 : 4 A2 : 1 A3 : 2 A4 : 0 A5 : 1 A6 : 2 A7 : 5 A8 : 5 A9 : 1
```

Ici `A3 = 2` (tuple gauche) est égal à `A6 = 2`, qui est l'attribut `A1` du tuple droit.

**Jointure sur un cas écrit à la main** (clés répétées des deux côtés, clé sans correspondance), jointure sur la colonne 0 :

- Table gauche, tuples `(clé, id)` : `(1, 10)`, `(2, 11)`, `(2, 12)`, `(3, 13)`
- Table droite, tuples `(clé, id)` : `(2, 20)`, `(2, 21)`, `(5, 22)`
- Résultat attendu (4 tuples, dans cet ordre) : `(2, 11, 2, 20)`, `(2, 11, 2, 21)`, `(2, 12, 2, 20)`, `(2, 12, 2, 21)`

La clé 1 et la clé 3 n'ont pas de partenaire à droite, la clé 5 n'en a pas à gauche, et la clé 2 est répétée des deux côtés. Ce résultat exact est vérifié par `Experiences`, pour la double boucle et pour la jointure indexée.

**Lecture par blocs** (10 tuples, tampon de 3 tuples) :

```
Appels a next : 11, Tuples : 10, Blocs : 4
```

**Index sur l'attribut 2** d'une table disque de 10 tuples (la clé est la valeur, la liste contient les numéros de tuples) :

```
0 -> [1, 4, 7]
1 -> [2]
2 -> [3]
4 -> [0]
6 -> [5]
8 -> [6]
9 -> [8, 9]
```

La somme des tailles des listes vaut 10, soit le nombre de tuples de la table. Les valeurs 3, 5 et 7 n'apparaissent pas dans l'attribut indexé, donc elles n'ont pas d'entrée.

---

## 4. Format de fichier et classe `TableDisque`

### Format

- Chaque attribut est un `int` Java écrit en binaire sur **4 octets** (`DataOutputStream.writeInt`, gros-boutiste).
- Les tuples sont écrits les uns à la suite des autres, **sans séparateur ni en-tête**.
- Tous les tuples d'une table ont le même nombre d'attributs `A`, donc la même taille : `4 × A` octets.
- Le tuple numéro `i` (à partir de 0) commence à l'octet `offset(i) = i × A × 4`.
- Le nombre d'attributs `A` n'est **pas** dans le fichier : il est passé au constructeur de `TableDisque`.
- Le nombre de tuples n'est pas dans le fichier non plus : `TableDisque` le garde dans un champ.

Exemple : 10 tuples de 5 attributs donnent un fichier de 10 × 5 × 4 = **200 octets** (vérifié par les tests).

### `TableDisque`

| Méthode | Rôle |
|---|---|
| `TableDisque(String name, int nbAtt)` | Mémorise le nom du fichier et le nombre d'attributs. Ne touche pas au fichier. |
| `randomize(int nbTuples)` | **Crée** le fichier (ou l'écrase), y écrit `nbTuples` tuples aléatoires (valeurs de 0 à 9) et met à jour le compteur de tuples. Le flux est vidé et fermé à la fin (`try-with-resources`), donc même 0 tuple crée un fichier vide. |
| `getnbAtt()`, `getName()`, `getnbTuples()` | Accesseurs utilisés par les scans et l'index. Les champs restent privés. |

**Choix d'API.** Écriture : `DataOutputStream` sur `BufferedOutputStream` sur `FileOutputStream`. L'écriture est purement séquentielle, le tampon évite un appel système par entier, et `writeInt` garantit les 4 octets par attribut. Lecture séquentielle (`FullScanDisque`) : la pile équivalente `DataInputStream` / `BufferedInputStream` / `FileInputStream`. Lecture à une position donnée (`JointureIndex`) : `RandomAccessFile`, parce qu'il offre `seek(position)`, ce qu'un flux séquentiel ne permet pas.

---

## 5. Tests réalisés

`Experiences` exécute 31 vérifications automatiques, toutes réussies :

- **Stockage disque :** fichier vide (le fichier existe, 0 octet, le premier `next()` renvoie `null`), 1 tuple, 10 tuples ; tuples relus identiques aux octets écrits ; second parcours identique au premier après réouverture.
- **Lecture par blocs :** mêmes tuples que `FullScanDisque` pour des tailles de bloc de 1, 2, 3, 7, 10 et 50 ; `blocs = ⌈N/T⌉`, `tuples = N`, `appels à next = N + 1` ; fichier vide ; compteurs remis à zéro à la réouverture.
- **Projection :** ordre des attributs demandé, doublons conservés, fonctionnement sur une source disque sans rien changer.
- **Jointure double boucle :** clés répétées, clés sans correspondance, gauche `[1, 2]` contre droite `[2]` (premier tuple gauche sans partenaire), table gauche vide, table droite vide, aucune correspondance.
- **Index :** somme des tailles des listes égale au nombre de tuples, chaque position retournée pointe un tuple de la bonne valeur, valeur présente plusieurs fois (même nombre qu'un `FiltreEgalite`), valeur absente (liste vide et non `null`), table vide, reconstruction sans doublons.
- **Jointure avec index :** mêmes cas limites que la double boucle, plus égalité exacte avec la double boucle sur disque (mêmes tuples, même ordre).

Pour les tables disque écrites à la main (données choisies pour tester les cas limites), `Experiences` renseigne le compteur de tuples par réflexion, à cause de la limite de `TableDisque` décrite en section 9.

---

## 6. Expérience de l'étape 4 : taille des blocs

**Protocole.** Table de 10 000 tuples de 5 attributs (200 000 octets). Pour chaque taille de bloc, 5 parcours complets de chauffe puis 15 parcours chronométrés ; on affiche la médiane. Les compteurs sont déterministes, les temps dépendent de la machine.

| Tuples par bloc | Appels à `next()` | Tuples reconstruits | Blocs chargés | Blocs attendus | Temps médian (ms) |
|---:|---:|---:|---:|---:|---:|
| 1 | 10 001 | 10 000 | **10 000** | 10 000 | 3,37 |
| 10 | 10 001 | 10 000 | **1 000** | 1 000 | 2,16 |
| 100 | 10 001 | 10 000 | **100** | 100 | 3,73 |
| 500 | 10 001 | 10 000 | **20** | 20 | 2,29 |

Référence, `FullScanDisque` de l'étape 3 (sans tampon applicatif) : 1,63 ms.

**Pour aller plus loin (volume 10 fois plus grand).** Même protocole sur 100 000 tuples (2 Mo) :

| Tuples par bloc | Blocs chargés | Temps médian (ms) |
|---:|---:|---:|
| 1 | 100 000 | 26,9 |
| 10 | 10 000 | 28,9 |
| 100 | 1 000 | 27,1 |
| 500 | 200 | 25,7 |

Référence sans tampon applicatif : 17,3 ms.

### Interprétation

1. **Les compteurs confirment le modèle.** Les appels à `next()` (N + 1) et les tuples reconstruits (N) ne dépendent pas de la taille du bloc. Seul le nombre de blocs chargés change, et il suit exactement `⌈N / T⌉` : il est divisé par 10 puis par 100 puis par 500 environ.
2. **Le temps d'exécution, lui, ne diminue pas de façon régulière.** Les écarts entre configurations (de l'ordre de 1 ms sur 10 000 tuples) sont du même ordre que la variation d'une mesure à l'autre, et la version sans tampon applicatif est même la plus rapide. Nous ne prétendons donc pas que le bloc accélère notre parcours.
3. **Pourquoi.** Notre compteur mesure les chargements faits *par notre opérateur*, pas les accès physiques au disque, comme le précise le sujet. Plusieurs mécanismes masquent l'effet des blocs sur le temps :
   - le flux de lecture est enveloppé dans un `BufferedInputStream` qui lit déjà par paquets de 8 Ko, quelle que soit la taille de notre tampon ;
   - le fichier est petit et reste dans le cache du système d'exploitation ;
   - le coût dominant est le même pour toutes les configurations : décoder 5 × N entiers et allouer N objets `Tuple` ;
   - notre tampon ajoute un coût (copie dans un `Vector`, `remove(0)` qui décale les éléments restants).
4. **Ce que le bloc apporte dans un vrai SGBD.** Chaque chargement correspond à un accès au disque, avec un coût fixe (positionnement) qui est partagé entre les `T` tuples du bloc. Réduire le nombre de chargements réduit donc le coût d'entrées-sorties. Notre mesure du nombre de blocs est la bonne image de ce gain potentiel, mais notre mesure du temps n'est pas en mesure de le montrer sur un petit fichier mis en cache.
5. **Prévision.** Pour une table de 10 000 tuples, passer le bloc de 100 à 1 000 tuples fait passer le nombre de blocs de 100 à 10, sans changer le nombre de tuples reconstruits.

---

## 7. Index par hachage et jointure indexée

### Principe de l'index (étape 5)

`IndexHachage` associe à chaque valeur de l'attribut indexé la **liste des numéros de tuples** qui contiennent cette valeur :

```java
HashMap<Integer, List<Integer>> map;   // valeur de l'attribut -> numéros de tuples
```

- **Construction (`index()`)** : un seul parcours de la table avec un `FullScanDisque`. Un compteur donne le numéro du tuple courant, puisque les tuples arrivent dans l'ordre du fichier. Pour chacun, on lit la valeur de l'attribut indexé et on ajoute le numéro à la liste de cette valeur (créée si c'est la première fois). La map est vidée au début, donc on peut reconstruire l'index sans doublons.
- **Recherche (`rechercheParEgalite(v)`)** : renvoie la liste des positions, ou une **liste vide** (jamais `null`) si la valeur est absente.
- **Représentation des positions** : numéro de tuple, utilisé partout de la même façon. L'offset en octets se déduit par `numéro × A × 4` (calculé en `long`).
- **Le hachage** : c'est la clé (la valeur de l'attribut) qui est hachée par le `HashMap` de Java. Le résultat désigne une case d'un tableau interne, ce qui donne un accès en temps constant en moyenne, sans parcourir les clés.

### Principe de la jointure indexée (étape 6)

`JointureIndex(TableDisque t, Operateur opg, IndexHachage indexDroite, int colGauche)` joint un opérateur de gauche avec la table de droite `t` grâce à l'index construit sur la colonne de jointure de `t` :

1. lire un tuple gauche (relation externe) ;
2. lire la valeur de sa colonne de jointure ;
3. demander à l'index la liste des positions des tuples droits de même valeur ;
4. pour chaque position, `seek(position × A × 4)` dans le fichier de `t`, puis lire les `A` entiers ;
5. renvoyer le tuple concaténé (attributs gauches puis droits).

L'opérateur garde trois informations entre deux appels à `next()` : le tuple gauche courant, la liste de positions et l'indice de la prochaine position. Un tuple gauche sans correspondance est simplement sauté ; `null` n'est renvoyé que lorsque la gauche est épuisée.

**Différence avec la double boucle.** La double boucle relit toute la table de droite pour chaque tuple gauche (`Ng × Nd` comparaisons). La jointure indexée ne relit que les tuples de droite qui correspondent, grâce à l'index.

### Résultats

Tables de 2 000 tuples de chaque côté, 3 attributs. Médiane de 3 exécutions pour les jointures, de 5 pour la construction. La jointure indexée donne exactement les mêmes tuples dans le même ordre que la double boucle (vérifié).

| Scénario | Résultats | Double boucle (ms) | Construction de l'index (ms) | Jointure indexée, hors construction (ms) |
|---|---:|---:|---:|---:|
| Clés de 0 à 9 (**peu sélectif**) | 399 779 | 412,8 | 0,6 | 557,2 |
| Clés de 0 à 999 (**sélectif**) | 3 950 | 389,2 | 1,0 | 7,1 |

| Scénario | Comparaisons de la double boucle | Tuples droits relus par la jointure indexée |
|---|---:|---:|
| Clés de 0 à 9 | 4 000 000 | 399 779 |
| Clés de 0 à 999 | 4 000 000 | 3 950 |

### Interprétation

- **Quand les clés sont sélectives**, l'index est très avantageux : on relit 3 950 tuples au lieu de faire 4 000 000 comparaisons, et le temps est divisé par environ 55 (7,1 ms contre 389,2 ms), ou par environ 48 en incluant la construction de l'index (8,1 ms).
- **Quand les clés ne sont pas sélectives** (nos données de test, de 0 à 9, donnent en moyenne 200 correspondances par tuple gauche), l'index perd son intérêt : le résultat est énorme (près de 400 000 tuples) et il faut relire chaque tuple droit apparié par un accès aléatoire. La jointure indexée est alors plus lente que la double boucle (557 ms contre 413 ms). Explication probable, que nous n'avons pas isolée par une mesure dédiée : `RandomAccessFile` n'est pas tamponné, donc chaque tuple relu coûte un `seek` puis des lectures très fines (`readInt` lit 4 octets un par un, soit 12 lectures pour un tuple de 3 attributs), alors que la double boucle lit en séquence avec un tampon.
- **L'index ne garantit donc pas que la jointure est plus rapide**, comme le dit le sujet : cela dépend de la sélectivité, de la taille des tables et du coût de construction.

---

## 8. Réponses aux questions de synthèse

**1. Quel est le rôle de `open()`, `next()` et `close()` dans l'architecture en flux ?**
Un opérateur est un flux de tuples qu'on tire à la demande. `open()` initialise l'exécution : il remet les curseurs à zéro, ouvre les ressources (par exemple le fichier) et propage l'ouverture à la source. `next()` renvoie le tuple suivant, ou `null` lorsque le flux est épuisé ; il ne calcule que ce qu'il faut pour un tuple. `close()` libère les ressources et propage la fermeture. Comme `null` signifie « fin du flux », un opérateur ne doit jamais le renvoyer pour dire « pas de résultat pour ce tuple » : c'est ce qui a motivé la boucle englobante de la jointure. Il n'existe pas de `rewind()` : pour reparcourir une source, on la ferme puis on la rouvre.

**2. Pourquoi un filtre ou une projection peut-il fonctionner sans connaître le type de stockage de sa source ?**
Parce qu'il ne consomme que l'interface `Operateur` : il appelle `next()` et reçoit des `Tuple`. Le `Vector` de la table mémoire et le fichier binaire sont cachés dans la source (`FullScanTableMemoire` ou `FullScanDisque`). Nous l'avons vérifié : `Projection` et `FiltreEgalite` fonctionnent sur `FullScanDisque` sans aucune modification.

**3. Quel est le principe et le coût d'une jointure par double boucle ?**
Pour chaque tuple gauche, on parcourt entièrement la source droite (fermée puis rouverte) et on produit un tuple concaténé pour chaque paire dont les attributs de jointure sont égaux. Pour `Ng` et `Nd` tuples, la droite est parcourue `Ng` fois et on fait `Ng × Nd` comparaisons (4 000 000 pour 2 000 × 2 000). Sur disque, cela représente `Ng` parcours complets du fichier droit. La mémoire utilisée reste constante : un tuple gauche et un tuple droit.

**4. Quelle différence faites-vous entre un appel à `next()`, le décodage d'un tuple et le chargement d'un bloc ?**
Ce sont trois événements distincts, comptés séparément. Un **appel à `next()`** est une demande du consommateur : il y en a `N + 1` pour `N` tuples (le dernier renvoie `null`). Le **décodage** (ou reconstruction) d'un tuple transforme `4 × A` octets lus dans le fichier en un objet `Tuple` : il y en a exactement `N`, quelle que soit la taille du bloc. Le **chargement d'un bloc** remplit le tampon avec jusqu'à `T` tuples d'un coup : il y en a `⌈N / T⌉`. Exemple mesuré avec `N = 10` et `T = 3` : 11 appels, 10 tuples, 4 blocs.

**5. Pourquoi le regroupement de plusieurs tuples dans un bloc réduit-il le nombre de chargements ?**
Parce qu'un chargement ramène `T` tuples au lieu d'un : `N` tuples demandent `⌈N / T⌉` chargements au lieu de `N`. Les `T − 1` appels suivants à `next()` sont servis depuis le tampon, sans nouveau chargement. Dans un SGBD, un chargement est un accès au disque dont le coût fixe est partagé par les `T` tuples du bloc. Dans notre expérience, le nombre de chargements diminue bien (10 000, 1 000, 100, 20), mais le temps mesuré ne suit pas, pour les raisons données en section 6.

**6. Que représente exactement le compteur de blocs de votre implémentation ?**
Le nombre de fois où `FullScanDisque_4` a rempli son tampon avec au moins un tuple. Il est incrémenté **uniquement** lors du chargement d'un nouveau groupe de tuples, pas lorsque `next()` sert un tuple déjà présent dans le tampon, et il est remis à zéro dans `open()`. Le dernier bloc peut contenir moins de `T` tuples. Ce compteur mesure les chargements réalisés par notre opérateur, **pas les accès physiques au disque** : le système d'exploitation et le `BufferedInputStream` peuvent regrouper ou éviter des lectures.

**7. Comment un index par hachage permet-il de retrouver les positions des tuples correspondant à une clé ?**
L'index est une table de hachage dont la clé est la valeur de l'attribut indexé et dont la valeur est la liste des numéros de tuples qui la contiennent. Il se construit en un seul parcours de la table. Pour une recherche, la fonction de hachage appliquée à la clé désigne directement la case contenant la liste, sans parcourir la table ni les autres clés (temps constant en moyenne). On obtient les positions, puis le fichier donne chaque tuple par `seek(numéro × A × 4)`, car tous les tuples ont la même taille. Une valeur absente renvoie une liste vide.

**8. Pourquoi faut-il tenir compte du coût de construction de l'index ?**
Parce que l'index n'existe pas gratuitement : le construire coûte un parcours complet de la table (`Nd` tuples décodés), de la mémoire (une liste d'entiers par valeur) et il faut le reconstruire si la table change. Pour une seule recherche, construire l'index puis chercher coûte plus qu'un simple parcours avec filtre. L'index n'est rentable que si ce coût est amorti par de nombreuses recherches, par exemple une jointure avec beaucoup de tuples gauches. Dans nos mesures le coût de construction est faible (de 0,6 à 1 ms pour 2 000 tuples) devant le gain d'une jointure sélective (environ 380 ms économisées), mais il compte dans l'analyse, et il ne suffit pas à rendre l'index utile quand les clés ne sont pas sélectives.

---

## 9. Limites de notre implémentation

**Stockage**
- Le nombre de tuples de `TableDisque` est un compteur **en mémoire**, qui n'est pas dans le fichier. Deux conséquences : `randomize` ne le remet pas à zéro (un test montre que `randomize(10)` puis `randomize(5)` donne `getnbTuples() = 15` alors que le fichier contient 5 tuples), et une `TableDisque` créée sur un fichier déjà présent croit qu'il est vide. Une amélioration simple consiste à le calculer à partir de la taille du fichier : `new File(name).length() / (4L * nbAtt)`.
- Seuls des `int` sont stockés ; les valeurs générées par `randomize` vont de 0 à 9, ce qui rend les clés très peu sélectives.
- Si `open()` est appelé deux fois sans `close()`, le premier flux de `FullScanDisque` est perdu sans être fermé. Dans nos programmes, chaque `open()` est suivi d'un `close()`.
- `FullScanDisque.open()` déclare `FileNotFoundException`, mais l'enveloppe en réalité dans une `RuntimeException`.

**Lecture par blocs**
- Le `BufferedInputStream` interne fait déjà de la lecture par paquets de 8 Ko, ce qui atténue l'effet de notre tampon sur le temps d'exécution.
- `TamponTuples` utilise `Vector.remove(0)`, qui décale tous les éléments restants : coût proportionnel à la taille du bloc par tuple servi.
- Dans `FullScanDisque_4`, une erreur d'entrée-sortie est seulement affichée (`printStackTrace`) : un fichier tronqué donnerait une fin de flux silencieuse.
- Le compteur de blocs ne reflète pas les accès physiques réels (cache du système d'exploitation).

**Index et jointure indexée**
- L'index est **en mémoire**, sur un seul attribut, avec des clés entières. Il est figé : si la table est réécrite, il devient faux et doit être reconstruit.
- Les positions sont stockées comme `Integer` (numéros de tuples) au lieu de `Long` : limite d'environ 2 milliards de tuples. L'offset est bien calculé en `long`.
- `rechercheParEgalite` renvoie la liste interne de l'index, pas une copie : un appelant pourrait la modifier.
- `JointureIndex` ne vérifie pas que l'index porte bien sur la colonne de jointure de la table de droite (la colonne droite est implicite) ni que l'index correspond à la table.
- Chaque tuple droit relu coûte un `seek` plus des lectures non tamponnées, ce qui rend la jointure indexée plus lente que la double boucle quand les correspondances sont très nombreuses (voir section 7).

**Mesures**
- Les temps sont des médianes sur peu d'exécutions, sans isolation de la machine : ils servent à comparer des ordres de grandeur, pas à donner des valeurs précises.

**Non traité**
- Étape 6 bis (tri-fusion) et étape 7 (optimiseur), qui sont facultatives.

---

## 10. Utilisation de l'IA

Le sujet demande de documenter ce qui a été fait avec l'IA. Nous avons utilisé l'assistant Claude (Anthropic) comme un tuteur : il a relu notre code, expliqué les erreurs et les API, et fourni du code dans certains cas.

| Partie | Rôle de l'IA |
|---|---|
| `Projection` | Relecture : l'IA a validé l'écriture faite par nous. |
| `JointureDoubleBoucle` | Nos premières versions avaient des erreurs de logique. L'IA les a expliquées (variable masquée, `null` renvoyé trop tôt, absence de boucle englobante), puis, à notre demande, **a fourni la version corrigée** de `next()`, `open()`, `close()` et `toString()`. |
| `TableDisque` | Écrite par nous. L'IA a expliqué le format et la pile de flux, et a fourni le code d'écriture de `randomize` (`try-with-resources`, `DataOutputStream`). Le compteur de tuples est de nous. |
| `FullScanDisque` | Notre version utilisait des classes d'écriture à la place de classes de lecture. L'IA a expliqué l'erreur et **a fourni une version corrigée**, que nous avons adaptée à notre architecture. |
| `IndexHachage` | Écrite par nous et corrigée en plusieurs étapes avec les remarques de l'IA (erreurs de syntaxe, initialisation, `getOrDefault`, etc.). `toString()` fourni par l'IA. |
| `TamponTuples`, `FullScanDisque_4` (étape 4) | [À COMPLÉTER par le binôme] |
| `JointureIndex` (étape 6) | [À COMPLÉTER par le binôme] |
| `Experiences.java` (tests et mesures) et ce README | Rédigés par l'IA à partir de notre code, puis relus. Les résultats chiffrés viennent d'une exécution réelle. |

**Proportion globale estimée de code produit par l'IA : [À COMPLÉTER par le binôme].**

Chaque membre du binôme doit pouvoir expliquer le rôle des méthodes ajoutées, justifier les compteurs et les résultats affichés, prévoir l'effet d'un changement de taille de bloc (nombre de blocs `⌈N / T⌉`) et indiquer les limites de l'implémentation (section 9).
