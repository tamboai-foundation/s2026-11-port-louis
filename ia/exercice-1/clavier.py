"""Exercice 1 IA — Le clavier de votre messagerie.

Modele : une chaine de Markov d'ordre 1.
Le clavier compte, pour chaque mot, combien de fois chaque mot le suit.

    P(suivant | mot) = nombre de fois (mot -> suivant) / total des suites de mot

- Entrainement : `entrainer(phrase)` lit une phrase et ajoute ses
  transitions aux compteurs. On l'appelle une fois par phrase du corpus.
- Apprentissage continu : `apprendre(phrase)` fait exactement la meme
  chose pour un nouveau message envoye. Il met a jour uniquement les
  compteurs des transitions de cette phrase : on ne relit jamais tout
  le corpus depuis le debut.
- Proposition : `proposer(mot)` renvoie les 3 suites les plus probables
  avec leur frequence en pourcentage. `probabilites(mot)` renvoie la
  distribution complete : ses valeurs font toujours 100 % au total.
- Un mot jamais vu ne fait pas planter le clavier : on renvoie une
  liste vide (aucune proposition), sans erreur.

Les mots sont normalises (minuscules, ponctuation retiree) pour que
« Bonjour », « bonjour » et « bonjour ! » soient le meme mot.
"""

import os
import re
from collections import Counter, defaultdict

_FIN = "<FIN>"


def _mots(phrase: str):
    return re.findall(r"[a-zàâäéèêëîïôöùûüÿç0-9']+", phrase.lower())


class ClavierMessagerie:
    """Propose les 3 suites les plus probables apres un mot."""

    def __init__(self) -> None:
        # mot -> Counter({mot_suivant: nombre d'occurrences})
        self._suites = defaultdict(Counter)

    # -- apprentissage -------------------------------------------------
    def entrainer(self, phrase: str) -> None:
        """Ajoute une phrase du corpus aux compteurs."""
        self.apprendre(phrase)

    def apprendre(self, phrase: str) -> None:
        """Ajoute un nouveau message aux compteurs (incremental).

        Seuls les mots de cette phrase sont relus : le corpus entier
        n'est jamais reparcouru.
        """
        mots = _mots(phrase)
        for mot, suivant in zip(mots, mots[1:] + [_FIN]):
            self._suites[mot][suivant] += 1

    def entrainer_corpus(self, chemin: str) -> int:
        """Entraine sur un fichier texte (une phrase par ligne)."""
        with open(chemin, encoding="utf-8") as fichier:
            phrases = [ligne.strip() for ligne in fichier if ligne.strip()]
        for phrase in phrases:
            self.entrainer(phrase)
        return len(phrases)

    # -- propositions ---------------------------------------------------
    def probabilites(self, mot: str) -> dict:
        """Distribution complete des suites de `mot` (somme = 1.0).

        Renvoie {} si le mot est inconnu (pas d'erreur).
        """
        compteur = self._suites.get(mot.lower())
        if not compteur:
            return {}
        total = sum(compteur.values())
        return {suivant: compte / total for suivant, compte in compteur.items()}

    def proposer(self, mot: str, nombre: int = 3) -> list:
        """Les `nombre` suites les plus probables, avec leur frequence %.

        Renvoie une liste de couples (mot, pourcentage_frequence),
        triee par frequence decroissante, puis par ordre alphabetique
        en cas d'egalite (resultat deterministe).
        """
        probabilites = self.probabilites(mot)
        triees = sorted(
            probabilites.items(), key=lambda item: (-item[1], item[0])
        )
        return [(suivant, proba * 100.0) for suivant, proba in triees[:nombre]]

    def mot_connu(self, mot: str) -> bool:
        return mot.lower() in self._suites


def clavier_par_defaut() -> ClavierMessagerie:
    """Clavier entraine sur le fichier corpus.txt du dossier."""
    clavier = ClavierMessagerie()
    corpus = os.path.join(os.path.dirname(os.path.abspath(__file__)), "corpus.txt")
    if os.path.exists(corpus):
        clavier.entrainer_corpus(corpus)
    return clavier


def demo() -> None:
    clavier = clavier_par_defaut()
    for mot in ("je", "tu", "on", "motjamaisvu"):
        print(mot, "->", clavier.proposer(mot))


if __name__ == "__main__":
    demo()
