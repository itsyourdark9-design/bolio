import 'package:cloud_firestore/cloud_firestore.dart';

class ChatService {
  final FirebaseFirestore _db = FirebaseFirestore.instance;

  Stream<QuerySnapshot<Map<String, dynamic>>> streamUserChats(String uid) {
    return _db
        .collection('chats')
        .where('members', arrayContains: uid)
        .orderBy('updatedAt', descending: true)
        .snapshots();
  }

  Stream<QuerySnapshot<Map<String, dynamic>>> streamMessages(String chatId) {
    return _db
        .collection('chats')
        .doc(chatId)
        .collection('messages')
        .orderBy('createdAt', descending: false)
        .snapshots();
  }

  Future<void> sendMessage({
    required String chatId,
    required String senderId,
    required String text,
    String type = 'text',
    String? mediaUrl,
    String? mediaName,
    String? duration,
  }) async {
    final now = FieldValue.serverTimestamp();
    await _db.collection('chats').doc(chatId).collection('messages').add({
      'senderId': senderId,
      'text': text,
      'type': type,
      'mediaUrl': mediaUrl,
      'mediaName': mediaName,
      'duration': duration,
      'createdAt': now,
    });
    await _db.collection('chats').doc(chatId).update({
      'lastMessage': type == 'text' ? text : 'Sent $type',
      'updatedAt': now,
    });
  }

  Future<QuerySnapshot<Map<String, dynamic>>> findUserByPhoneOrHandle(
      String query) async {
    final byPhone = await _db
        .collection('users')
        .where('phone', isEqualTo: query)
        .limit(1)
        .get();
    if (byPhone.docs.isNotEmpty) return byPhone;
    return _db
        .collection('users')
        .where('handle', isEqualTo: query)
        .limit(1)
        .get();
  }

  Future<void> sendFriendRequest({
    required String fromUid,
    required String toUid,
    required String fromName,
  }) async {
    await _db.collection('friend_requests').add({
      'fromUid': fromUid,
      'toUid': toUid,
      'fromName': fromName,
      'status': 'pending',
      'createdAt': FieldValue.serverTimestamp(),
    });
  }

  Stream<QuerySnapshot<Map<String, dynamic>>> streamIncomingRequests(
      String uid) {
    return _db
        .collection('friend_requests')
        .where('toUid', isEqualTo: uid)
        .where('status', isEqualTo: 'pending')
        .snapshots();
  }

  Future<void> respondToFriendRequest({
    required String requestId,
    required String fromUid,
    required String toUid,
    required bool accept,
  }) async {
    await _db
        .collection('friend_requests')
        .doc(requestId)
        .update({'status': accept ? 'accepted' : 'declined'});
    if (accept) {
      await _db.collection('chats').add({
        'isGroup': false,
        'members': [fromUid, toUid],
        'lastMessage': 'You are now friends on Bolio.',
        'updatedAt': FieldValue.serverTimestamp(),
      });
    }
  }

  Future<String> createGroupChat({
    required String name,
    required String adminId,
    required List<String> memberIds,
  }) async {
    final doc = await _db.collection('chats').add({
      'name': name,
      'isGroup': true,
      'adminId': adminId,
      'members': memberIds,
      'lastMessage': 'Group created',
      'updatedAt': FieldValue.serverTimestamp(),
    });
    return doc.id;
  }

  Future<void> updateProfile({
    required String uid,
    required String name,
    required String bio,
    String? photoUrl,
  }) async {
    await _db.collection('users').doc(uid).update({
      'name': name,
      'bio': bio,
      if (photoUrl != null) 'photoUrl': photoUrl,
    });
  }

  // Reactions & Replies
  Future<void> toggleReaction({
    required String chatId,
    required String messageId,
    required String uid,
    required String emoji,
  }) async {
    final ref = _db
        .collection('chats')
        .doc(chatId)
        .collection('messages')
        .doc(messageId);
    await ref.update({
      'reactions.$uid': emoji,
    });
  }

  Future<void> sendReply({
    required String chatId,
    required String senderId,
    required String text,
    required String replyToMessageId,
    required String replyPreview,
  }) async {
    final now = FieldValue.serverTimestamp();
    await _db.collection('chats').doc(chatId).collection('messages').add({
      'senderId': senderId,
      'text': text,
      'type': 'text',
      'replyToId': replyToMessageId,
      'replyPreview': replyPreview,
      'createdAt': now,
    });
    await _db.collection('chats').doc(chatId).update({
      'lastMessage': text,
      'updatedAt': now,
    });
  }

  // Edit & Unsend
  Future<void> editMessage({
    required String chatId,
    required String messageId,
    required String newText,
  }) async {
    await _db
        .collection('chats')
        .doc(chatId)
        .collection('messages')
        .doc(messageId)
        .update({
      'text': newText,
      'edited': true,
      'editedAt': FieldValue.serverTimestamp(),
    });
  }

  Future<void> unsendMessage({
    required String chatId,
    required String messageId,
  }) async {
    await _db
        .collection('chats')
        .doc(chatId)
        .collection('messages')
        .doc(messageId)
        .update({
      'text': 'Message deleted',
      'deleted': true,
      'mediaUrl': null,
    });
  }

  // Pin Important Messages
  Future<void> pinMessage({
    required String chatId,
    required String messageId,
    required String preview,
  }) async {
    await _db.collection('chats').doc(chatId).update({
      'pinnedMessageId': messageId,
      'pinnedPreview': preview,
      'pinnedAt': FieldValue.serverTimestamp(),
    });
  }

  // Block & Report
  Future<void> blockUser({
    required String myUid,
    required String targetUid,
  }) async {
    await _db.collection('users').doc(myUid).update({
      'blockedUsers': FieldValue.arrayUnion([targetUid]),
    });
  }

  Future<void> reportUser({
    required String reporterUid,
    required String targetUid,
    required String reason,
  }) async {
    await _db.collection('reports').add({
      'reporterUid': reporterUid,
      'targetUid': targetUid,
      'reason': reason,
      'status': 'open',
      'createdAt': FieldValue.serverTimestamp(),
    });
  }
}
