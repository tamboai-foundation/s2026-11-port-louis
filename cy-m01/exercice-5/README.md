# Exercice 5 CY (F1-21) — Protéger les octets, plus fort qu'une simple addition

## Mon principe : chaînage + rotation dépendant de la position

Pour chaque octet clair `p_i`, dans l'ordre :

```
m_i = p_i XOR c_{i-1} XOR clé_i       (c_{-1} = IV, paramètre de départ)
c_i = rotation à gauche de m_i sur 8 bits, de r_i crans
```

- `c_{i-1}` est l'octet **protégé précédent** : c'est le chaînage. L'octet protégé dépend donc de tout ce qui précède dans le message, pas seulement de l'octet courant.
- `clé_i` vient du mot de passe qui tourne, mélangée à la position `i`.
- `r_i` (1..7 crans) dépend aussi de la position et du mot de passe. Une rotation à gauche se défait par une rotation à droite du même nombre de crans.

Déprotection (même ordre, pas à pas) : rotation à droite, puis XOR avec `c_{i-1}` et `clé_i`.

Pourquoi c'est plus fort qu'une addition de clé : la même lettre claire à deux endroits différents ne donne en général **pas** le même octet protégé (test `test_meme_octet_ne_donne_pas_toujours_le_meme_protege`), et une différence au milieu du message se propage à toute la suite protégée.

Paramètres : mot de passe (`bytes`) et valeur initiale IV (0..255). Entrées/sorties en `bytes`.

## Code et tests

- `protection_octets.py` — `proteger(donnees, mot_de_passe, iv)`, `deproteger(...)`
- `test_protection_octets.py` — aller-retour (dont les 256 valeurs d'octet et 1000 octets aléatoires), propagation du chaînage, mauvais paramètres ≠ texte clair

```bash
python -m unittest discover -s cy-m01/exercice-5 -v
```
