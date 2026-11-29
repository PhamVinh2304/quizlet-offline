import 'package:flutter/material.dart';
import '../database/db_helper.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/folder.dart';
import '../theme/app_theme.dart';

class CreateSetScreen extends StatefulWidget {
  final StudySet? initialSet;

  const CreateSetScreen({super.key, this.initialSet});

  @override
  State<CreateSetScreen> createState() => _CreateSetScreenState();
}

class _CardInputHolder {
  final TextEditingController termController;
  final TextEditingController defController;

  _CardInputHolder({String term = '', String def = ''})
      : termController = TextEditingController(text: term),
        defController = TextEditingController(text: def);

  void dispose() {
    termController.dispose();
    defController.dispose();
  }
}

class _CreateSetScreenState extends State<CreateSetScreen> {
  final _titleController = TextEditingController();
  final _descController = TextEditingController();
  final List<_CardInputHolder> _cardInputs = [];
  List<Folder> _folders = [];
  int? _selectedFolderId;
  bool _isBatchMode = false;
  final _batchTextController = TextEditingController();

  @override
  void initState() {
    super.initState();
    _loadFolders();

    if (widget.initialSet != null) {
      _titleController.text = widget.initialSet!.title;
      _descController.text = widget.initialSet!.description;
      _selectedFolderId = widget.initialSet!.folderId;
      for (final card in widget.initialSet!.cards) {
        _cardInputs.add(_CardInputHolder(term: card.term, def: card.definition));
      }
    } else {
      // Default with 3 empty card inputs
      _cardInputs.add(_CardInputHolder());
      _cardInputs.add(_CardInputHolder());
      _cardInputs.add(_CardInputHolder());
    }
  }

  Future<void> _loadFolders() async {
    final list = await DBHelper.instance.getAllFolders();
    setState(() => _folders = list);
  }

  @override
  void dispose() {
    _titleController.dispose();
    _descController.dispose();
    _batchTextController.dispose();
    for (final holder in _cardInputs) {
      holder.dispose();
    }
    super.dispose();
  }

  void _addNewCardRow() {
    setState(() {
      _cardInputs.add(_CardInputHolder());
    });
  }

  void _removeCardRow(int index) {
    if (_cardInputs.length <= 2) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Học phần cần có ít nhất 2 thẻ!')),
      );
      return;
    }
    setState(() {
      final removed = _cardInputs.removeAt(index);
      removed.dispose();
    });
  }

  void _parseBatchText() {
    final text = _batchTextController.text.trim();
    if (text.isEmpty) return;

    final lines = text.split('\n');
    List<_CardInputHolder> parsedHolders = [];

    for (final line in lines) {
      final trimmed = line.trim();
      if (trimmed.isEmpty) continue;

      // Detect separator: Tab '\t', hyphen ' - ', colon ' : ', or comma
      String term = '';
      String def = '';

      if (trimmed.contains('\t')) {
        final parts = trimmed.split('\t');
        term = parts[0].trim();
        def = parts.sublist(1).join('\t').trim();
      } else if (trimmed.contains(' - ')) {
        final parts = trimmed.split(' - ');
        term = parts[0].trim();
        def = parts.sublist(1).join(' - ').trim();
      } else if (trimmed.contains(' : ')) {
        final parts = trimmed.split(' : ');
        term = parts[0].trim();
        def = parts.sublist(1).join(' : ').trim();
      } else if (trimmed.contains(',')) {
        final parts = trimmed.split(',');
        term = parts[0].trim();
        def = parts.sublist(1).join(',').trim();
      } else {
        term = trimmed;
        def = '';
      }

      if (term.isNotEmpty) {
        parsedHolders.add(_CardInputHolder(term: term, def: def));
      }
    }

    if (parsedHolders.isNotEmpty) {
      setState(() {
        for (final h in _cardInputs) {
          h.dispose();
        }
        _cardInputs.clear();
        _cardInputs.addAll(parsedHolders);
        _isBatchMode = false;
      });
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Đã phân tích thành công ${parsedHolders.length} thẻ!'),
          backgroundColor: AppTheme.successGreen,
        ),
      );
    }
  }

  Future<void> _saveSet() async {
    final title = _titleController.text.trim();
    if (title.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vui lòng nhập tiêu đề học phần!')),
      );
      return;
    }

    List<Flashcard> validCards = [];
    for (final h in _cardInputs) {
      final term = h.termController.text.trim();
      final def = h.defController.text.trim();
      if (term.isNotEmpty && def.isNotEmpty) {
        validCards.add(Flashcard(
          setId: 0,
          term: term,
          definition: def,
        ));
      }
    }

    if (validCards.length < 2) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Vui lòng điền ít nhất 2 thẻ hoàn chỉnh (cả thuật ngữ & định nghĩa)!')),
      );
      return;
    }

    final newSet = StudySet(
      id: widget.initialSet?.id,
      title: title,
      description: _descController.text.trim(),
      folderId: _selectedFolderId,
      createdAt: widget.initialSet?.createdAt ?? DateTime.now().toIso8601String(),
    );

    if (widget.initialSet == null) {
      await DBHelper.instance.insertSet(newSet, validCards);
      await DBHelper.instance.addGems(20); // Reward for creating a set
    } else {
      await DBHelper.instance.updateSet(newSet);
      // Delete old cards and re-insert
      await DBHelper.instance.deleteSet(widget.initialSet!.id!);
      await DBHelper.instance.insertSet(newSet, validCards);
    }

    if (mounted) {
      Navigator.pop(context, true);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(widget.initialSet == null ? 'Tạo học phần mới' : 'Chỉnh sửa học phần'),
        actions: [
          IconButton(
            icon: const Icon(Icons.check, color: AppTheme.accentCyan, size: 28),
            onPressed: _saveSet,
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // Title input
          TextField(
            controller: _titleController,
            style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
            decoration: const InputDecoration(
              labelText: 'Tiêu đề học phần *',
              hintText: 'Ví dụ: Từ vựng IELTS chủ đề Environment',
            ),
          ),
          const SizedBox(height: 12),
          // Description input
          TextField(
            controller: _descController,
            decoration: const InputDecoration(
              labelText: 'Mô tả (tùy chọn)',
              hintText: 'Thêm ghi chú hoặc thông tin cho học phần này',
            ),
          ),
          const SizedBox(height: 12),
          // Folder dropdown
          if (_folders.isNotEmpty) ...[
            DropdownButtonFormField<int?>(
              value: _selectedFolderId,
              decoration: const InputDecoration(
                labelText: 'Thư mục (Tài liệu)',
              ),
              dropdownColor: AppTheme.cardBg,
              items: [
                const DropdownMenuItem(value: null, child: Text('Không thuộc thư mục nào')),
                ..._folders.map((f) => DropdownMenuItem(
                      value: f.id,
                      child: Text(f.name),
                    )),
              ],
              onChanged: (val) => setState(() => _selectedFolderId = val),
            ),
            const SizedBox(height: 16),
          ],

          // Toggle Mode Button (Manual vs Batch Paste)
          Container(
            padding: const EdgeInsets.all(6),
            decoration: BoxDecoration(
              color: AppTheme.surfaceBg,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Row(
              children: [
                Expanded(
                  child: InkWell(
                    onTap: () => setState(() => _isBatchMode = false),
                    borderRadius: BorderRadius.circular(8),
                    child: Container(
                      padding: const EdgeInsets.symmetric(vertical: 10),
                      alignment: Alignment.center,
                      decoration: BoxDecoration(
                        color: !_isBatchMode ? AppTheme.primaryBlue : Colors.transparent,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: const Text('Nhập từng thẻ', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                    ),
                  ),
                ),
                Expanded(
                  child: InkWell(
                    onTap: () => setState(() => _isBatchMode = true),
                    borderRadius: BorderRadius.circular(8),
                    child: Container(
                      padding: const EdgeInsets.symmetric(vertical: 10),
                      alignment: Alignment.center,
                      decoration: BoxDecoration(
                        color: _isBatchMode ? AppTheme.primaryBlue : Colors.transparent,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: const Text('Dán hàng loạt (- hoặc Tab)', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),

          // If Batch Mode
          if (_isBatchMode) ...[
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: AppTheme.cardBg,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: AppTheme.primaryBlue.withOpacity(0.5)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text('Dán văn bản có định dạng:', style: TextStyle(fontWeight: FontWeight.bold)),
                  const SizedBox(height: 6),
                  const Text(
                    'Mỗi dòng một thẻ. Phân cách giữa Thuật ngữ và Định nghĩa bằng dấu gạch ngang " - " hoặc dấu "Tab" hoặc " : ".\nVí dụ:\nHello - Xin chào\nGoodbye - Tạm biệt',
                    style: TextStyle(color: AppTheme.textMuted, fontSize: 12),
                  ),
                  const SizedBox(height: 12),
                  TextField(
                    controller: _batchTextController,
                    maxLines: 8,
                    decoration: const InputDecoration(
                      hintText: 'Dán văn bản của bạn vào đây...',
                    ),
                  ),
                  const SizedBox(height: 12),
                  ElevatedButton.icon(
                    onPressed: _parseBatchText,
                    icon: const Icon(Icons.flash_auto),
                    label: const Text('Tự động tách thẻ'),
                  ),
                ],
              ),
            ),
          ] else ...[
            // Manual Card Inputs
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'Danh sách thẻ (${_cardInputs.length})',
                  style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                ),
                TextButton.icon(
                  onPressed: _addNewCardRow,
                  icon: const Icon(Icons.add, color: AppTheme.accentCyan),
                  label: const Text('Thêm thẻ', style: TextStyle(color: AppTheme.accentCyan)),
                ),
              ],
            ),
            const SizedBox(height: 8),

            ...List.generate(_cardInputs.length, (index) {
              final holder = _cardInputs[index];

              return Container(
                margin: const EdgeInsets.only(bottom: 14),
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: AppTheme.cardBg,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: AppTheme.borderLight),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text('Thẻ ${index + 1}', style: const TextStyle(color: AppTheme.primaryBlue, fontWeight: FontWeight.bold)),
                        IconButton(
                          icon: const Icon(Icons.delete_outline, color: AppTheme.dangerRed, size: 20),
                          onPressed: () => _removeCardRow(index),
                        ),
                      ],
                    ),
                    TextField(
                      controller: holder.termController,
                      decoration: const InputDecoration(
                        labelText: 'Thuật ngữ (Từ vựng / Câu hỏi)',
                        isDense: true,
                      ),
                    ),
                    const SizedBox(height: 10),
                    TextField(
                      controller: holder.defController,
                      decoration: const InputDecoration(
                        labelText: 'Định nghĩa (Nghĩa / Đáp án)',
                        isDense: true,
                      ),
                    ),
                  ],
                ),
              );
            }),

            const SizedBox(height: 12),
            OutlinedButton.icon(
              onPressed: _addNewCardRow,
              icon: const Icon(Icons.add),
              label: const Text('Thêm thẻ mới'),
            ),
          ],
          const SizedBox(height: 40),
        ],
      ),
    );
  }
}
