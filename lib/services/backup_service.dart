import 'dart:convert';
import 'dart:io';
import 'package:file_picker/file_picker.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../database/db_helper.dart';

class BackupService {
  static Future<bool> exportData() async {
    try {
      final jsonString = await DBHelper.instance.exportBackupJson();
      final tempDir = await getTemporaryDirectory();
      final nowStr = DateTime.now().toIso8601String().replaceAll(':', '-').replaceAll('.', '-');
      final filePath = '${tempDir.path}/quizlet_backup_$nowStr.json';

      final file = File(filePath);
      await file.writeAsString(jsonString);

      final result = await SharePlus.instance.share(
        ShareParams(
          files: [XFile(file.path)],
          text: 'Bản sao lưu Quizlet Offline - $nowStr',
          subject: 'Quizlet Backup Data',
        ),
      );

      return result.status == ShareResultStatus.success || result.status == ShareResultStatus.dismissed;
    } catch (e) {
      return false;
    }
  }

  static Future<bool> importData() async {
    try {
      final pickedFile = await FilePicker.pickFile(
        type: FileType.any,
      );

      if (pickedFile == null) {
        return false;
      }

      final bytes = await pickedFile.readAsBytes();
      final content = utf8.decode(bytes);
      return await DBHelper.instance.importBackupJson(content);
    } catch (e) {
      return false;
    }
  }
}
