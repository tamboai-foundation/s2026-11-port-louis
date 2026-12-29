# Exercice 1 CY (F1-17) — Inventer une méthode de protection d'un texte alphabétique

## Ma méthode : la substitution par mot-clé inversé

1. On écrit le mot-clé (défaut : `TAMBO`), chacune de ses lettres une seule fois.
2. On le complète avec les lettres restantes de A à Z **dans l'ordre inverse**.
3. On obtient un alphabet protégé, par exemple pour `TAMBO` :
   `TAMBOZYXWVUSRQPNLKJIHGFEDC` — la 1re lettre claire est remplacée par la 1re lettre protégée, etc.

## Pourquoi ça respecte la règle d'or

L'alphabet protégé reforme les 26 lettres **sans aucun doublon** : c'est une permutation. Chaque lettre protégée ne peut donc venir que d'une seule lettre claire (jamais A et B → X), et déprotéger = appliquer la permutation inverse, ce qui redonne exactement le texte de départ.

Majuscules/minuscules conservées, autres caractères recopiés tels quels.

## Code et tests

- `protection_alpha.py` — `proteger(texte, mot_cle)`, `deproteger(texte, mot_cle)`
- `test_protection_alpha.py` — aller-retour exact, règle d'or (aucune collision), casse, non-lettres

```bash
python -m unittest discover -s cy-m01/exercice-1 -v
python cy-m01/exercice-1/protection_alpha.py   # démonstration
```

## Pour la Mastery Session

Points à savoir expliquer : ce qu'est une permutation, pourquoi « pas de doublon » = réversible, et le rôle du mot-clé.
