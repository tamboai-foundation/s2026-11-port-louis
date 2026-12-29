"""Exercice 3 (CY-M01) — Proteger tous les caracteres (ASCII etendu).

Ici, chaque caractere est vu comme un nombre de 0 a 255 (son code dans
l'ASCII etendu, c'est-a-dire le codage latin-1 : A=65, accent e=233...).

Methode : Vigenere affine sur les nombres 0..255.

Pour le i-eme octet clair p :

    c = (a * p + cle_i + b) mod 256

- `cle_i` est l'octet du mot-cle en position i (le mot-cle tourne) ;
- `a` doit etre impair : alors seulement il a un inverse modulo 256,
  et la protection est reversible (regle d'or sur 256 symboles).

Deprotection :

    p = a_inv * (c - cle_i - b) mod 256

Parametres : une "conversation" = un jeu (mot-cle, a, b). Avec un
mot-cle de L octets, il y a 128 (a impairs) * 256 (b) * 256**L jeux.
Pour L=8, cela fait 2**71 conversations possibles : deux conversations
peuvent donc utiliser la meme methode avec des parametres differents,
sans jamais se melanger.

Entree : un texte dont tous les caracteres ont un code <= 255
(on leve ValueError sinon). Sortie : des octets (`bytes`), car un
message protege peut contenir n'importe quelle valeur de 0 a 255,
y compris des octets non imprimables.
"""

from typing import Union

TexteOuOctets = Union[str, bytes, bytearray]


def _inverse_mod256(a: int) -> int:
    a %= 256
    for candidat in range(256):
        if (a * candidat) % 256 == 1:
            return candidat
    raise ValueError(
        f"a={a} n'a pas d'inverse modulo 256 : il faut a impair, "
        "sinon la protection n'est pas reversible."
    )


def _cle_en_octets(mot_cle: TexteOuOctets) -> bytes:
    if isinstance(mot_cle, str):
        octets = mot_cle.encode("latin-1")  # leve UnicodeEncodeError si > 255
    else:
        octets = bytes(mot_cle)
    if not octets:
        raise ValueError("le mot-cle ne doit pas etre vide.")
    return octets


def _en_octets(texte: TexteOuOctets) -> bytes:
    if isinstance(texte, str):
        try:
            return texte.encode("latin-1")
        except UnicodeEncodeError as exc:
            raise ValueError(
                "texte hors ASCII etendu : certains caracteres depassent 255."
            ) from exc
    return bytes(texte)


def proteger(texte: TexteOuOctets, mot_cle: TexteOuOctets = b"TAMBO",
             a: int = 5, b: int = 7) -> bytes:
    """Protege `texte` et renvoie les octets proteges."""
    _inverse_mod256(a)
    cle = _cle_en_octets(mot_cle)
    clair = _en_octets(texte)
    return bytes(
        (a * octet + cle[i % len(cle)] + b) % 256
        for i, octet in enumerate(clair)
    )


def deproteger(protege: TexteOuOctets, mot_cle: TexteOuOctets = b"TAMBO",
               a: int = 5, b: int = 7) -> str:
    """Deprotege les octets et renvoie le texte clair (latin-1)."""
    a_inv = _inverse_mod256(a)
    cle = _cle_en_octets(mot_cle)
    octets = _en_octets(protege)
    clair = bytes(
        (a_inv * (octet - cle[i % len(cle)] - b)) % 256
        for i, octet in enumerate(octets)
    )
    return clair.decode("latin-1")


# Alias au nom utilise dans le reste du module CY-M01.
proteger_texte = proteger
deproteger_texte = deproteger


def nombre_de_conversations(longueur_mot_cle: int) -> int:
    """Nombre de jeux de parametres (mot-cle de cette longueur, a, b)."""
    return 128 * 256 * 256 ** longueur_mot_cle


def demo() -> None:
    message = "Bonjour, ça va ? Des accents : café, où, Noël !"
    prote = proteger(message, "TAMBO")
    print("clair   :", message)
    print("protege :", prote)
    print("retour  :", deproteger(prote, "TAMBO"))
    assert deproteger(prote, "TAMBO") == message
    print("conversations possibles (mot-cle de 8 octets) :",
          nombre_de_conversations(8))


if __name__ == "__main__":
    demo()
