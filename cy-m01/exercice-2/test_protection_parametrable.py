"""Tests — Exercice 2 CY (methode parametrable). Lancer :
    python -m unittest test_protection_parametrable -v
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from protection_parametrable import deproteger, nombre_de_parametres, proteger


class TestExercice2(unittest.TestCase):
    def test_aller_retour(self):
        messages = ["", "A", "Bonjour le monde !", "ZzZz 123", "a" * 53]
        jeux = [("TAMBO", 5, 7), ("SECRET", 1, 0), ("cle", 25, 25), ("A", 3, 13)]
        for message in messages:
            for mot_cle, a, b in jeux:
                with self.subTest(message=message, mot_cle=mot_cle, a=a, b=b):
                    prote = proteger(message, mot_cle, a, b)
                    self.assertEqual(deproteger(prote, mot_cle, a, b), message)

    def test_casse_preservee(self):
        self.assertEqual(deproteger(proteger("AbC")), "AbC")

    def test_parametre_a_invalide_rejete(self):
        # a doit etre premier avec 26 (impair, different de 13).
        for a_invalide in (0, 2, 4, 13, 26):
            with self.subTest(a=a_invalide):
                with self.assertRaises(ValueError):
                    proteger("Bonjour", "TAMBO", a_invalide, 0)
                with self.assertRaises(ValueError):
                    deproteger("Bonjour", "TAMBO", a_invalide, 0)

    def test_mot_cle_vide_rejete(self):
        with self.assertRaises(ValueError):
            proteger("Bonjour", "", 5, 0)

    def test_bien_plus_que_25_possibilites(self):
        self.assertGreater(nombre_de_parametres(1), 25)
        self.assertGreater(nombre_de_parametres(4), 25)
        self.assertEqual(nombre_de_parametres(4), 12 * 26 * 26 ** 4)

    def test_parametres_differents_donnent_des_protections_differentes(self):
        message = "Bonjour"
        protections = {
            proteger(message, "TAMBO", 5, 7),
            proteger(message, "TAMBO", 5, 8),
            proteger(message, "TAMBO", 7, 7),
            proteger(message, "AUTRE", 5, 7),
        }
        self.assertEqual(len(protections), 4)


if __name__ == "__main__":
    unittest.main(verbosity=2)
