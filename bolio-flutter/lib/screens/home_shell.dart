import 'package:flutter/material.dart';
import '../models/chat_models.dart';
import '../services/update_service.dart';
import '../widgets/update_banner.dart';
import 'call_screen.dart';
import 'chat_room_screen.dart';
import 'chats_screen.dart';
import 'friends_screen.dart';
import 'me_screen.dart';

class HomeShell extends StatefulWidget {
  final BolioUser user;
  final bool isDark;
  final VoidCallback onToggleTheme;
  final VoidCallback onSignOut;

  const HomeShell({
    super.key,
    required this.user,
    required this.isDark,
    required this.onToggleTheme,
    required this.onSignOut,
  });

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  int _tabIndex = 0;
  String _query = '';
  final List<BolioContact> _contacts = [];
  AppUpdateInfo? _updateInfo;

  @override
  void initState() {
    super.initState();
    UpdateService().checkForUpdate().then((info) {
      if (mounted && info != null) setState(() => _updateInfo = info);
    });
  }

  void _openChat(BolioContact contact) {
    setState(() => contact.unread = 0);
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => ChatRoomScreen(
          contact: contact,
          onStartCall: (isVideo) => _openCall(contact, isVideo),
        ),
      ),
    );
  }

  void _openCall(BolioContact contact, bool isVideo) {
    Navigator.of(context).push(
      MaterialPageRoute(
        fullscreenDialog: true,
        builder: (_) => CallScreen(contact: contact, isVideo: isVideo),
      ),
    );
  }

  void _showAddFriendDialog() {
    final nameCtrl = TextEditingController();
    final phoneCtrl = TextEditingController();
    showDialog(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('Add Friend'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextField(
              controller: nameCtrl,
              decoration: const InputDecoration(labelText: 'Friend name'),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: phoneCtrl,
              keyboardType: TextInputType.phone,
              decoration: const InputDecoration(labelText: 'Phone or handle'),
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () {
              final name = nameCtrl.text.trim();
              final handle = phoneCtrl.text.trim();
              if (name.isEmpty) return;
              final initials = name
                  .split(' ')
                  .where((p) => p.isNotEmpty)
                  .take(2)
                  .map((p) => p[0].toUpperCase())
                  .join();
              setState(() {
                _contacts.add(
                  BolioContact(
                    id: 'f-${DateTime.now().millisecondsSinceEpoch}',
                    name: name,
                    handle: handle.isEmpty ? '@friend' : handle,
                    status: 'Online',
                    initials: initials.isEmpty ? 'F' : initials,
                    color: const Color(0xFF10B981),
                    isOnline: true,
                  ),
                );
              });
              Navigator.pop(context);
            },
            child: const Text('Add'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final titles = ['Home', 'Friends', 'Me'];

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            ClipRRect(
              borderRadius: BorderRadius.circular(10),
              child: Image.asset(
                'assets/images/bolio-icon.png',
                width: 32,
                height: 32,
                fit: BoxFit.cover,
              ),
            ),
            const SizedBox(width: 10),
            Text(
              titles[_tabIndex],
              style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 22),
            ),
          ],
        ),
        actions: [
          if (_tabIndex != 2)
            IconButton(
              onPressed: _showAddFriendDialog,
              icon: const Icon(Icons.person_add_rounded),
              tooltip: 'Add Friend',
            ),
          IconButton(
            onPressed: widget.onToggleTheme,
            icon: Icon(
              widget.isDark
                  ? Icons.light_mode_rounded
                  : Icons.dark_mode_rounded,
            ),
          ),
        ],
      ),
      body: Column(
        children: [
          if (_updateInfo != null)
            UpdateBanner(
              info: _updateInfo!,
              onUpdateTap: () => ScaffoldMessenger.of(context).showSnackBar(
                SnackBar(content: Text('Download: ${_updateInfo!.downloadUrl}')),
              ),
              onDismiss: () => setState(() => _updateInfo = null),
            ),
          if (_tabIndex == 0 || _tabIndex == 1)
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
              child: TextField(
                onChanged: (v) => setState(() => _query = v),
                decoration: InputDecoration(
                  hintText: 'Search Bolio...',
                  prefixIcon: const Icon(Icons.search_rounded, size: 20),
                  filled: true,
                  border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(14),
                    borderSide: BorderSide.none,
                  ),
                  contentPadding: const EdgeInsets.symmetric(vertical: 0),
                ),
              ),
            ),
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 220),
              child: switch (_tabIndex) {
                0 => ChatsScreen(
                    key: const ValueKey('home'),
                    contacts: _contacts,
                    query: _query,
                    onOpenChat: _openChat,
                    onAddFriend: _showAddFriendDialog,
                  ),
                1 => FriendsScreen(
                    key: const ValueKey('friends'),
                    friends: _contacts,
                    query: _query,
                    onOpenChat: _openChat,
                    onAddFriend: _showAddFriendDialog,
                  ),
                _ => MeScreen(
                    key: const ValueKey('me'),
                    user: widget.user,
                    isDark: widget.isDark,
                    onToggleTheme: widget.onToggleTheme,
                    onSignOut: widget.onSignOut,
                  ),
              },
            ),
          ),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tabIndex,
        onDestinationSelected: (i) => setState(() => _tabIndex = i),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.home_outlined),
            selectedIcon: Icon(Icons.home_rounded),
            label: 'Home',
          ),
          NavigationDestination(
            icon: Icon(Icons.people_outline_rounded),
            selectedIcon: Icon(Icons.people_rounded),
            label: 'Friends',
          ),
          NavigationDestination(
            icon: Icon(Icons.person_outline_rounded),
            selectedIcon: Icon(Icons.person_rounded),
            label: 'Me',
          ),
        ],
      ),
    );
  }
}
