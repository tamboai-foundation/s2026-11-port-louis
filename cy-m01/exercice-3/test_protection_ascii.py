"""Tests — Exercice 3 CY (ASCII etendu, 256 caracteres). Lancer :
    python -m unittest test_protection_ascii -v
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from protection_ascii import deproteger, nombre_de_conversations, proteger


class TestExercice3(unittest.TestCase):
    def test_tous_les_256_caracteres(self):
        # Le texte contenant les 256 codes possibles, dans le desordre.
        texte = "".join(chr(i) for i in range(256))
        for a, b, cle in ((5, 7, "TAMBO"), (1, 0, "x"), (255, 254, b"\x00\xff")):
            with self.subTest(a=a, b=b):
                prote = proteger(texte, cle, a, b)
                self.assertIsInstance(prote, bytes)
                self.assertEqual(len(prote), 256)
                self.assertEqual(deproteger(prote, cle, a, b), texte)

    def test_textes_usuels(self):
        for message in ("", "Bonjour !", "café où Noël : 123 EUR",
                        "Espa\tces\net\x00caractère nul"):
            with self.subTest(message=message):
                prote = proteger(message)
                self.assertEqual(deproteger(prote), message)

    def test_a_pair_rejete(self):
        for a_invalide in (0, 2, 128, 254):
            with self.subTest(a=a_invalide):
                with self.assertRaises(ValueError):
                    proteger("Bonjour", "TAMBO", a_invalide, 0)

    def test_hors_ascii_etendu_rejete(self):
        with self.assertRaises(ValueError):
            proteger("un euro : €")  # 8364 > 255

    def test_mot_cle_vide_rejete(self):
        with self.assertRaises(ValueError):
            proteger("Bonjour", "")

    def test_quantite_enorme_de_conversations(self):
        self.assertGreater(nombre_de_conversations(8), 10 ** 18)

    def test_changement_de_parametres_change_la_protection(self):
        message = "Bonjour"
        self.assertNotEqual(proteger(message, "TAMBO", 5, 7),
                            proteger(message, "AUTRE", 5, 7))
        self.assertNotEqual(proteger(message, "TAMBO", 5, 7),
                            proteger(message, "TAMBO", 9, 7))


if __name__ == "__main__":
    unittest.main(verbosity=2)
