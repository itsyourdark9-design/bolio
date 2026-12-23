import 'package:flutter/material.dart';
import '../models/chat_models.dart';
import '../theme/app_theme.dart';

class MessageBubble extends StatelessWidget {
  final BolioMessage message;

  const MessageBubble({super.key, required this.message});

  @override
  Widget build(BuildContext context) {
    final isMe = message.fromMe;
    final theme = Theme.of(context);

    return Align(
      alignment: isMe ? Alignment.centerRight : Alignment.centerLeft,
      child: Container(
        constraints: BoxConstraints(
          maxWidth: MediaQuery.of(context).size.width * 0.76,
        ),
        margin: const EdgeInsets.symmetric(vertical: 4),
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        decoration: BoxDecoration(
          gradient: isMe
              ? const LinearGradient(
                  colors: [BolioTheme.emerald, BolioTheme.emeraldDark],
                )
              : null,
          color: isMe ? null : theme.cardTheme.color,
          border: isMe
              ? null
              : Border.all(
                  color: theme.brightness == Brightness.dark
                      ? const Color(0xFF1E293B)
                      : const Color(0xFFE2E8F0),
                ),
          borderRadius: BorderRadius.only(
            topLeft: const Radius.circular(18),
            topRight: const Radius.circular(18),
            bottomLeft: Radius.circular(isMe ? 18 : 6),
            bottomRight: Radius.circular(isMe ? 6 : 18),
          ),
        ),
        child: Column(
          crossAxisAlignment:
              isMe ? CrossAxisAlignment.end : CrossAxisAlignment.start,
          children: [
            _buildContent(isMe),
            const SizedBox(height: 4),
            Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  message.time,
                  style: TextStyle(
                    fontSize: 10.5,
                    color: isMe
                        ? Colors.white.withValues(alpha: 0.78)
                        : theme.textTheme.bodySmall?.color,
                  ),
                ),
                if (isMe) ...[
                  const SizedBox(width: 4),
                  Icon(
                    Icons.done_all_rounded,
                    size: 13,
                    color: Colors.white.withValues(alpha: 0.9),
                  ),
                ],
              ],
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildContent(bool isMe) {
    final fg = isMe ? Colors.white : null;
    switch (message.type) {
      case MessageType.voice:
        return Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(
              Icons.play_circle_fill_rounded,
              size: 24,
              color: isMe ? Colors.white : BolioTheme.emerald,
            ),
            const SizedBox(width: 8),
            Text(
              'Voice note · ${message.duration ?? "0:10"}',
              style: TextStyle(color: fg, fontWeight: FontWeight.w500),
            ),
          ],
        );
      case MessageType.image:
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(Icons.image_rounded, size: 20, color: fg),
                const SizedBox(width: 6),
                Flexible(
                  child: Text(
                    message.mediaName ?? 'Photo',
                    style: TextStyle(color: fg, fontWeight: FontWeight.w600),
                  ),
                ),
              ],
            ),
            if (message.text.isNotEmpty) ...[
              const SizedBox(height: 4),
              Text(message.text, style: TextStyle(color: fg)),
            ],
          ],
        );
      case MessageType.video:
        return Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.videocam_rounded, size: 22, color: fg),
            const SizedBox(width: 8),
            Flexible(
              child: Text(
                'Video · ${message.mediaName ?? "clip.mp4"}',
                style: TextStyle(color: fg, fontWeight: FontWeight.w600),
              ),
            ),
          ],
        );
      case MessageType.file:
        return Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.insert_drive_file_rounded, size: 20, color: fg),
            const SizedBox(width: 8),
            Flexible(
              child: Text(
                message.mediaName ?? 'document.pdf',
                style: TextStyle(color: fg, fontWeight: FontWeight.w600),
              ),
            ),
          ],
        );
      case MessageType.text:
        return Text(
          message.text,
          style: TextStyle(color: fg, height: 1.38),
        );
    }
  }
}
