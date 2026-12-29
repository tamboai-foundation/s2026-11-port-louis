"""Tests — Exercice 4 CY (fonction sur les nombres). Lancer :
    python -m unittest test_protection_numerique -v
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from protection_numerique import (
    PREMIER,
    deproteger,
    fonction_deprotege,
    fonction_protege,
    proteger,
)


class TestExercice4(unittest.TestCase):
    def test_fonction_bijective_sur_1_a_256(self):
        # La fonction doit envoyer 1..256 sur 1..256 sans aucune collision.
        for e, a in ((3, 1), (5, 7), (171, 256), (1, 42)):
            with self.subTest(e=e, a=a):
                images = {fonction_protege(x, e, a) for x in range(1, 257)}
                self.assertEqual(images, set(range(1, 257)))

    def test_fonction_inverse_sur_1_a_256(self):
        for x in range(1, 257):
            self.assertEqual(fonction_deprotege(fonction_protege(x)), x)

    def test_aller_retour_texte(self):
        messages = ["", "A", "Bonjour le monde !", "café, où ?", "a" * 100]
        jeux = [(3, 1), (5, 7), (171, 256), (255, 13)]
        for message in messages:
            for e, a in jeux:
                with self.subTest(message=message[:12], e=e, a=a):
                    prote = proteger(message, e, a)
                    self.assertTrue(all(1 <= n <= 256 for n in prote))
                    self.assertEqual(deproteger(prote, e, a), message)

    def test_exposant_invalide_rejete(self):
        # e doit etre premier avec 256 (sinon x**e n'est pas reversible).
        for e_invalide in (2, 4, 256, 0):
            with self.subTest(e=e_invalide):
                with self.assertRaises(ValueError):
                    proteger("Bonjour", e_invalide, 1)

    def test_hors_ascii_etendu_rejete(self):
        with self.assertRaises(ValueError):
            proteger("prix : €")

    def test_257_est_premier(self):
        # Notre construction repose sur le fait que 257 est premier.
        for diviseur in range(2, 17):
            self.assertNotEqual(PREMIER % diviseur, 0)


if __name__ == "__main__":
    unittest.main(verbosity=2)
