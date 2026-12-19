# F1-16 progress record: Team Port-Louis

Owner: Jude Ojobor, Team Lead. Date: 19/12/2026.

## Verified on a single device, two accounts (logout and login between them)

- Account: registration, login, restore session, logout, profile name and bio saved to the account (passwords stored as PBKDF2 hashes). PRs #9, #10, #11, #14.
- People: the directory list shows the other accounts, and each profile opens. PR #13.
- Direct chat: text messages between two accounts. PRs #15, #16.
- Message delete for me, delete for everyone (author only, within 24 hours), and edit (author only, within 15 minutes). PR #17.
- Posts: publish, comment, reply, like, and soft-delete, with author-only edit and delete. PR #19.
- Account deletion (deactivation): the account can no longer sign in, the email cannot be reused, and messages stay visible to the other person. PR #21.
- Camera photos, gallery images and voice messages can be sent and played.

## Not verified across devices

Every item above was tested with two accounts on one device, switching by logout and login. Each device keeps its own local database, and cross-device delivery needs TModeler synchronization with a server, which is not configured in this version. The same flows between two physical phones remain to be verified.

## Not implemented

- Real voice and video calls. The buttons run a simulated call on each device (TRtc is needed).
- Share of posts.
- Real online presence (the green indicator).
- Delivery of attachments and voice messages to the other person.
- Media on posts (posts with media stay on the demonstration data).
- Real message, conversation and post ids: creation times in milliseconds are used as temporary identifiers.
- Direct chats in the Messages tab (they open from Personnes).
- Sign-up code verification: any code is accepted (OTP is out of scope).
- Social login, KYC, professional spaces, account deletion: out of scope.

## Kept on purpose

The Messages tab demonstration threads and the public feed's demonstration posts remain, as Foundation asked.

## Reproduction for teammates

1. Install the debug build on one device.
2. Register two accounts. Use the test list: publish, comment, reply, like, edit, delete, direct chat, delete for me and for everyone.
3. Log out and log in between accounts to switch.
4. To test across devices, a server-side sync must be configured first.

---

# Point d'avancement F1-16 : équipe Port-Louis

Responsable : Jude Ojobor, Team Lead. Date : 19/12/2026.

## Vérifié sur un seul appareil, deux comptes (déconnexion et reconnexion)

- Compte : inscription, connexion, restauration de session, déconnexion, nom et bio enregistrés sur le compte (mots de passe hachés en PBKDF2). PR #9, #10, #11, #14.
- Personnes : la liste de l'annuaire affiche les autres comptes, et chaque profil s'ouvre. PR #13.
- Discussion directe : messages texte entre deux comptes. PR #15, #16.
- Suppression pour soi, suppression pour tous (auteur uniquement, dans les 24 heures) et modification (auteur uniquement, dans les 15 minutes). PR #17.
- Publications : publier, commenter, répondre, aimer et supprimer, avec modification et suppression réservées à l'auteur. PR #19.
- Suppression du compte (désactivation) : le compte ne peut plus se connecter, l'email ne peut pas être réutilisé, les messages restent visibles pour l'autre personne. PR #21.
- Photos prises à la caméra, images de la galerie et messages vocaux envoyables et lisibles.

## Non vérifié entre deux appareils

Tous les éléments ci-dessus ont été testés avec deux comptes sur un même appareil, en changeant par déconnexion et reconnexion. Chaque appareil conserve sa propre base de données locale, et la livraison entre appareils exige une synchronisation TModeler avec un serveur, non configurée dans cette version. Les mêmes parcours entre deux téléphones restent à vérifier.

## Non implémenté

- Appels vocaux et vidéo réels. Les boutons lancent un appel simulé sur chaque appareil (TRtc nécessaire).
- Partage des publications.
- Présence en temps réel (point vert).
- Livraison des pièces jointes et messages vocaux à l'autre personne.
- Médias sur les publications (les publications avec média restent sur les données de démonstration).
- Identifiants réels des messages, conversations et publications : des dates de création en millisecondes sont utilisées comme identifiants temporaires.
- Discussions directes dans l'onglet Messages (elles s'ouvrent depuis Personnes).
- Vérification du code d'inscription : tout code est accepté (OTP hors périmètre).
- Connexion sociale, KYC, espaces professionnels, suppression de compte : hors périmètre.

## Conservé volontairement

Les conversations de démonstration de l'onglet Messages et les publications de démonstration du fil public restent, comme demandé par la formation.

## Reproduction pour les coéquipiers

1. Installer la version debug sur un appareil.
2. Créer deux comptes. Suivre la liste de tests : publier, commenter, répondre, aimer, modifier, supprimer, discussion directe, suppression pour soi et pour tous.
3. Se déconnecter et se reconnecter entre les comptes pour basculer.
4. Pour tester entre appareils, une synchronisation serveur doit être configurée au préalable.