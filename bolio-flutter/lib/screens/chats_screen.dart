import 'package:flutter/material.dart';
import '../models/chat_models.dart';
import '../theme/app_theme.dart';
import '../widgets/bolio_avatar.dart';

class ChatsScreen extends StatelessWidget {
  final List<BolioContact> contacts;
  final String query;
  final void Function(BolioContact) onOpenChat;
  final VoidCallback onAddFriend;

  const ChatsScreen({
    super.key,
    required this.contacts,
    required this.query,
    required this.onOpenChat,
    required this.onAddFriend,
  });

  @override
  Widget build(BuildContext context) {
    final filtered = contacts
        .where((c) => c.name.toLowerCase().contains(query.toLowerCase()))
        .toList();

    if (filtered.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(28),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(
                Icons.chat_bubble_outline_rounded,
                size: 52,
                color: BolioTheme.emerald,
              ),
              const SizedBox(height: 14),
              const Text(
                'No chats yet',
                style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 6),
              Text(
                'Add a friend by phone number or handle to start chatting, calling, and sharing files.',
                textAlign: TextAlign.center,
                style: Theme.of(context).textTheme.bodyMedium,
              ),
              const SizedBox(height: 18),
              FilledButton.icon(
                onPressed: onAddFriend,
                style: FilledButton.styleFrom(
                  backgroundColor: BolioTheme.emerald,
                  foregroundColor: Colors.white,
                ),
                icon: const Icon(Icons.person_add_rounded),
                label: const Text('Add Friend'),
              ),
            ],
          ),
        ),
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      itemCount: filtered.length,
      separatorBuilder: (_, __) => const SizedBox(height: 6),
      itemBuilder: (context, index) {
        final c = filtered[index];
        final last = c.messages.isNotEmpty ? c.messages.last : null;
        return Card(
          margin: EdgeInsets.zero,
          child: ListTile(
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(20),
            ),
            contentPadding:
                const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
            onTap: () => onOpenChat(c),
            leading: BolioAvatar(contact: c),
            title: Text(
              c.name,
              style: const TextStyle(fontWeight: FontWeight.w700),
            ),
            subtitle: Text(
              last == null ? 'Tap to start chatting' : last.text,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
            trailing: Text(
              c.lastTime,
              style: Theme.of(context).textTheme.bodySmall,
            ),
          ),
        );
      },
    );
  }
}
