# Exercice 1 IA (F1-22) — Le clavier de votre messagerie

## Ce que fait le clavier

Modèle : **chaîne de Markov d'ordre 1**. Pour chaque mot, le clavier compte combien de fois chaque mot l'a suivi dans les messages :

```
P(suivant | mot) = occurrences(mot → suivant) / total des suites de mot
```

1. **Entraînement** sur `corpus.txt` : 224 phrases écrites façon messagerie d'équipe.
2. **Propositions** : après un mot, les 3 suites les plus probables avec leur fréquence en % (`proposer(mot)`), plus la distribution complète (`probabilites(mot)`).
3. **Apprentissage continu** : `apprendre(phrase)` ajoute un message envoyé en ne relisant que ses transitions — le corpus entier n'est jamais reparcouru.

## Ce que les tests prouvent

- les fréquences des suites d'un mot font toujours 100 % au total (`probabilites`) ;
- un mot jamais vu renvoie `[]`, sans planter ;
- un nouveau message change les propositions (test avec 50 ajouts de « je teste le clavier… »).

Les mots sont normalisés (minuscules, ponctuation retirée) : « Bonjour », « bonjour » et « bonjour ! » sont le même mot.

## Code et tests

- `clavier.py` — `ClavierMessagerie.entrainer / apprendre / proposer / probabilites`, `clavier_par_defaut()`
- `corpus.txt` — 224 phrases d'entraînement
- `test_clavier.py`

```bash
python -m unittest discover -s ia/exercice-1 -v
python ia/exercice-1/clavier.py
```
