# Exercice 2 IA (F1-23) — L'ami qui ne récite pas

## Ce que fait la messagerie

Elle s'entraîne sur `corpus.txt` : 216 réponses « comme on répond chez nous » à « ça va ? », puis **écrit sa propre réponse mot après mot** (chaîne de Markov d'ordre 1).

## Le cœur : la roulette (hasard contrôlé)

Pour choisir le mot suivant après `mot`, on tire un nombre uniforme entre 0 et le total des occurrences connues des suites de `mot`, puis on avance dans la liste jusqu'à dépasser ce nombre. Un mot qui suivait `mot` 3 fois sur 10 a donc 3 chances sur 10 d'être tiré : les proportions annoncées sont respectées en moyenne.

## Pourquoi il ne récite pas

- À chaque mot, la roulette peut prendre un chemin jamais emprunté dans le corpus : la phrase générée est nouvelle.
- Garantie supplémentaire : si la phrase générée tombait exactement sur une phrase du corpus, elle est rejetée et on recommence (jusqu'à 100 essais).

## Ce que les tests prouvent

- les réponses varient (10 générations « ça va ? » ≠ 1 seule réponse) ;
- sur **10 000 tirages** de la roulette pour « vais » (annoncé : bien 70 %, mal 30 %), les fréquences observées retombent dans les proportions annoncées (±2 %) ;
- deux mots jamais vus à la suite ne se suivent jamais : toute paire de mots consécutifs d'une réponse existait dans l'entraînement, et tout mot généré est dans le vocabulaire appris ;
- une question avec des mots inconnus ne plante pas la génération.

## Code et tests

- `ami.py` — `AmiQuiNeRecitePas.entrainer / tirer_suivant / probabilites / generer`, `ami_par_defaut()`
- `corpus.txt` — 216 réponses d'entraînement
- `test_ami.py`

```bash
python -m unittest discover -s ia/exercice-2 -v
python ia/exercice-2/ami.py
```
