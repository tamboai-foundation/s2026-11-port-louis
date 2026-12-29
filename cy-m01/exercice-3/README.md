# Exercice 3 CY (F1-19) — Protéger tous les caractères (ASCII étendu)

## Ma méthode : Vigenère affine sur les nombres 0..255

Chaque caractère est son code dans l'ASCII étendu (latin-1 : A=65, é=233, etc.). Pour le i-ème octet clair `p` :

```
c = (a·p + clé_i + b) mod 256
```

- `clé_i` = octet du mot-clé en position i (il tourne) ;
- `a` **impair** obligatoire : c'est la condition pour qu'il ait un inverse modulo 256, donc pour que ce soit réversible sur les 256 symboles.

Déprotection : `p = a⁻¹·(c − clé_i − b) mod 256`. La sortie est des `bytes` (un octet protégé peut valoir 0..255, y compris non imprimable).

## Une quantité énorme de conversations

Une « conversation » = un jeu de paramètres (mot-clé, a, b) :
128 (`a` impairs) × 256 (`b`) × 256^L (mot-clé de L octets).
Pour L=8 : 2^79 ≈ 6,0×10^23 conversations possibles avec la même méthode.

## Code et tests

- `protection_ascii.py` — `proteger(texte, mot_cle, a, b) -> bytes`, `deproteger(...) -> str`, `nombre_de_conversations(L)`
- `test_protection_ascii.py` — les 256 caractères en aller-retour, rejet de `a` pair et des caractères > 255

```bash
python -m unittest discover -s cy-m01/exercice-3 -v
```
