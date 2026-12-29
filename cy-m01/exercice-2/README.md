# Exercice 2 CY (F1-18) — Une méthode paramétrable

## Ma méthode : Vigenère affine

Pour la i-ème lettre claire `p` (A=0 … Z=25) :

```
c = (a·p + décal_i + b) mod 26
```

- `décal_i` = lettre du **mot-clé** en position i (le mot-clé tourne) ;
- `a` et `b` = deux paramètres en plus.

Déprotection : `p = a⁻¹·(c − décal_i − b) mod 26`. L'inverse `a⁻¹` n'existe que si `a` est premier avec 26 (impair, ≠ 13) : 12 valeurs possibles. Sinon deux lettres claires pourraient donner la même lettre protégée et la règle d'or serait cassée.

## Bien plus que 25 possibilités

12 valeurs de `a` × 26 valeurs de `b` × 26^L mots-clés de longueur L.
Pour L=4 : **142 576 512** protections différentes (contre 25 pour César).
La formule ne change jamais, seuls les paramètres varient.

## Code et tests

- `protection_parametrable.py` — `proteger(texte, mot_cle, a, b)`, `deproteger(...)`, `nombre_de_parametres(L)`
- `test_protection_parametrable.py` — aller-retour pour plusieurs jeux de paramètres, rejet des `a` invalides, comptage des possibilités

```bash
python -m unittest discover -s cy-m01/exercice-2 -v
```

## Pour la Mastery Session

Expliquer : pourquoi `a` doit être premier avec 26, ce que change la longueur du mot-clé dans le nombre de possibilités, et pourquoi la méthode reste « fixe » alors que les paramètres varient.
