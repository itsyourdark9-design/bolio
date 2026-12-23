import 'dart:io';
import 'package:file_picker/file_picker.dart';
import 'package:firebase_storage/firebase_storage.dart';
import 'package:image_picker/image_picker.dart';
import 'package:record/record.dart';

class MediaService {
  final ImagePicker _picker = ImagePicker();
  final FirebaseStorage _storage = FirebaseStorage.instance;
  final AudioRecorder _recorder = AudioRecorder();

  Future<XFile?> pickImage({
    bool fromCamera = false,
    bool dataSaver = true,
  }) {
    return _picker.pickImage(
      source: fromCamera ? ImageSource.camera : ImageSource.gallery,
      imageQuality: dataSaver ? 55 : 88,
      maxWidth: dataSaver ? 1080 : null,
    );
  }

  Future<XFile?> pickVideo() {
    return _picker.pickVideo(source: ImageSource.gallery);
  }

  Future<PlatformFile?> pickFile() async {
    final result = await FilePicker.platform.pickFiles();
    return result?.files.single;
  }

  Future<void> startVoiceRecording(String path) async {
    if (await _recorder.hasPermission()) {
      await _recorder.start(const RecordConfig(), path: path);
    }
  }

  Future<String?> stopVoiceRecording() => _recorder.stop();

  Future<String> uploadFile({
    required File file,
    required String folder,
    required String fileName,
  }) async {
    final ref = _storage.ref().child('$folder/$fileName');
    await ref.putFile(file);
    return ref.getDownloadURL();
  }
}
