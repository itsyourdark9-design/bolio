import 'package:flutter/material.dart';

enum MessageType { text, voice, image, video, file }

class BolioUser {
  final String id;
  final String name;
  final String phone;
  final String email;
  final String initials;

  BolioUser({
    required this.id,
    required this.name,
    required this.phone,
    required this.email,
    required this.initials,
  });
}

class BolioContact {
  final String id;
  final String name;
  final String handle;
  final String status;
  final String initials;
  final Color color;
  final bool verified;
  final bool isOnline;
  final bool isGroup;
  int unread;
  final String lastTime;
  final List<BolioMessage> messages;

  BolioContact({
    required this.id,
    required this.name,
    required this.handle,
    required this.status,
    required this.initials,
    required this.color,
    this.verified = false,
    this.isOnline = false,
    this.isGroup = false,
    this.unread = 0,
    this.lastTime = 'Now',
    List<BolioMessage>? messages,
  }) : messages = messages ?? [];
}

class BolioMessage {
  final bool fromMe;
  final String text;
  final String time;
  final MessageType type;
  final String? mediaName;
  final String? duration;

  BolioMessage({
    required this.fromMe,
    required this.text,
    required this.time,
    this.type = MessageType.text,
    this.mediaName,
    this.duration,
  });
}
