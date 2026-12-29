"""Tests — Exercice 1 CY (protection alphabetique). Lancer :
    python -m unittest test_protection_alpha -v
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from protection_alpha import ALPHABET, alphabet_protege, deproteger, proteger


class TestExercice1(unittest.TestCase):
    def test_aller_retour_exact(self):
        messages = [
            "",
            "A",
            "Bonjour le monde",
            "abcdefghijklmnopqrstuvwxyz",
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ",
            "Zèbre, où est-il ? 123 !",
            "Un message avec des espaces   et\tune tabulation",
        ]
        for message in messages:
            with self.subTest(message=message):
                self.assertEqual(deproteger(proteger(message)), message)

    def test_regle_dor_aucune_collision(self):
        # Regle d'or : chaque lettre protegee vient d'une seule lettre claire.
        alphabet = alphabet_protege()
        self.assertEqual(len(alphabet), 26)
        self.assertEqual(len(set(alphabet)), 26)  # aucun doublon
        self.assertEqual(set(alphabet), set(ALPHABET))  # meme alphabet, permute

    def test_casse_preservee(self):
        prote = proteger("AbC xYz")
        self.assertTrue(prote[0].isupper())
        self.assertTrue(prote[1].islower())
        self.assertTrue(prote[2].isupper())
        self.assertEqual(deproteger(prote), "AbC xYz")

    def test_non_lettres_recopiees(self):
        self.assertEqual(proteger(" ,.!? 42"), " ,.!? 42")

    def test_mot_cle_change_le_chiffrement(self):
        message = "Bonjour"
        self.assertNotEqual(proteger(message, "TAMBO"), proteger(message, "SECRET"))
        for mot in ("TAMBO", "SECRET", "z"):
            self.assertEqual(deproteger(proteger(message, mot), mot), message)


if __name__ == "__main__":
    unittest.main(verbosity=2)
