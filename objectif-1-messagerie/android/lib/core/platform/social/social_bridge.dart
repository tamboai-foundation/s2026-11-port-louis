import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:ngoma/core/providers/user_provider.dart';

import 'social_bridge_mock.dart';
import 'social_models.dart';

export 'social_models.dart';

/// Interface UI <-> TModeler : gestion des utilisateurs (M1 SI, module 1).
/// Lectures synchrones + `Listenable` : l'écran se reconstruit quand les données changent.
/// Remplacer le mock par une implémentation qui s'appuie sur vos modèles TModeler.
abstract class UsersBridge implements Listenable {
  /// Utilisateur connecté.
  SocialUser get me;

  /// Tous les utilisateurs (moi en premier), filtrés par la recherche (nom ou description).
  List<SocialUser> users([String query = '']);
  SocialUser? user(int id);
  void updateMyProfile({String? name, String? bio});
  Future<void> deleteAccount();
}

/// Interface UI <-> TModeler : publications vidéo, likes, commentaires et réponses (M1 SI, module 3).
abstract class VideoBridge implements Listenable {
  /// Fil d'actualité : toutes les publications, la plus récente en premier.
  List<VideoPost> feed();
  List<VideoPost> userPosts(int userId);
  VideoPost publish({required String caption, String? mediaPath});
  void editPost(int postId, String caption);
  void removePost(int postId);

  /// Aime ou n'aime plus (bascule) pour l'utilisateur connecté.
  void toggleLike(int postId);
  List<PostComment> comments(int postId);
  void addComment(int postId, String text, {int? parentId});
  void editComment(int commentId, String text);
  void removeComment(int commentId);
  void toggleCommentLike(int commentId);
}

// Point de bascule mock -> TModeler : remplacer ces deux providers par des implémentations TModeler.
final usersBridgeProvider = Provider<UsersBridge>(
  (ref) => UsersBridgeAccount(ref),
);

final videoBridgeProvider = Provider<VideoBridge>(
  (ref) => VideoBridgeMock(),
);

/// Users bridge backed by the signed-in account. "Me" and profile edits come from
/// userProvider, which is restored from the account authority (TModeler).
/// The other users are still demo entries until they are read from the directory.
class UsersBridgeAccount extends ChangeNotifier implements UsersBridge {
  UsersBridgeAccount(this._ref) {
    _ref.listen(userProvider, (_, __) => notifyListeners());
  }

  final Ref _ref;
  final UsersBridgeMock _others = UsersBridgeMock(meName: () => '');

  @override
  SocialUser get me {
    final profile = _ref.read(userProvider);
    return SocialUser(
      id: int.tryParse(profile.id) ?? 0,
      name: profile.fullName,
      bio: profile.bio,
      joinedAt: profile.lastLoginAt ?? DateTime.now(),
    );
  }

  @override
  List<SocialUser> users([String query = '']) {
    final q = query.trim().toLowerCase();
    return [me, ..._others.users().where((u) => u.id != mockMeId)]
        .where(
          (u) =>
              q.isEmpty ||
              u.name.toLowerCase().contains(q) ||
              u.bio.toLowerCase().contains(q),
        )
        .toList();
  }

  @override
  SocialUser? user(int id) {
    if (id == me.id) return me;
    return _others.user(id);
  }

  @override
  void updateMyProfile({String? name, String? bio}) {
    final current = _ref.read(userProvider);
    final trimmed = name?.trim();
    final parts = (trimmed == null || trimmed.isEmpty)
        ? [current.firstName, current.lastName]
        : trimmed.split(' ');
    final updated = current.copyWith(
      firstName: parts.first,
      lastName: parts.skip(1).join(' '),
      bio: bio?.trim() ?? current.bio,
    );
    _ref.read(userProvider.notifier).updateProfile(updated);
  }

  @override
  Future<void> deleteAccount() async {
    // Account deletion is not part of the account lot; kept as a no-op.
  }

  @override
  void dispose() {
    super.dispose();
  }
}