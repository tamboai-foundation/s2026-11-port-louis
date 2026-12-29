"""Exercice 5 (CY-M01) — Proteger les octets, plus fort qu'une simple addition.

Principe : le chainage (feedback) + rotation dependant de la position.

Pour chaque octet clair p_i, dans l'ordre :

    m_i = p_i XOR c_{i-1} XOR cle_i        (c_{-1} = IV, le parametre de depart)
    c_i = rotation_a_gauche(m_i, r_i)       (sur 8 bits)

- `c_{i-1}` est l'octet *protege* precedent : l'octet protege depend
  donc de tout ce qui precede, pas seulement de l'octet clair courant.
  Deux messages qui commencent pareil mais divergent ensuite donnent
  des suites protegees entierement differentes apres la divergence.
- `cle_i` est un octet tire du mot de passe (qui tourne), melange avec
  la position i : cle_i = mot_de_passe[i mod L] XOR (i mod 256).
- `r_i`, le nombre de crans de la rotation, depend aussi de la position
  et du mot de passe : r_i = 1 + ((mot_de_passe[i mod L] + i) mod 7).
  La rotation est reversible : tourner a gauche de r, puis a droite de r.

Deprotection (on lit les octets proteges dans le meme ordre) :

    m_i = rotation_a_droite(c_i, r_i)
    p_i = m_i XOR c_{i-1} XOR cle_i

C'est donc inversible pas a pas, mais bien plus fort qu'une simple
addition d'une cle : la meme lettre claire donnee deux fois dans le
message ne donne en general pas le meme octet protege.

Parametres : le mot de passe (octets) et une valeur initiale IV (0..255).
Entree/sortie : des `bytes`.
"""

from typing import Union

Octets = Union[str, bytes, bytearray]


def _en_octets(donnees: Octets, nom: str) -> bytes:
    if isinstance(donnees, str):
        return donnees.encode("utf-8")
    return bytes(donnees)


def _mot_de_passe(mot_de_passe: Octets) -> bytes:
    cle = _en_octets(mot_de_passe, "mot_de_passe")
    if not cle:
        raise ValueError("le mot de passe ne doit pas etre vide.")
    return cle


def _valider_iv(iv: int) -> int:
    if not 0 <= iv <= 255:
        raise ValueError("IV doit etre entre 0 et 255.")
    return iv


def _rotation_gauche(valeur: int, crans: int) -> int:
    crans %= 8
    return ((valeur << crans) | (valeur >> (8 - crans))) & 0xFF if crans else valeur


def _rotation_droite(valeur: int, crans: int) -> int:
    crans %= 8
    return ((valeur >> crans) | (valeur << (8 - crans))) & 0xFF if crans else valeur


def _cle_a_la_position(cle: bytes, i: int) -> int:
    return cle[i % len(cle)] ^ (i % 256)


def _rotation_a_la_position(cle: bytes, i: int) -> int:
    return 1 + ((cle[i % len(cle)] + i) % 7)


def proteger(donnees: Octets, mot_de_passe: Octets = b"TAMBO", iv: int = 0xA5) -> bytes:
    """Protege les octets `donnees` et renvoie les octets proteges."""
    cle = _mot_de_passe(mot_de_passe)
    precedent = _valider_iv(iv)
    proteges = bytearray()
    for i, octet_clair in enumerate(_en_octets(donnees, "donnees")):
        melange = octet_clair ^ precedent ^ _cle_a_la_position(cle, i)
        octet_protege = _rotation_gauche(
            melange, _rotation_a_la_position(cle, i)
        )
        proteges.append(octet_protege)
        precedent = octet_protege
    return bytes(proteges)


def deproteger(donnees_protegees: Octets, mot_de_passe: Octets = b"TAMBO",
               iv: int = 0xA5) -> bytes:
    """Deprotege les octets : operation inverse exacte de `proteger`."""
    cle = _mot_de_passe(mot_de_passe)
    precedent = _valider_iv(iv)
    clairs = bytearray()
    for i, octet_protege in enumerate(_en_octets(donnees_protegees, "protege")):
        melange = _rotation_droite(
            octet_protege, _rotation_a_la_position(cle, i)
        )
        clairs.append(melange ^ precedent ^ _cle_a_la_position(cle, i))
        precedent = octet_protege
    return bytes(clairs)


# Alias au nom utilise dans le reste du module CY-M01.
proteger_octets = proteger
deproteger_octets = deproteger


def demo() -> None:
    message = b"Bonjour, les octets sont proteges en chaine."
    prote = proteger(message)
    print("clair   :", message)
    print("protege :", prote)
    print("retour  :", deproteger(prote))
    assert deproteger(prote) == message


if __name__ == "__main__":
    demo()
