import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:ngoma/core/providers/user_provider.dart';
import 'package:ngoma/core/platform/account/account_session.dart' show AccountSessionChannel;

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
  (ref) => VideoBridgeAccount(ref),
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
    await AccountSessionChannel().deleteAccount();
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

/// Posts bridge backed by TModeler (com.ngoma/posts): posts, comments and likes of
/// signed-in accounts. The demo feed stays alongside. TModeler ids are epoch
/// milliseconds (at least [_realFrom]); demo ids are small, so each call is routed by id.
/// Media on posts is not yet delivered by the native side: a post with media stays on the mock.
class VideoBridgeAccount extends ChangeNotifier implements VideoBridge {
  VideoBridgeAccount(this._ref) {
    _demo.addListener(notifyListeners);
    _reload();
  }

  static const _channel = MethodChannel('com.ngoma/posts');
  static const _realFrom = 1000000000000;

  final Ref _ref;
  final VideoBridgeMock _demo = VideoBridgeMock();
  List<VideoPost> _posts = const [];
  List<PostComment> _comments = const [];

  int get _meId => int.tryParse(_ref.read(userProvider).id) ?? 0;

  bool _isReal(int id) => id >= _realFrom;

  @override
  List<VideoPost> feed() {
    final all = [..._posts, ..._demo.feed()];
    all.sort((a, b) => b.time.compareTo(a.time));
    return all;
  }

  @override
  List<VideoPost> userPosts(int userId) =>
      feed().where((p) => p.authorId == userId).toList();

  @override
  VideoPost publish({required String caption, String? mediaPath}) {
    if (mediaPath != null && mediaPath.isNotEmpty) {
      return _demo.publish(caption: caption, mediaPath: mediaPath);
    }
    final text = caption.trim();
    final now = DateTime.now();
    final post = VideoPost(
      id: now.millisecondsSinceEpoch,
      authorId: _meId,
      caption: text,
      time: now,
    );
    _posts = [post, ..._posts];
    notifyListeners();
    _send('publish', {'caption': text});
    return post;
  }

  @override
  void editPost(int postId, String caption) {
    if (!_isReal(postId)) return _demo.editPost(postId, caption);
    _send('editPost', {'postId': postId, 'caption': caption.trim()});
  }

  @override
  void removePost(int postId) {
    if (!_isReal(postId)) return _demo.removePost(postId);
    _posts = _posts.where((p) => p.id != postId).toList();
    notifyListeners();
    _send('removePost', {'postId': postId});
  }

  @override
  void toggleLike(int postId) {
    if (!_isReal(postId)) return _demo.toggleLike(postId);
    _posts = [
      for (final p in _posts)
        if (p.id == postId) p.copyWith(likes: _flip(p.likes, _meId)) else p,
    ];
    notifyListeners();
    _send('toggleLike', {'postId': postId});
  }

  @override
  List<PostComment> comments(int postId) {
    if (!_isReal(postId)) return _demo.comments(postId);
    return _comments.where((c) => c.postId == postId).toList()
      ..sort((a, b) => a.time.compareTo(b.time));
  }

  @override
  void addComment(int postId, String text, {int? parentId}) {
    if (!_isReal(postId)) {
      return _demo.addComment(postId, text, parentId: parentId);
    }
    _send('addComment', {
      'postId': postId,
      'text': text.trim(),
      'parentId': parentId,
    });
  }

  @override
  void editComment(int commentId, String text) {
    if (!_isReal(commentId)) return _demo.editComment(commentId, text);
    _send('editComment', {'commentId': commentId, 'text': text.trim()});
  }

  @override
  void removeComment(int commentId) {
    if (!_isReal(commentId)) return _demo.removeComment(commentId);
    _send('removeComment', {'commentId': commentId});
  }

  @override
  void toggleCommentLike(int commentId) {
    if (!_isReal(commentId)) return _demo.toggleCommentLike(commentId);
    _send('toggleCommentLike', {'commentId': commentId});
  }

  static Set<int> _flip(Set<int> s, int id) {
    final next = {...s};
    if (!next.add(id)) next.remove(id);
    return next;
  }

  Future<void> _send(String method, Map<String, Object?> args) async {
    try {
      await _channel.invokeMethod<void>(method, args);
    } on PlatformException {
      // The reload below shows what the server actually holds.
    }
    await _reload();
  }

  Future<void> _reload() async {
    try {
      final rows = await _channel.invokeListMethod<Map<Object?, Object?>>('feed');
      final posts = <VideoPost>[];
      final comments = <PostComment>[];
      for (final row in rows ?? const <Map<Object?, Object?>>[]) {
        final post = _postFromMap(row);
        if (post == null) continue;
        posts.add(post);
        for (final item in (row['comments'] as List?) ?? const []) {
          final c = _commentFromMap(Map<Object?, Object?>.from(item as Map));
          if (c != null) comments.add(c);
        }
      }
      _posts = posts;
      _comments = comments;
    } on PlatformException {
      _posts = const [];
      _comments = const [];
    }
    notifyListeners();
  }

  VideoPost? _postFromMap(Map<Object?, Object?> m) {
    final id = m['id'];
    final authorId = m['authorId'];
    if (id is! int || authorId is! int) return null;
    return VideoPost(
      id: id,
      authorId: authorId,
      caption: m['caption'] as String? ?? '',
      time: DateTime.tryParse(m['time'] as String? ?? '') ??
          DateTime.fromMillisecondsSinceEpoch(0),
      likes: <int>{for (final v in (m['likes'] as List?) ?? const []) if (v is int) v},
      edited: m['edited'] as bool? ?? false,
    );
  }

  PostComment? _commentFromMap(Map<Object?, Object?> m) {
    final id = m['id'];
    final postId = m['postId'];
    final authorId = m['authorId'];
    if (id is! int || postId is! int || authorId is! int) return null;
    final parent = m['parentId'];
    return PostComment(
      id: id,
      postId: postId,
      authorId: authorId,
      text: m['text'] as String? ?? '',
      time: DateTime.tryParse(m['time'] as String? ?? '') ??
          DateTime.fromMillisecondsSinceEpoch(0),
      parentId: parent is int ? parent : null,
      edited: m['edited'] as bool? ?? false,
      deleted: m['deleted'] as bool? ?? false,
      likes: <int>{for (final v in (m['likes'] as List?) ?? const []) if (v is int) v},
    );
  }

  @override
  void dispose() {
    _demo.removeListener(notifyListeners);
    _demo.dispose();
    super.dispose();
  }
}