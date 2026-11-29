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

      final result = await Share.shareXFiles(
        [XFile(file.path)],
        text: 'Bản sao lưu Quizlet Offline - $nowStr',
        subject: 'Quizlet Backup Data',
      );

      return result.status == ShareResultStatus.success || result.status == ShareResultStatus.dismissed;
    } catch (e) {
      return false;
    }
  }

  static Future<bool> importData() async {
    try {
      final result = await FilePicker.platform.pickFiles(
        type: FileType.any,
      );

      if (result == null || result.files.single.path == null) {
        return false;
      }

      final file = File(result.files.single.path!);
      final content = await file.readAsString();
      return await DBHelper.instance.importBackupJson(content);
    } catch (e) {
      return false;
    }
  }
}
