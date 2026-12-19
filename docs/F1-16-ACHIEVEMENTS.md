# F1-16 progress record: Team Port-Louis

Task: F1-16, Connect your models to the interfaces: full CRUD of the three modules.
Owner: Jude Ojobor, Team Lead. Date: 19/12/2026.

## Verified on a single device, two accounts (logout and login between them)

- Account: registration, login, restore session, logout, profile name and bio saved to the account. Passwords stored as PBKDF2 hashes. PRs #9, #10, #11, #14.
- Account deletion (deactivation): the account cannot sign in, its email cannot be reused, and its messages stay visible to the other person. PR #21.
- People: the directory lists the other accounts, and each profile opens. PR #13.
- Direct chat: text messages between two accounts. PRs #15, #16.
- Chat message: delete for me, delete for everyone (author only, within 24 hours), edit (author only, within 15 minutes). PR #17.
- Chat message: reply, by holding a message in the chat and choosing reply.
- Chat attachments: camera photos, gallery images and voice messages are sent and played.
- Chat reactions: a heart is saved per person per message, with a count that persists after logout. PR #24.
- Posts: publish, comment, reply, edit, delete, read, with author-only edit and delete. PR #19.

## Under review

- Heart display on the chat card (buzz viewer): the count is saved natively. Some views may still show demonstration data for that card. To be confirmed with screenshots.

## Not verified across devices

Every item above was tested with two accounts on one device, switching by logout and login. Each device keeps its own local database. Delivery between two physical phones needs TModeler synchronization with a server, which is not configured in this version.

## Not implemented

- Real voice and video calls. The buttons run a simulated call on each device (TRtc is needed).
- Like button on the posts feed (video tab) for demonstration posts only, which stay on the mock by design.
- Share of posts.
- Group conversations.
- Real online presence (the green indicator).
- Delivery of attachments and voice messages to the other person across devices.
- Media on posts (posts with media stay on the demonstration data).
- Real message, conversation and post ids: creation times in milliseconds are temporary identifiers.
- Direct chats in the Messages tab (they open from Personnes).
- Sign-up code verification: any code is accepted (OTP is out of scope).
- Social login, KYC, professional spaces: out of scope.

## Kept on purpose

The Messages tab demonstration threads and the public feed's demonstration posts remain, as Foundation asked.

## Reproduction for teammates

1. Install the debug build on one device.
2. Register two accounts, then run the test list: publish, comment, reply, like, edit, delete; direct chat, reply, reaction, delete for me and for everyone; attachments and voice messages.
3. Log out and log in between accounts to switch.
4. To test across devices, a server-side sync must be configured first.

---

# Point d'avancement F1-16 : équipe Port-Louis

Tâche : F1-16, connecter vos modèles aux interfaces : CRUD complet des trois modules.
Responsable : Jude Ojobor, Team Lead. Date : 19/12/2026.

## Vérifié sur un seul appareil, deux comptes (déconnexion et reconnexion)

- Compte : inscription, connexion, restauration de session, déconnexion, nom et bio enregistrés sur le compte. Mots de passe hachés en PBKDF2. PR #9, #10, #11, #14.
- Suppression du compte (désactivation) : le compte ne peut plus se connecter, son email ne peut pas être réutilisé, ses messages restent visibles pour l'autre personne. PR #21.
- Personnes : l'annuaire affiche les autres comptes, et chaque profil s'ouvre. PR #13.
- Discussion directe : messages texte entre deux comptes. PR #15, #16.
- Message de discussion : suppression pour soi, suppression pour tous (auteur uniquement, dans les 24 heures), modification (auteur uniquement, dans les 15 minutes). PR #17.
- Message de discussion : réponse, en maintenant un message appuyé et en choisissant répondre.
- Pièces jointes de discussion : photos de la caméra, images de la galerie et messages vocaux envoyés et lus.
- Réactions de discussion : un cœur enregistré par personne et par message, avec un compteur qui persiste après déconnexion. PR #24.
- Publications : publier, commenter, répondre, modifier, supprimer et lire, avec modification et suppression réservées à l'auteur. PR #19.

## En cours de vérification

- Affichage du cœur sur la carte de discussion (buzz viewer) : le compteur est enregistré côté natif. Certaines vues peuvent encore afficher des données de démonstration pour cette carte. À confirmer par captures d'écran.

## Non vérifié entre deux appareils

Toutes les fonctions ci-dessus ont été testées avec deux comptes sur un même appareil, en changeant par déconnexion et reconnexion. Chaque appareil conserve sa base de données locale. La livraison entre deux téléphones exige une synchronisation TModeler avec un serveur, non configurée dans cette version.

## Non implémenté

- Appels vocaux et vidéo réels. Les boutons lancent un appel simulé sur chaque appareil (TRtc nécessaire).
- Bouton J'aime du fil vidéo pour les publications de démonstration uniquement, qui restent sur les données de démonstration par conception.
- Partage des publications.
- Conversations de groupe.
- Présence en temps réel (point vert).
- Livraison des pièces jointes et messages vocaux à l'autre personne entre appareils.
- Médias sur les publications (les publications avec média restent sur les données de démonstration).
- Identifiants réels des messages, conversations et publications : des dates de création en millisecondes servent d'identifiants temporaires.
- Discussions directes dans l'onglet Messages (elles s'ouvrent depuis Personnes).
- Vérification du code d'inscription : tout code est accepté (OTP hors périmètre).
- Connexion sociale, KYC, espaces professionnels : hors périmètre.

## Conservé volontairement

Les conversations de démonstration de l'onglet Messages et les publications de démonstration du fil public restent, comme demandé par la formation.

## Reproduction pour les coéquipiers

1. Installer la version debug sur un appareil.
2. Créer deux comptes, puis suivre la liste de tests : publier, commenter, répondre, aimer, modifier, supprimer ; discussion directe, réponse, réaction, suppression pour soi et pour tous ; pièces jointes et messages vocaux.
3. Se déconnecter et se reconnecter entre les comptes pour basculer.
4. Pour tester entre appareils, une synchronisation serveur doit être configurée au préalable.