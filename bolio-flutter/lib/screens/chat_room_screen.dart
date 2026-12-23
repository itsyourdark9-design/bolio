import 'package:flutter/material.dart';
import '../models/chat_models.dart';
import '../theme/app_theme.dart';
import '../widgets/bolio_avatar.dart';
import '../widgets/message_bubble.dart';

class ChatRoomScreen extends StatefulWidget {
  final BolioContact contact;
  final void Function(bool isVideo) onStartCall;

  const ChatRoomScreen({
    super.key,
    required this.contact,
    required this.onStartCall,
  });

  @override
  State<ChatRoomScreen> createState() => _ChatRoomScreenState();
}

class _ChatRoomScreenState extends State<ChatRoomScreen> {
  final _controller = TextEditingController();

  void _send({
    MessageType type = MessageType.text,
    String? mediaName,
    String? duration,
  }) {
    final text = _controller.text.trim();
    if (type == MessageType.text && text.isEmpty) return;
    setState(() {
      widget.contact.messages.add(
        BolioMessage(
          fromMe: true,
          text: type == MessageType.text ? text : '',
          time: 'Now',
          type: type,
          mediaName: mediaName,
          duration: duration,
        ),
      );
      if (type == MessageType.text) _controller.clear();
    });
  }

  void _openAttachmentSheet() {
    showModalBottomSheet(
      context: context,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (_) => SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Wrap(
            spacing: 16,
            runSpacing: 16,
            alignment: WrapAlignment.spaceEvenly,
            children: [
              _AttachOption(
                icon: Icons.image_rounded,
                label: 'Photo',
                color: Colors.blueAccent,
                onTap: () {
                  Navigator.pop(context);
                  _send(type: MessageType.image, mediaName: 'photo.jpg');
                },
              ),
              _AttachOption(
                icon: Icons.videocam_rounded,
                label: 'Video',
                color: Colors.purpleAccent,
                onTap: () {
                  Navigator.pop(context);
                  _send(type: MessageType.video, mediaName: 'video.mp4');
                },
              ),
              _AttachOption(
                icon: Icons.insert_drive_file_rounded,
                label: 'File',
                color: Colors.orangeAccent,
                onTap: () {
                  Navigator.pop(context);
                  _send(type: MessageType.file, mediaName: 'document.pdf');
                },
              ),
              _AttachOption(
                icon: Icons.mic_rounded,
                label: 'Voice',
                color: BolioTheme.emerald,
                onTap: () {
                  Navigator.pop(context);
                  _send(type: MessageType.voice, duration: '0:12');
                },
              ),
            ],
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        titleSpacing: 0,
        title: Row(
          children: [
            BolioAvatar(contact: widget.contact, radius: 18),
            const SizedBox(width: 10),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  widget.contact.name,
                  style: const TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                Text(
                  widget.contact.status,
                  style: Theme.of(context).textTheme.bodySmall,
                ),
              ],
            ),
          ],
        ),
        actions: [
          IconButton(
            icon: const Icon(Icons.call_rounded),
            onPressed: () => widget.onStartCall(false),
          ),
          IconButton(
            icon: const Icon(Icons.videocam_rounded),
            onPressed: () => widget.onStartCall(true),
          ),
        ],
      ),
      body: Column(
        children: [
          Expanded(
            child: ListView.builder(
              padding: const EdgeInsets.all(14),
              itemCount: widget.contact.messages.length,
              itemBuilder: (_, index) =>
                  MessageBubble(message: widget.contact.messages[index]),
            ),
          ),
          SafeArea(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(10, 6, 12, 10),
              child: Row(
                children: [
                  IconButton(
                    icon: const Icon(Icons.add_circle_outline_rounded),
                    onPressed: _openAttachmentSheet,
                    tooltip: 'Send photo, video, file, or voice',
                  ),
                  Expanded(
                    child: TextField(
                      controller: _controller,
                      onSubmitted: (_) => _send(),
                      decoration: InputDecoration(
                        hintText: 'Message ${widget.contact.name}...',
                        filled: true,
                        border: OutlineInputBorder(
                          borderRadius: BorderRadius.circular(999),
                          borderSide: BorderSide.none,
                        ),
                        contentPadding: const EdgeInsets.symmetric(
                          horizontal: 18,
                          vertical: 12,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  FloatingActionButton.small(
                    onPressed: _send,
                    backgroundColor: BolioTheme.emerald,
                    foregroundColor: Colors.white,
                    child: const Icon(Icons.send_rounded),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _AttachOption extends StatelessWidget {
  final IconData icon;
  final String label;
  final Color color;
  final VoidCallback onTap;

  const _AttachOption({
    required this.icon,
    required this.label,
    required this.color,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: Padding(
        padding: const EdgeInsets.all(8),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            CircleAvatar(
              radius: 26,
              backgroundColor: color.withValues(alpha: 0.14),
              child: Icon(icon, color: color, size: 26),
            ),
            const SizedBox(height: 6),
            Text(label, style: const TextStyle(fontWeight: FontWeight.w600)),
          ],
        ),
      ),
    );
  }
}
