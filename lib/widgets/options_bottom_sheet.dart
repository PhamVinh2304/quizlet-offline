import 'package:flutter/material.dart';
import '../models/study_options.dart';
import '../theme/app_theme.dart';

class OptionsBottomSheet extends StatefulWidget {
  final StudyOptions initialOptions;
  final ValueChanged<StudyOptions> onOptionsChanged;
  final VoidCallback? onResetProgress;
  final bool showQuestionTypes; // Can hide in pure Flashcard mode if desired, or keep available

  const OptionsBottomSheet({
    super.key,
    required this.initialOptions,
    required this.onOptionsChanged,
    this.onResetProgress,
    this.showQuestionTypes = true,
  });

  static Future<StudyOptions?> show(
    BuildContext context, {
    required StudyOptions initialOptions,
    required ValueChanged<StudyOptions> onOptionsChanged,
    VoidCallback? onResetProgress,
    bool showQuestionTypes = true,
  }) {
    return showModalBottomSheet<StudyOptions>(
      context: context,
      isScrollControlled: true,
      backgroundColor: AppTheme.cardBg,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (ctx) => OptionsBottomSheet(
        initialOptions: initialOptions,
        onOptionsChanged: onOptionsChanged,
        onResetProgress: onResetProgress,
        showQuestionTypes: showQuestionTypes,
      ),
    );
  }

  @override
  State<OptionsBottomSheet> createState() => _OptionsBottomSheetState();
}

class _OptionsBottomSheetState extends State<OptionsBottomSheet> {
  late bool _shuffle;
  late bool _autoTts;
  late bool _starredOnly;
  late AnswerWithMode _answerWith;
  late bool _enableFlashcards;
  late bool _enableMultipleChoice;
  late bool _enableWritten;

  @override
  void initState() {
    super.initState();
    _shuffle = widget.initialOptions.shuffle;
    _autoTts = widget.initialOptions.autoTts;
    _starredOnly = widget.initialOptions.starredOnly;
    _answerWith = widget.initialOptions.answerWith;
    _enableFlashcards = widget.initialOptions.enableFlashcards;
    _enableMultipleChoice = widget.initialOptions.enableMultipleChoice;
    _enableWritten = widget.initialOptions.enableWritten;
  }

  void _notifyChange() {
    final updated = StudyOptions(
      shuffle: _shuffle,
      autoTts: _autoTts,
      starredOnly: _starredOnly,
      answerWith: _answerWith,
      enableFlashcards: _enableFlashcards,
      enableMultipleChoice: _enableMultipleChoice,
      enableWritten: _enableWritten,
    );
    widget.onOptionsChanged(updated);
  }

  Widget _buildSectionTitle(String title) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 8),
      child: Text(
        title.toUpperCase(),
        style: const TextStyle(
          color: AppTheme.primaryBlue,
          fontSize: 12,
          fontWeight: FontWeight.bold,
          letterSpacing: 1.2,
        ),
      ),
    );
  }

  Widget _buildSwitchTile({
    required String title,
    required String subtitle,
    required bool value,
    required ValueChanged<bool>? onChanged,
    IconData? icon,
  }) {
    return Container(
      margin: const EdgeInsets.only(bottom: 8),
      decoration: BoxDecoration(
        color: AppTheme.surfaceBg,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppTheme.borderLight.withOpacity(0.5)),
      ),
      child: SwitchListTile(
        title: Text(title, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 15)),
        subtitle: Text(subtitle, style: const TextStyle(color: AppTheme.textMuted, fontSize: 12)),
        secondary: icon != null ? Icon(icon, color: value ? AppTheme.primaryBlue : AppTheme.textMuted) : null,
        value: value,
        onChanged: onChanged,
        activeColor: AppTheme.primaryBlue,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return DraggableScrollableSheet(
      initialChildSize: 0.85,
      minChildSize: 0.5,
      maxChildSize: 0.95,
      expand: false,
      builder: (context, scrollController) {
        return Container(
          decoration: const BoxDecoration(
            color: AppTheme.darkBg,
            borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
          ),
          child: Column(
            children: [
              // Header Drag Handle
              Container(
                margin: const EdgeInsets.only(top: 12, bottom: 8),
                width: 40,
                height: 4,
                decoration: BoxDecoration(
                  color: AppTheme.textMuted,
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
              // App Bar in Bottom Sheet
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text(
                      'Tùy chọn học tập',
                      style: TextStyle(
                        fontSize: 20,
                        fontWeight: FontWeight.bold,
                        color: Colors.white,
                      ),
                    ),
                    IconButton(
                      icon: const Icon(Icons.close, color: AppTheme.textSecondary),
                      onPressed: () => Navigator.pop(context),
                    ),
                  ],
                ),
              ),
              const Divider(color: AppTheme.borderLight, height: 1),
              // Body
              Expanded(
                child: ListView(
                  controller: scrollController,
                  padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
                  children: [
                    // --- PHẦN 1: CHUNG (GENERAL) ---
                    _buildSectionTitle('1. Chung (General)'),
                    _buildSwitchTile(
                      title: 'Trộn thuật ngữ (Shuffle)',
                      subtitle: 'Xáo trộn ngẫu nhiên thứ tự thẻ và câu hỏi',
                      icon: Icons.shuffle,
                      value: _shuffle,
                      onChanged: (val) {
                        setState(() => _shuffle = val);
                        _notifyChange();
                      },
                    ),
                    _buildSwitchTile(
                      title: 'Chuyển văn bản thành lời nói (TTS)',
                      subtitle: 'Tự động phát âm khi chuyển thẻ hoặc câu hỏi mới',
                      icon: Icons.volume_up_outlined,
                      value: _autoTts,
                      onChanged: (val) {
                        setState(() => _autoTts = val);
                        _notifyChange();
                      },
                    ),
                    _buildSwitchTile(
                      title: 'Chỉ học các thuật ngữ gắn sao (★)',
                      subtitle: 'Tập trung ôn luyện các thẻ bạn đã đánh dấu',
                      icon: Icons.star_border,
                      value: _starredOnly,
                      onChanged: (val) {
                        setState(() => _starredOnly = val);
                        _notifyChange();
                      },
                    ),
                    if (widget.onResetProgress != null)
                      Container(
                        margin: const EdgeInsets.only(top: 4, bottom: 16),
                        child: OutlinedButton.icon(
                          style: OutlinedButton.styleFrom(
                            foregroundColor: AppTheme.dangerRed,
                            side: const BorderSide(color: AppTheme.dangerRed),
                            padding: const EdgeInsets.symmetric(vertical: 14),
                          ),
                          onPressed: () {
                            showDialog(
                              context: context,
                              builder: (dCtx) => AlertDialog(
                                backgroundColor: AppTheme.cardBg,
                                title: const Text('Đặt lại tiến độ?'),
                                content: const Text(
                                  'Toàn bộ thẻ trong học phần này sẽ trở về trạng thái "Chưa học".',
                                  style: TextStyle(color: AppTheme.textSecondary),
                                ),
                                actions: [
                                  TextButton(
                                    onPressed: () => Navigator.pop(dCtx),
                                    child: const Text('Hủy'),
                                  ),
                                  ElevatedButton(
                                    style: ElevatedButton.styleFrom(
                                      backgroundColor: AppTheme.dangerRed,
                                    ),
                                    onPressed: () {
                                      Navigator.pop(dCtx);
                                      widget.onResetProgress!();
                                      ScaffoldMessenger.of(context).showSnackBar(
                                        const SnackBar(
                                          content: Text('Đã đặt lại tiến độ học phần về 0%!'),
                                          backgroundColor: AppTheme.dangerRed,
                                        ),
                                      );
                                    },
                                    child: const Text('Đặt lại'),
                                  ),
                                ],
                              ),
                            );
                          },
                          icon: const Icon(Icons.refresh),
                          label: const Text('Đặt lại tiến độ học tập (Reset)'),
                        ),
                      ),

                    const SizedBox(height: 12),
                    // --- PHẦN 2: TRẢ LỜI BẰNG (ANSWER WITH) ---
                    _buildSectionTitle('2. Trả lời bằng (Answer with)'),
                    Container(
                      decoration: BoxDecoration(
                        color: AppTheme.surfaceBg,
                        borderRadius: BorderRadius.circular(12),
                        border: Border.all(color: AppTheme.borderLight.withOpacity(0.5)),
                      ),
                      child: Column(
                        children: [
                          RadioListTile<AnswerWithMode>(
                            value: AnswerWithMode.definition,
                            groupValue: _answerWith,
                            activeColor: AppTheme.primaryBlue,
                            title: const Text('Định nghĩa (Definition)', style: TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: const Text('Hiện Thuật ngữ trước, bạn trả lời bằng Định nghĩa', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                            onChanged: (val) {
                              if (val != null) {
                                setState(() => _answerWith = val);
                                _notifyChange();
                              }
                            },
                          ),
                          const Divider(color: AppTheme.borderLight, height: 1),
                          RadioListTile<AnswerWithMode>(
                            value: AnswerWithMode.term,
                            groupValue: _answerWith,
                            activeColor: AppTheme.primaryBlue,
                            title: const Text('Thuật ngữ (Term)', style: TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: const Text('Hiện Định nghĩa trước, bạn trả lời bằng Thuật ngữ', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                            onChanged: (val) {
                              if (val != null) {
                                setState(() => _answerWith = val);
                                _notifyChange();
                              }
                            },
                          ),
                          const Divider(color: AppTheme.borderLight, height: 1),
                          RadioListTile<AnswerWithMode>(
                            value: AnswerWithMode.both,
                            groupValue: _answerWith,
                            activeColor: AppTheme.primaryBlue,
                            title: const Text('Cả hai (Both)', style: TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: const Text('Đảo chiều ngẫu nhiên giữa Thuật ngữ và Định nghĩa', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                            onChanged: (val) {
                              if (val != null) {
                                setState(() => _answerWith = val);
                                _notifyChange();
                              }
                            },
                          ),
                        ],
                      ),
                    ),

                    const SizedBox(height: 16),
                    // --- PHẦN 3: LOẠI CÂU HỎI (QUESTION TYPES) ---
                    if (widget.showQuestionTypes) ...[
                      _buildSectionTitle('3. Loại câu hỏi (Question types)'),
                      _buildSwitchTile(
                        title: 'Thẻ ghi nhớ (Flashcards)',
                        subtitle: 'Tự đánh giá Đã biết / Chưa biết xen kẽ trong phiên học',
                        icon: Icons.view_carousel_outlined,
                        value: _enableFlashcards,
                        onChanged: (val) {
                          // Ensure at least 1 remains enabled
                          if (!val && !_enableMultipleChoice && !_enableWritten) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(content: Text('Phải giữ ít nhất 1 loại câu hỏi được bật!')),
                            );
                            return;
                          }
                          setState(() => _enableFlashcards = val);
                          _notifyChange();
                        },
                      ),
                      _buildSwitchTile(
                        title: 'Nhiều lựa chọn (Multiple Choice)',
                        subtitle: 'Trắc nghiệm 4 đáp án A, B, C, D trực quan',
                        icon: Icons.list_alt,
                        value: _enableMultipleChoice,
                        onChanged: (val) {
                          if (!val && !_enableFlashcards && !_enableWritten) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(content: Text('Phải giữ ít nhất 1 loại câu hỏi được bật!')),
                            );
                            return;
                          }
                          setState(() => _enableMultipleChoice = val);
                          _notifyChange();
                        },
                      ),
                      _buildSwitchTile(
                        title: 'Tự luận (Written)',
                        subtitle: 'Ô nhập văn bản tự gõ chính xác đáp án (có nút "Không biết")',
                        icon: Icons.edit_note,
                        value: _enableWritten,
                        onChanged: (val) {
                          if (!val && !_enableFlashcards && !_enableMultipleChoice) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(content: Text('Phải giữ ít nhất 1 loại câu hỏi được bật!')),
                            );
                            return;
                          }
                          setState(() => _enableWritten = val);
                          _notifyChange();
                        },
                      ),
                    ],

                    const SizedBox(height: 24),
                    ElevatedButton(
                      onPressed: () => Navigator.pop(context),
                      child: const Text('Áp dụng tùy chọn'),
                    ),
                    const SizedBox(height: 20),
                  ],
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
