import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:flutter_callkit_incoming/entities/call_kit_params.dart';
import 'package:flutter_callkit_incoming/flutter_callkit_incoming.dart';
import 'package:flutter_webrtc/flutter_webrtc.dart';

class CallService {
  final FirebaseFirestore _db = FirebaseFirestore.instance;

  Future<RTCPeerConnection> createPeer() async {
    return createPeerConnection({
      'iceServers': [
        {'urls': 'stun:stun.l.google.com:19302'},
      ],
    });
  }

  Future<String> createCallRoom({
    required String callerId,
    required String calleeId,
    required bool isVideo,
  }) async {
    final doc = await _db.collection('calls').add({
      'callerId': callerId,
      'calleeId': calleeId,
      'isVideo': isVideo,
      'status': 'ringing',
      'createdAt': FieldValue.serverTimestamp(),
    });
    return doc.id;
  }

  Future<void> sendOffer(String callId, RTCSessionDescription offer) async {
    await _db.collection('calls').doc(callId).update({
      'offer': {'sdp': offer.sdp, 'type': offer.type},
    });
  }

  Future<void> sendAnswer(String callId, RTCSessionDescription answer) async {
    await _db.collection('calls').doc(callId).update({
      'answer': {'sdp': answer.sdp, 'type': answer.type},
      'status': 'answered',
    });
  }

  Future<void> addIceCandidate(
    String callId,
    String roleCollection,
    RTCIceCandidate candidate,
  ) async {
    await _db
        .collection('calls')
        .doc(callId)
        .collection(roleCollection)
        .add(candidate.toMap());
  }

  Stream<DocumentSnapshot<Map<String, dynamic>>> streamCall(String callId) {
    return _db.collection('calls').doc(callId).snapshots();
  }

  Stream<QuerySnapshot<Map<String, dynamic>>> streamCandidates(
    String callId,
    String roleCollection,
  ) {
    return _db
        .collection('calls')
        .doc(callId)
        .collection(roleCollection)
        .snapshots();
  }

  Future<void> showIncomingCallUi({
    required String callId,
    required String callerName,
    required bool isVideo,
  }) async {
    final params = CallKitParams(
      id: callId,
      nameCaller: callerName,
      appName: 'Bolio',
      type: isVideo ? 1 : 0,
      duration: 30000,
    );
    await FlutterCallkitIncoming.showCallkitIncoming(params);
  }

  Future<MediaStream> startScreenShare(RTCPeerConnection peer) async {
    final screenStream = await navigator.mediaDevices.getDisplayMedia({
      'video': true,
      'audio': false,
    });
    for (final track in screenStream.getTracks()) {
      await peer.addTrack(track, screenStream);
    }
    return screenStream;
  }

  Future<void> endCall(String callId) async {
    await _db.collection('calls').doc(callId).update({'status': 'ended'});
    await FlutterCallkitIncoming.endCall(callId);
  }
}
