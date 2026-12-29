"""Tests — Exercice 1 IA (le clavier de votre messagerie). Lancer :
    python -m unittest test_clavier -v
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from clavier import ClavierMessagerie, clavier_par_defaut

_CORPUS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "corpus.txt")


class TestClavier(unittest.TestCase):
    def setUp(self):
        self.clavier = clavier_par_defaut()

    def test_corpus_a_au_moins_200_phrases(self):
        with open(_CORPUS, encoding="utf-8") as fichier:
            phrases = [l for l in fichier if l.strip()]
        self.assertGreaterEqual(len(phrases), 200)

    def test_frequence_des_suites_font_toujours_100_pour_cent(self):
        # Pour tout mot connu, la distribution complete somme a 100 %.
        for mot in ("je", "tu", "on", "le", "jeudi"):
            with self.subTest(mot=mot):
                probas = self.clavier.probabilites(mot)
                if probas:
                    self.assertAlmostEqual(sum(probas.values()), 1.0)

    def test_propose_trois_suites_avec_frequences(self):
        propositions = self.clavier.proposer("je")
        self.assertLessEqual(len(propositions), 3)
        for mot, frequence in propositions:
            self.assertIsInstance(mot, str)
            self.assertGreater(frequence, 0)
            self.assertLessEqual(frequence, 100.0)
        # triees par frequence decroissante
        frequences = [f for _, f in propositions]
        self.assertEqual(frequences, sorted(frequences, reverse=True))

    def test_mot_jamais_vu_ne_fait_pas_planter(self):
        self.assertEqual(self.clavier.proposer("xyznonexistant"), [])
        self.assertEqual(self.clavier.probabilites("xyznonexistant"), {})

    def test_nouveau_message_change_les_propositions(self):
        avant = self.clavier.proposer("je", nombre=10 ** 6)
        avant_dict = dict(avant)
        # On peut apprendre sans tout relire : seul ce message est ajoute.
        for _ in range(50):
            self.clavier.apprendre("je teste le clavier de la messagerie")
        apres = dict(self.clavier.proposer("je", nombre=10 ** 6))
        self.assertIn("teste", apres)
        self.assertGreater(apres["teste"], avant_dict.get("teste", 0.0))
        # et la distribution reste a 100 %
        self.assertAlmostEqual(
            sum(self.clavier.probabilites("je").values()), 1.0
        )

    def test_entrainement_sur_petite_base(self):
        clavier = ClavierMessagerie()
        clavier.entrainer("je vais bien")
        clavier.entrainer("je vais mal")
        clavier.entrainer("je vais bien merci")
        probas = clavier.probabilites("je")
        self.assertAlmostEqual(probas["vais"], 1.0)
        self.assertAlmostEqual(clavier.probabilites("vais")["bien"], 2 / 3)


if __name__ == "__main__":
    unittest.main(verbosity=2)
