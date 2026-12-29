"""Exercice 1 (CY-M01) — Proteger un texte alphabetique.

Methode inventee : la substitution par mot-cle inverse.

1. On prend un mot-cle (par defaut TAMBO).
2. On garde ses lettres, chacune une seule fois, dans l'ordre du mot.
3. On complete avec les lettres restantes de l'alphabet, mais dans
   l'ordre inverse (Z, Y, X, ...).
4. La suite obtenue est l'alphabet protege : la 1re lettre claire est
   remplacee par la 1re lettre protegee, la 2e par la 2e, etc.

Exemple avec le mot-cle TAMBO :
    alphabet clair    : A B C D E F G H ...
    alphabet protege  : T A M B O Z Y X W ...

Regle d'or : chaque lettre claire donne une lettre protegee differente
des autres, donc chaque lettre protegee ne peut venir que d'une seule
lettre claire. Il n'y a jamais de collision (A et B ne donnent jamais
tous les deux X). De proteger puis deproteger redonne donc exactement
le message de depart.

Les majuscules restent des majuscules, les minuscules restent des
minuscules, et les caracteres non alphabetiques (espaces, ponctuation,
chiffres) sont recopies tels quels.
"""

ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"


def alphabet_protege(mot_cle: str = "TAMBO") -> str:
    """Construit l'alphabet protege associe au mot-cle.

    Les lettres du mot-cle (sans doublons, en majuscules) d'abord,
    puis les lettres restantes de A-Z dans l'ordre inverse.
    """
    vu = []
    for lettre in mot_cle.upper():
        if lettre in ALPHABET and lettre not in vu:
            vu.append(lettre)
    reste = [lettre for lettre in reversed(ALPHABET) if lettre not in vu]
    return "".join(vu + reste)


def _substituer(texte: str, source: str, cible: str) -> str:
    table = {}
    for lettre_claire, lettre_protegee in zip(source, cible):
        table[lettre_claire] = lettre_protegee
        table[lettre_claire.lower()] = lettre_protegee.lower()
    return "".join(table.get(caractere, caractere) for caractere in texte)


def proteger(texte: str, mot_cle: str = "TAMBO") -> str:
    """Protege `texte` avec la substitution du mot-cle."""
    return _substituer(texte, ALPHABET, alphabet_protege(mot_cle))


def deproteger(texte: str, mot_cle: str = "TAMBO") -> str:
    """Deprotege `texte` : operation inverse exacte de `proteger`."""
    return _substituer(texte, alphabet_protege(mot_cle), ALPHABET)


# Alias au nom utilise dans le reste du module CY-M01.
proteger_texte = proteger
deproteger_texte = deproteger


def demo() -> None:
    message = "Bonjour, TAMBO protege ce message !"
    prote = proteger(message)
    print("clair   :", message)
    print("protege :", prote)
    print("retour  :", deproteger(prote))
    assert deproteger(prote) == message


if __name__ == "__main__":
    demo()
