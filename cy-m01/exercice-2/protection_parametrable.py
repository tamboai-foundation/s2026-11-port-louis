"""Exercice 2 (CY-M01) — Une methode parametrable.

Methode : Vigenere affine.

Pour la i-eme lettre claire p (A=0 ... Z=25) :

    c = (a * p + decalage_i + b) mod 26

- `decalage_i` est la lettre du mot-cle en position i (le mot-cle tourne) ;
- `a` et `b` sont deux parametres supplementaires.

Deprotection :

    p = a_inv * (c - decalage_i - b) mod 26

ou `a_inv` est l'inverse de a modulo 26. Cet inverse n'existe que si
a et 26 sont premiers entre eux (a impair et different de 13) : ce sont
les 12 valeurs possibles de a. Sinon, deux lettres claires differentes
pourraient donner la meme lettre protegee et la regle d'or serait cassee.

Combien de possibilites ? Bien plus que les 25 decalages de Cesar :
- 12 valeurs de a ;
- 26 valeurs de b ;
- le mot-cle : pour un mot-cle de longueur L, 26**L mots possibles.
Exemple L=4 : 12 * 26 * 26**4 = 142 576 512 protections differentes.

La methode (la formule) ne change jamais : seuls les parametres
(mot-cle, a, b) la font varier. Les majuscules/minuscules sont conservees,
les autres caracteres sont recopies sans avancer dans le mot-cle.
"""

ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"


def _inverse_mod26(a: int) -> int:
    a %= 26
    for candidat in range(26):
        if (a * candidat) % 26 == 1:
            return candidat
    raise ValueError(
        f"a={a} n'a pas d'inverse modulo 26 : il faut a impair, different de 13 "
        "(premier avec 26), sinon la protection n'est pas reversible."
    )


def _valider(mot_cle: str, a: int) -> int:
    if not mot_cle or not mot_cle.isalpha():
        raise ValueError("le mot-cle doit contenir au moins une lettre.")
    return _inverse_mod26(a)  # leve ValueError si a n'est pas valable


def proteger(texte: str, mot_cle: str = "TAMBO", a: int = 5, b: int = 7) -> str:
    """Protege `texte` avec le mot-cle et les parametres a et b."""
    _valider(mot_cle, a)
    decalages = [ALPHABET.index(c) for c in mot_cle.upper()]
    resultat = []
    rang = 0  # position dans le mot-cle : avance seulement sur les lettres
    for caractere in texte:
        if caractere.isalpha() and caractere.upper() in ALPHABET:
            p = ALPHABET.index(caractere.upper())
            c = (a * p + decalages[rang % len(decalages)] + b) % 26
            lettre = ALPHABET[c]
            resultat.append(lettre if caractere.isupper() else lettre.lower())
            rang += 1
        else:
            resultat.append(caractere)
    return "".join(resultat)


def deproteger(texte: str, mot_cle: str = "TAMBO", a: int = 5, b: int = 7) -> str:
    """Deprotege `texte` : operation inverse exacte de `proteger`."""
    a_inv = _valider(mot_cle, a)
    decalages = [ALPHABET.index(c) for c in mot_cle.upper()]
    resultat = []
    rang = 0
    for caractere in texte:
        if caractere.isalpha() and caractere.upper() in ALPHABET:
            c = ALPHABET.index(caractere.upper())
            p = (a_inv * (c - decalages[rang % len(decalages)] - b)) % 26
            lettre = ALPHABET[p]
            resultat.append(lettre if caractere.isupper() else lettre.lower())
            rang += 1
        else:
            resultat.append(caractere)
    return "".join(resultat)


# Alias au nom utilise dans le reste du module CY-M01.
proteger_texte = proteger
deproteger_texte = deproteger


def nombre_de_parametres(longueur_mot_cle: int) -> int:
    """Nombre de jeux de parametres pour un mot-cle de cette longueur."""
    return 12 * 26 * 26 ** longueur_mot_cle


def demo() -> None:
    message = "Bonjour, ceci est un message secret !"
    prote = proteger(message, "TAMBO")
    print("clair   :", message)
    print("protege :", prote)
    print("retour  :", deproteger(prote, "TAMBO"))
    assert deproteger(prote, "TAMBO") == message
    print("parametres possibles (mot-cle de 4 lettres) :",
          nombre_de_parametres(4))


if __name__ == "__main__":
    demo()
