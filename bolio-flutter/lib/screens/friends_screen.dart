import 'package:flutter/material.dart';
import '../models/chat_models.dart';
import '../theme/app_theme.dart';
import '../widgets/bolio_avatar.dart';

class FriendsScreen extends StatelessWidget {
  final List<BolioContact> friends;
  final String query;
  final void Function(BolioContact) onOpenChat;
  final VoidCallback onAddFriend;

  const FriendsScreen({
    super.key,
    required this.friends,
    required this.query,
    required this.onOpenChat,
    required this.onAddFriend,
  });

  @override
  Widget build(BuildContext context) {
    final filtered = friends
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
                Icons.people_outline_rounded,
                size: 52,
                color: BolioTheme.emerald,
              ),
              const SizedBox(height: 14),
              const Text(
                'No friends added yet',
                style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 6),
              Text(
                'Connect with friends on Bolio using their phone number.',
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
      padding: const EdgeInsets.all(12),
      itemCount: filtered.length,
      separatorBuilder: (_, __) => const SizedBox(height: 6),
      itemBuilder: (context, index) {
        final f = filtered[index];
        return Card(
          margin: EdgeInsets.zero,
          child: ListTile(
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(20),
            ),
            onTap: () => onOpenChat(f),
            leading: BolioAvatar(contact: f, radius: 22),
            title: Text(f.name, style: const TextStyle(fontWeight: FontWeight.w700)),
            subtitle: Text(f.handle),
            trailing: IconButton.filledTonal(
              icon: const Icon(Icons.chat_rounded),
              onPressed: () => onOpenChat(f),
            ),
          ),
        );
      },
    );
  }
}
