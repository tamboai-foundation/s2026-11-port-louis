import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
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

/// Users bridge backed by the signed-in account and the directory (TModeler).
/// "Me" comes from userProvider. Other users are read from the directory through the
/// native channel com.ngoma/users (searchUsers), so every account sees every other account.
class UsersBridgeAccount extends ChangeNotifier implements UsersBridge {
  UsersBridgeAccount(this._ref) {
    _ref.listen(userProvider, (_, __) => _reload());
    _reload();
  }

  static const _channel = MethodChannel('com.ngoma/users');

  final Ref _ref;
  List<SocialUser> _directory = const [];
  String _query = '';
  int _seq = 0;
  bool _disposed = false;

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
    if (query != _query) {
      _query = query;
      _reload();
    }
    final q = query.trim().toLowerCase();
    return [me, ..._directory.where((u) => u.id != me.id)]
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
    for (final u in _directory) {
      if (u.id == id) return u;
    }
    return null;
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
    // Not implemented yet: account deactivation is a separate change.
  }

  Future<void> _reload() async {
    final seq = ++_seq;
    final loaded = <SocialUser>[];
    try {
      final rows = await _channel.invokeListMethod<Map<Object?, Object?>>(
        'searchUsers',
        {'query': _query},
      );
      for (final row in rows ?? const <Map<Object?, Object?>>[]) {
        final user = _toSocialUser(row);
        if (user != null) loaded.add(user);
      }
    } on PlatformException {
      // Keep the list empty rather than showing stale data.
    }
    if (_disposed || seq != _seq) return;
    _directory = loaded;
    notifyListeners();
  }

  static SocialUser? _toSocialUser(Map<Object?, Object?> row) {
    final id = row['directoryId'];
    final name = row['name'];
    if (id is! int || name is! String) return null;
    return SocialUser(
      id: id,
      name: name,
      bio: row['bio'] as String? ?? '',
      joinedAt: DateTime.now(),
    );
  }

  @override
  void dispose() {
    _disposed = true;
    super.dispose();
  }
}