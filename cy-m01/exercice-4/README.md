# Exercice 4 CY (F1-20) — Une fonction sur les nombres qui protège un message

## Ma méthode : élève à une puissance modulo 257

1. **Texte → nombres** : chaque caractère devient son code + 1, donc un nombre `x` entre 1 et 256 (jamais 0).
2. **Fonction de protection** (257 est premier) :

   ```
   f(x) = a · (x^e mod 257) mod 257
   ```

3. **Chemin inverse** : par le théorème de Fermat, `x^256 ≡ 1 (mod 257)` pour `x` non divisible par 257. Si `e` et 256 sont premiers entre eux, élever à la puissance `e` se défait en élevant à la puissance `d` telle que `e·d ≡ 1 (mod 256)` (ex. e=3 → d=171), après avoir retiré le facteur `a` par son inverse modulo 257.

Le résultat protégé est une liste de nombres entre 1 et 256. Ce n'est ni un décalage ni une simple multiplication : la fonction mélange les nombres par une puissance modulaire, mais reste une bijection de 1..256.

Paramètres : `e` premier avec 256, `a` entre 1 et 256.

## Code et tests

- `protection_numerique.py` — `fonction_protege(x, e, a)`, `fonction_deprotege(y, e, a)`, `proteger(texte) -> list[int]`, `deproteger(nombres) -> str`
- `test_protection_numerique.py` — la fonction est une bijection sur 1..256 sans collision, aller-retour sur les textes, rejet des exposants non premiers avec 256

```bash
python -m unittest discover -s cy-m01/exercice-4 -v
```
