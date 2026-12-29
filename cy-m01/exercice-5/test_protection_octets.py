"""Tests — Exercice 5 CY (protection des octets par chainage). Lancer :
    python -m unittest test_protection_octets -v
"""

import os
import random
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from protection_octets import deproteger, proteger


class TestExercice5(unittest.TestCase):
    def test_aller_retour(self):
        messages = [b"", b"A", b"Bonjour le monde !", bytes(range(256))]
        rng = random.Random(42)
        messages.append(bytes(rng.randrange(256) for _ in range(1000)))
        for message in messages:
            with self.subTest(longueur=len(message)):
                self.assertEqual(deproteger(proteger(message)), message)

    def test_aller_retour_texte(self):
        message = "Bonjour, café !".encode("utf-8")
        self.assertEqual(deproteger(proteger(message)), message)

    def test_meme_octet_ne_donne_pas_toujours_le_meme_protege(self):
        # Contrairement a une simple addition de cle, le chainage fait
        # que le meme octet clair, a des positions differentes,
        # donne des octets proteges differents.
        prote = proteger(b"AAAAAAAAAA")
        self.assertGreater(len(set(prote)), 1)

    def test_une_divergence_change_toute_la_suite(self):
        # A partir de la divergence, le chainage propage le changement.
        prote_a = proteger(b"message AAAAAAAAAA")
        prote_b = proteger(b"message BAAAAAAAAA")
        self.assertEqual(prote_a[:8], prote_b[:8])  # avant la divergence
        self.assertNotEqual(prote_a[8:], prote_b[8:])  # apres

    def test_mauvais_parametres_ne_redonnent_pas_le_texte(self):
        message = b"Bonjour le monde"
        prote = proteger(message, "TAMBO", 0xA5)
        self.assertNotEqual(deproteger(prote, "AUTRE", 0xA5), message)
        self.assertNotEqual(deproteger(prote, "TAMBO", 0x00), message)

    def test_parametres_invalides_rejetes(self):
        with self.assertRaises(ValueError):
            proteger(b"abc", "")
        with self.assertRaises(ValueError):
            proteger(b"abc", "TAMBO", 256)


if __name__ == "__main__":
    unittest.main(verbosity=2)
