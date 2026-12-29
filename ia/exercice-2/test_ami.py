"""Tests — Exercice 2 IA (l'ami qui ne recite pas). Lancer :
    python -m unittest test_ami -v
"""

import os
import random
import sys
import unittest
from collections import Counter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from ami import _FIN, AmiQuiNeRecitePas, ami_par_defaut

_CORPUS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "corpus.txt")


class TestAmi(unittest.TestCase):
    def setUp(self):
        self.ami = ami_par_defaut()

    def test_corpus_a_au_moins_200_reponses(self):
        with open(_CORPUS, encoding="utf-8") as fichier:
            phrases = [l for l in fichier if l.strip()]
        self.assertGreaterEqual(len(phrases), 200)

    def test_les_reponses_varient(self):
        rng = random.Random(2026)
        reponses = {self.ami.generer("ca va ?", rng) for _ in range(10)}
        self.assertGreater(len(reponses), 1)

    def test_ne_recite_pas(self):
        # Aucune reponse generee n'est une phrase du corpus.
        with open(_CORPUS, encoding="utf-8") as fichier:
            corpus = {" ".join(l.lower().split()) for l in fichier if l.strip()}
        rng = random.Random(99)
        for _ in range(20):
            reponse = self.ami.generer("ca va ?", rng)
            normalisee = " ".join(reponse.lower().split())
            self.assertNotIn(normalisee, corpus)

    def test_roulette_sur_10000_tirages(self):
        # Sur 10 000 tirages, les mots sortent dans les proportions annoncees.
        ami = AmiQuiNeRecitePas()
        for _ in range(7):
            ami.entrainer("je vais bien")
        for _ in range(3):
            ami.entrainer("je vais mal")
        annoncees = ami.probabilites("vais")
        self.assertAlmostEqual(annoncees["bien"], 0.7)
        self.assertAlmostEqual(annoncees["mal"], 0.3)

        rng = random.Random(1234)
        tirages = Counter(ami.tirer_suivant("vais", rng) for _ in range(10_000))
        self.assertAlmostEqual(tirages["bien"] / 10_000, 0.7, delta=0.02)
        self.assertAlmostEqual(tirages["mal"] / 10_000, 0.3, delta=0.02)

    def test_deux_mots_jamais_vus_a_la_suite_ne_se_suivent_jamais(self):
        # Toute paire de mots consecutifs d'une reponse doit avoir
        # existe dans l'entrainement : jamais deux mots jamais vus
        # a la suite l'un de l'autre.
        paires_connues = self.ami.paires_connues()
        vocabulaire = self.ami.vocabulaire()
        rng = random.Random(7)
        for _ in range(50):
            reponse = self.ami.generer("ca va ?", rng)
            mots = reponse.split()
            for mot in mots:
                self.assertIn(mot, vocabulaire)
            for premier, deuxieme in zip(mots, mots[1:]):
                self.assertIn((premier, deuxieme), paires_connues)

    def test_question_avec_mots_jamais_vus_ne_plante_pas(self):
        rng = random.Random(3)
        reponse = self.ami.generer("xyznonexistant autreinconnu ?", rng)
        self.assertIsInstance(reponse, str)
        self.assertTrue(reponse)  # une reponse est quand meme generee

    def test_probabilites_somment_a_1(self):
        for mot in ("je", "ca"):
            probas = self.ami.probabilites(mot)
            if probas:
                self.assertAlmostEqual(sum(probas.values()), 1.0)


if __name__ == "__main__":
    unittest.main(verbosity=2)
