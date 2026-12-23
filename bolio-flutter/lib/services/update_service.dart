import 'package:cloud_firestore/cloud_firestore.dart';

class AppUpdateInfo {
  final String version;
  final String downloadUrl;
  final String notes;

  AppUpdateInfo({
    required this.version,
    required this.downloadUrl,
    required this.notes,
  });
}

class UpdateService {
  final FirebaseFirestore _db = FirebaseFirestore.instance;
  static const String currentVersion = '1.0.4';

  Future<AppUpdateInfo?> checkForUpdate() async {
    try {
      final doc = await _db.collection('app_config').doc('latest').get();
      if (!doc.exists) return null;
      final data = doc.data()!;
      final latestVersion = (data['version'] ?? currentVersion).toString();
      if (latestVersion == currentVersion) return null;
      return AppUpdateInfo(
        version: latestVersion,
        downloadUrl: (data['apkUrl'] ?? '').toString(),
        notes: (data['notes'] ?? 'A new version of Bolio is ready.').toString(),
      );
    } catch (_) {
      return null;
    }
  }
}
