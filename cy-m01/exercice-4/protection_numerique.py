"""Exercice 4 (CY-M01) — Une fonction sur les nombres qui protege un message.

Le texte devient une suite de nombres, puis une fonction numerique les
transforme, puis le chemin inverse redonne le texte.

1. Nombre de depart : pour chaque caractere, on prend son code
   (0..255) et on ajoute 1. On obtient x dans 1..256 : jamais 0.
2. Fonction de protection (257 est un nombre premier) :

       f(x) = a * (x ** e mod 257) mod 257

3. Deprotection : le theoreme de Fermat dit que pour x non divisible
   par 257, x**256 = 1 (mod 257). Si e et 256 sont premiers entre eux,
   elever a la puissance e est donc reversible : il suffit d'elever a
   la puissance d telle que e * d = 1 (mod 256), puis de multiplier
   par l'inverse de a modulo 257.

Pourquoi c'est une vraie fonction sur les nombres, et pas un simple
decalage : la transformation mesemble les nombres comme une puissance
modulo un premier. Par exemple avec e=3, a=1 :
    1 -> 1, 2 -> 8, 3 -> 27, ..., 16 -> 4096 mod 257 = 241...
et avec d=171 (car 3 * 171 = 513 = 1 mod 256) on revient en arriere.

Les parametres sont e (premier avec 256) et a (de 1 a 256).
Le resultat protege est une liste de nombres entre 1 et 256.
"""

from math import gcd
from typing import List, Sequence

PREMIER = 257


def _inverse_modulo(valeur: int, modulo: int) -> int:
    """Inverse de `valeur` modulo `modulo` (algorithme d'Euclide etendu)."""
    valeur %= modulo
    if gcd(valeur, modulo) != 1:
        raise ValueError(f"{valeur} n'est pas inversible modulo {modulo}.")
    # Euclide etendu : on cherche u, v tels que valeur*u + modulo*v = 1.
    u0, u1 = 0, 1
    r0, r1 = modulo, valeur
    while r1:
        quotient = r0 // r1
        r0, r1 = r1, r0 - quotient * r1
        u0, u1 = u1, u0 - quotient * u1
    return u0 % modulo


def _valider_parametres(e: int, a: int) -> int:
    """Valide (e, a) et renvoie l'exposant inverse d (e*d = 1 mod 256)."""
    if not 1 <= a <= 256:
        raise ValueError("a doit etre entre 1 et 256.")
    if gcd(e, 256) != 1:
        raise ValueError(
            f"e={e} n'est pas premier avec 256 : x**e ne serait pas reversible."
        )
    return _inverse_modulo(e, 256)


def fonction_protege(x: int, e: int = 3, a: int = 1) -> int:
    """La fonction numerique de protection : f(x) = a * x**e (mod 257)."""
    _valider_parametres(e, a)
    if not 1 <= x <= 256:
        raise ValueError("x doit etre entre 1 et 256.")
    return (a * pow(x, e, PREMIER)) % PREMIER


def fonction_deprotege(y: int, e: int = 3, a: int = 1) -> int:
    """Fonction inverse : on retire a, puis on eleve a la puissance d."""
    d = _valider_parametres(e, a)
    if not 1 <= y <= 256:
        raise ValueError("y doit etre entre 1 et 256.")
    a_inv = _inverse_modulo(a, PREMIER)
    return pow((y * a_inv) % PREMIER, d, PREMIER)


def proteger(texte: str, e: int = 3, a: int = 1) -> List[int]:
    """Texte -> suite de nombres proteges (entre 1 et 256)."""
    _valider_parametres(e, a)
    nombres = []
    for caractere in texte:
        code = ord(caractere)
        if code > 255:
            raise ValueError(
                f"caractere hors ASCII etendu : {caractere!r} (code {code})."
            )
        nombres.append(fonction_protege(code + 1, e, a))
    return nombres


def deproteger(nombres: Sequence[int], e: int = 3, a: int = 1) -> str:
    """Suite de nombres proteges -> texte clair."""
    return "".join(
        chr(fonction_deprotege(y, e, a) - 1) for y in nombres
    )


# Alias au nom utilise dans le reste du module CY-M01.
proteger_texte = proteger
deproteger_texte = deproteger


def demo() -> None:
    message = "Bonjour, les nombres protegent !"
    prote = proteger(message)
    print("clair   :", message)
    print("protege :", prote)
    print("retour  :", deproteger(prote))
    assert deproteger(prote) == message


if __name__ == "__main__":
    demo()
