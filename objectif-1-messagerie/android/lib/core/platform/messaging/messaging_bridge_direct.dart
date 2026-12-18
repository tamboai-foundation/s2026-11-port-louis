import 'package:flutter/services.dart';

import 'messaging_bridge_mock.dart';
import 'messaging_models.dart';

/// Messaging bridge with real direct conversations between directory users.
/// Only openDirectConversation goes to the native channel (com.ngoma/messaging).
/// Every other method is inherited from the mock, so the demo threads keep working.
class MessagingBridgeDirect extends MessagingBridgeMock {
  MessagingBridgeDirect() : super(simulatePeers: true);

  static const _channel = MethodChannel('com.ngoma/messaging');

  @override
  Future<UnifiedConversationDto> openDirectConversation(int recipientId) async {
    final raw = await _channel.invokeMapMethod<String, dynamic>(
      'openDirectConversation',
      {'recipientId': recipientId},
    );
    if (raw == null) {
      throw PlatformException(code: 'MESSAGING_UNREACHABLE');
    }
    return UnifiedConversationDto.fromMap(raw);
  }
}