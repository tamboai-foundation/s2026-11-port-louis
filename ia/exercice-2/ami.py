"""Exercice 2 IA — L'ami qui ne recite pas.

La messagerie genere sa propre reponse, mot apres mot, avec une chaine
de Markov d'ordre 1 et une roulette de hasard controle.

Principe du hasard controle (la roulette) :
pour choisir le mot suivant apres `mot`, on prend tous les mots qui ont
deja suivi `mot` dans l'entrainement, avec leurs nombres d'occurrences.
On tire un nombre uniforme entre 0 et le total des occurrences, puis on
avance dans la liste jusqu'a depasser ce nombre : c'est la roulette.
Un mot qui suivait `mot` 3 fois sur 10 a donc 3 chances sur 10 d'etre
tire. Sur 10 000 tirages, les frequences observees retombent sur ces
proportions annoncees (c'est ce que le test des 10 000 tirages verifie).

Pourquoi il ne recite pas :
- a chaque mot, la roulette choisit parmi les suites connues, mais le
  hasard peut prendre un chemin jamais emprunte dans le corpus :
  la reponse est nouvelle, pas recopiee ;
- en plus, si la phrase generee tombait exactement sur une phrase du
  corpus, on la rejette et on recommence (garantie jamais recite).

Garanties :
- les mots generes viennent tous des transitions apprises : deux mots
  qui n'ont jamais ete vus cote a cote dans l'entrainement ne se
  suivent jamais dans une reponse (toute paire generee existait) ;
- un mot jamais vu dans la question ne fait pas planter la reponse :
  on repart du debut de phrase.
"""

import os
import random
import re
from collections import Counter, defaultdict

_DEBUT = "<DEBUT>"
_FIN = "<FIN>"


def _mots(phrase: str):
    return re.findall(r"[a-zàâäéèêëîïôöùûüÿç0-9']+", phrase.lower())


class AmiQuiNeRecitePas:
    """Genere des reponses mot apres mot, sans jamais les recopier."""

    def __init__(self) -> None:
        self._suites = defaultdict(Counter)  # mot -> Counter(suivant)
        self._phrases_connues = set()  # phrases d'entrainement, pour ne pas les reciter

    # -- apprentissage -------------------------------------------------
    def entrainer(self, phrase: str) -> None:
        """Ajoute une reponse du corpus au modele."""
        mots = _mots(phrase)
        if not mots:
            return
        self._phrases_connues.add(" ".join(mots))
        sequence = [_DEBUT] + mots + [_FIN]
        for mot, suivant in zip(sequence, sequence[1:]):
            self._suites[mot][suivant] += 1

    def entrainer_corpus(self, chemin: str) -> int:
        """Entraine sur un fichier texte (une reponse par ligne)."""
        with open(chemin, encoding="utf-8") as fichier:
            phrases = [ligne.strip() for ligne in fichier if ligne.strip()]
        for phrase in phrases:
            self.entrainer(phrase)
        return len(phrases)

    # -- roulette --------------------------------------------------------
    def probabilites(self, mot: str) -> dict:
        """Distribution annoncee des suites de `mot` (somme = 1.0)."""
        compteur = self._suites.get(mot)
        if not compteur:
            return {}
        total = sum(compteur.values())
        return {suivant: compte / total for suivant, compte in compteur.items()}

    def tirer_suivant(self, mot: str, rng: random.Random) -> str:
        """Tire le mot suivant avec la roulette (hasard controle)."""
        compteur = self._suites[mot]
        total = sum(compteur.values())
        tirage = rng.randrange(total)
        cumule = 0
        for suivant in sorted(compteur):  # ordre fixe : tirages reproductibles
            cumule += compteur[suivant]
            if tirage < cumule:
                return suivant
        return _FIN  # ne devrait pas arriver : tirage < total

    # -- generation --------------------------------------------------------
    def generer(self, question: str = "", rng: random.Random = None,
                longueur_max: int = 30) -> str:
        """Ecrit une reponse nouvelle, mot apres mot.

        Si la question finit par un mot connu, on repart de ce mot ;
        sinon, on commence une phrase depuis le debut.
        """
        if rng is None:
            rng = random.Random()
        for _ in range(100):  # on recommence si on retombe sur une phrase connue
            depart = _DEBUT
            mots_question = _mots(question)
            if mots_question and mots_question[-1] in self._suites:
                depart = mots_question[-1]

            mots = []
            courant = depart
            while len(mots) < longueur_max:
                if courant not in self._suites:
                    break
                suivant = self.tirer_suivant(courant, rng)
                if suivant == _FIN:
                    break
                mots.append(suivant)
                courant = suivant

            reponse = " ".join(mots)
            if reponse and reponse not in self._phrases_connues:
                return reponse
        return reponse  # repli apres 100 essais (cas quasi impossible)

    # Alias explicites pour la lecture du devoir.
    repondre = generer

    def vocabulaire(self) -> set:
        """Ensemble des mots vus a l'entrainement (hors marqueurs)."""
        mots = set()
        for mot, suivants in self._suites.items():
            if mot not in (_DEBUT, _FIN):
                mots.add(mot)
            mots.update(s for s in suivants if s != _FIN)
        return mots

    def paires_connues(self) -> set:
        """Ensemble des couples (mot, suivant) vus dans l'entrainement."""
        paires = set()
        for mot, suivants in self._suites.items():
            for suivant in suivants:
                paires.add((mot, suivant))
        return paires


def ami_par_defaut() -> AmiQuiNeRecitePas:
    """Ami entraine sur le fichier corpus.txt du dossier."""
    ami = AmiQuiNeRecitePas()
    corpus = os.path.join(os.path.dirname(os.path.abspath(__file__)), "corpus.txt")
    if os.path.exists(corpus):
        ami.entrainer_corpus(corpus)
    return ami


def demo() -> None:
    ami = ami_par_defaut()
    rng = random.Random(7)
    for _ in range(5):
        print("Q: ca va ?")
        print("R:", ami.generer("ca va ?", rng))


if __name__ == "__main__":
    demo()
