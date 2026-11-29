import 'package:flutter/material.dart';
import '../database/db_helper.dart';
import '../models/folder.dart';
import '../theme/app_theme.dart';

class CreateFolderScreen extends StatefulWidget {
  const CreateFolderScreen({super.key});

  @override
  State<CreateFolderScreen> createState() => _CreateFolderScreenState();
}

class _CreateFolderScreenState extends State<CreateFolderScreen> {
  final _nameController = TextEditingController();
  final _descController = TextEditingController();

  @override
  void dispose() {
    _nameController.dispose();
    _descController.dispose();
    super.dispose();
  }

  Future<void> _saveFolder() async {
    final name = _nameController.text.trim();
    if (name.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vui lòng nhập tên thư mục!')),
      );
      return;
    }

    final folder = Folder(
      name: name,
      description: _descController.text.trim(),
      createdAt: DateTime.now().toIso8601String(),
    );

    await DBHelper.instance.insertFolder(folder);
    if (mounted) {
      Navigator.pop(context, true);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Tạo thư mục mới'),
        actions: [
          IconButton(
            icon: const Icon(Icons.check, color: AppTheme.accentCyan, size: 28),
            onPressed: _saveFolder,
          ),
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [
            TextField(
              controller: _nameController,
              style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
              decoration: const InputDecoration(
                labelText: 'Tên thư mục *',
                hintText: 'Ví dụ: Tiếng Anh giao tiếp, Ôn thi THPTQG',
                prefixIcon: Icon(Icons.folder, color: AppTheme.accentCyan),
              ),
            ),
            const SizedBox(height: 16),
            TextField(
              controller: _descController,
              decoration: const InputDecoration(
                labelText: 'Mô tả thư mục (tùy chọn)',
                hintText: 'Ghi chú về các học phần trong thư mục này',
                prefixIcon: Icon(Icons.description, color: AppTheme.textMuted),
              ),
            ),
            const SizedBox(height: 24),
            ElevatedButton(
              onPressed: _saveFolder,
              child: const Text('Lưu thư mục'),
            ),
          ],
        ),
      ),
    );
  }
}
