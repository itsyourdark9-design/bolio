import 'package:flutter/material.dart';
import '../theme/app_theme.dart';

class QrFriendScreen extends StatelessWidget {
  final String userId;
  final String displayName;

  const QrFriendScreen({
    super.key,
    required this.userId,
    required this.displayName,
  });

  @override
  Widget build(BuildContext context) {
    final qrPayload = 'bolio://add/$userId';

    return Scaffold(
      appBar: AppBar(title: const Text('Bolio QR Code')),
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Card(
            child: Padding(
              padding: const EdgeInsets.all(28),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    width: 196,
                    height: 196,
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(20),
                      border: Border.all(
                        color: BolioTheme.emerald.withValues(alpha: 0.4),
                        width: 2,
                      ),
                    ),
                    child: const Icon(
                      Icons.qr_code_2_rounded,
                      size: 164,
                      color: Color(0xFF0F172A),
                    ),
                  ),
                  const SizedBox(height: 18),
                  Text(
                    displayName,
                    style: const TextStyle(
                      fontSize: 19,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Text(
                    qrPayload,
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                  const SizedBox(height: 20),
                  FilledButton.icon(
                    onPressed: () => ScaffoldMessenger.of(context).showSnackBar(
                      const SnackBar(
                        content: Text('QR scanner ready — add mobile_scanner to enable camera scan.'),
                      ),
                    ),
                    style: FilledButton.styleFrom(
                      backgroundColor: BolioTheme.emerald,
                      foregroundColor: Colors.white,
                    ),
                    icon: const Icon(Icons.qr_code_scanner_rounded),
                    label: const Text('Scan Friend QR'),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
