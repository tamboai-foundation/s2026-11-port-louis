import 'package:flutter/services.dart';

import 'messaging_bridge_mock.dart';
import 'messaging_models.dart';

/// Messaging bridge for direct conversations between directory users (com.ngoma/messaging).
/// Conversations the native side does not know (the demo threads) fall back to the mock,
/// so the demo keeps working. Attachments always go through the mock for now.
class MessagingBridgeDirect extends MessagingBridgeMock {
  MessagingBridgeDirect() : super(simulatePeers: false);

  /// Presence is not implemented yet: never report a direct peer as online.
  @override
  Future<MessagingPeerStatusDto> loadPeerStatus(int conversationId) async =>
      MessagingPeerStatusDto.unknown;

  static const _channel = MethodChannel('com.ngoma/messaging');
  static const _unknown = 'MESSAGING_UNREACHABLE';

  @override
  Future<UnifiedConversationDto> openDirectConversation(int recipientId) async {
    final raw = await _channel.invokeMapMethod<String, dynamic>(
      'openDirectConversation',
      {'recipientId': recipientId},
    );
    if (raw == null) throw PlatformException(code: _unknown);
    return UnifiedConversationDto.fromMap(raw);
  }

  @override
  Future<List<UnifiedMessageDto>> loadMessages(int conversationId) async {
    try {
      final rows = await _channel.invokeListMethod<Map<Object?, Object?>>(
        'loadMessages',
        {'conversationId': conversationId},
      );
      return [
        for (final row in rows ?? const <Map<Object?, Object?>>[])
          UnifiedMessageDto.fromMap(Map<String, dynamic>.from(row)),
      ];
    } on PlatformException catch (e) {
      if (e.code != _unknown) rethrow;
      return super.loadMessages(conversationId);
    }
  }

  @override
  Future<UnifiedMessageDto> sendMessage({
    required int conversationId,
    required String text,
    int? clientMessageId,
    int? replyToId,
    List<int> attachmentIds = const [],
  }) async {
    if (attachmentIds.isNotEmpty) {
      return super.sendMessage(
        conversationId: conversationId,
        text: text,
        clientMessageId: clientMessageId,
        replyToId: replyToId,
        attachmentIds: attachmentIds,
      );
    }
    try {
      final raw = await _channel.invokeMapMethod<String, dynamic>(
        'sendMessage',
        {'conversationId': conversationId, 'text': text},
      );
      if (raw == null) throw PlatformException(code: _unknown);
      return UnifiedMessageDto.fromMap(raw);
    } on PlatformException catch (e) {
      if (e.code != _unknown) rethrow;
      return super.sendMessage(
        conversationId: conversationId,
        text: text,
        clientMessageId: clientMessageId,
        replyToId: replyToId,
        attachmentIds: attachmentIds,
      );
    }
  }

  @override
  Future<UnifiedMessageDto> editMessage({
    required int conversationId,
    required int messageId,
    required String text,
  }) async {
    try {
      final raw = await _channel.invokeMapMethod<String, dynamic>(
        'editMessage',
        {'conversationId': conversationId, 'messageId': messageId, 'text': text},
      );
      if (raw == null) throw PlatformException(code: _unknown);
      return UnifiedMessageDto.fromMap(raw);
    } on PlatformException catch (e) {
      if (e.code != _unknown) rethrow;
      return super.editMessage(
        conversationId: conversationId,
        messageId: messageId,
        text: text,
      );
    }
  }

  @override
  Future<UnifiedMessageDto> reactToMessage({
    required int conversationId,
    required int messageId,
    String? key,
  }) async {
    try {
      final raw = await _channel.invokeMapMethod<String, dynamic>(
        'reactToMessage',
        {'conversationId': conversationId, 'messageId': messageId, 'key': key},
      );
      if (raw == null) throw PlatformException(code: _unknown);
      return UnifiedMessageDto.fromMap(raw);
    } on PlatformException catch (e) {
      if (e.code != _unknown) rethrow;
      return super.reactToMessage(
        conversationId: conversationId,
        messageId: messageId,
        key: key,
      );
    }
  }
  @override
  Future<void> deleteMessage({
    required int conversationId,
    required int messageId,
    required bool forEveryone,
  }) async {
    try {
      await _channel.invokeMethod<void>(
        'deleteMessage',
        {'conversationId': conversationId, 'messageId': messageId, 'forEveryone': forEveryone},
      );
    } on PlatformException catch (e) {
      if (e.code != _unknown) rethrow;
      return super.deleteMessage(
        conversationId: conversationId,
        messageId: messageId,
        forEveryone: forEveryone,
      );
    }
  }
}