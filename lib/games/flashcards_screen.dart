import 'dart:async';
import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/study_options.dart';
import '../theme/app_theme.dart';
import '../services/tts_service.dart';
import '../database/db_helper.dart';
import '../widgets/options_bottom_sheet.dart';

class FlashcardsScreen extends StatefulWidget {
  final StudySet set;
  final StudyOptions initialOptions;

  const FlashcardsScreen({
    super.key,
    required this.set,
    required this.initialOptions,
  });

  @override
  State<FlashcardsScreen> createState() => _FlashcardsScreenState();
}

class _FlashcardsScreenState extends State<FlashcardsScreen> with SingleTickerProviderStateMixin {
  late StudyOptions _options;
  late List<Flashcard> _cards;
  int _currentIndex = 0;
  bool _isFlipped = false;
  int _knownCount = 0;
  int _learningCount = 0;
  bool _isCompleted = false;

  // Auto play
  bool _isAutoPlaying = false;
  Timer? _autoPlayTimer;

  // Animation controller for 3D flip
  late AnimationController _flipController;
  late Animation<double> _flipAnimation;

  @override
  void initState() {
    super.initState();
    _options = widget.initialOptions;
    _setupCards();

    _flipController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 350),
    );
    _flipAnimation = Tween<double>(begin: 0.0, end: 1.0).animate(_flipController);

    _flipAnimation.addStatusListener((status) {
      if (status == AnimationStatus.completed) {
        _isFlipped = true;
      } else if (status == AnimationStatus.dismissed) {
        _isFlipped = false;
      }
    });

    WidgetsBinding.instance.addPostFrameCallback((_) {
      _triggerTtsIfNeeded();
    });
  }

  void _setupCards() {
    List<Flashcard> list = List.from(widget.set.cards);

    if (_options.starredOnly) {
      list = list.where((c) => c.isStarred).toList();
      if (list.isEmpty) {
        list = List.from(widget.set.cards); // fallback if no starred
      }
    }

    if (_options.shuffle) {
      list.shuffle(Random());
    }

    _cards = list;
    _currentIndex = 0;
    _knownCount = 0;
    _learningCount = 0;
    _isCompleted = false;
  }

  @override
  void dispose() {
    _autoPlayTimer?.cancel();
    _flipController.dispose();
    super.dispose();
  }

  void _triggerTtsIfNeeded() {
    if (!_options.autoTts || _cards.isEmpty || _currentIndex >= _cards.length) return;
    final card = _cards[_currentIndex];
    final text = _getFrontText(card);
    TTSService.instance.speak(text);
  }

  String _getFrontText(Flashcard card) {
    if (_options.answerWith == AnswerWithMode.term) {
      return card.definition;
    }
    return card.term;
  }

  String _getBackText(Flashcard card) {
    if (_options.answerWith == AnswerWithMode.term) {
      return card.term;
    }
    return card.definition;
  }

  void _toggleFlip() {
    if (_flipController.isAnimating) return;
    if (_isFlipped) {
      _flipController.reverse();
    } else {
      _flipController.forward();
    }
  }

  void _markCard(bool known) async {
    if (_currentIndex >= _cards.length) return;
    final card = _cards[_currentIndex];

    // Update DB status
    final newStatus = known ? 'mastered' : 'learning';
    await DBHelper.instance.updateCardStatus(card.id!, newStatus);

    if (known) {
      _knownCount++;
    } else {
      _learningCount++;
    }

    if (_currentIndex + 1 < _cards.length) {
      setState(() {
        _currentIndex++;
        _isFlipped = false;
        _flipController.reset();
      });
      _triggerTtsIfNeeded();
    } else {
      // Completed session
      _autoPlayTimer?.cancel();
      _isAutoPlaying = false;
      await DBHelper.instance.addGems(15);
      await DBHelper.instance.updateStreakOnStudy();
      setState(() {
        _isCompleted = true;
      });
    }
  }

  void _toggleAutoPlay() {
    setState(() {
      _isAutoPlaying = !_isAutoPlaying;
    });

    if (_isAutoPlaying) {
      _autoPlayTimer?.cancel();
      _autoPlayTimer = Timer.periodic(const Duration(milliseconds: 2500), (timer) {
        if (_isCompleted) {
          timer.cancel();
          return;
        }
        if (!_isFlipped) {
          _toggleFlip();
        } else {
          _markCard(true); // Automatically advances as known in auto-play
        }
      });
    } else {
      _autoPlayTimer?.cancel();
    }
  }

  void _openOptions() {
    OptionsBottomSheet.show(
      context,
      initialOptions: _options,
      onOptionsChanged: (newOpts) {
        setState(() {
          _options = newOpts;
          _setupCards();
        });
      },
      showQuestionTypes: false,
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_cards.isEmpty) {
      return Scaffold(
        appBar: AppBar(title: const Text('Thẻ ghi nhớ')),
        body: const Center(child: Text('Không có thẻ nào để học!')),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: Text('${_currentIndex + 1} / ${_cards.length}'),
        actions: [
          IconButton(
            icon: Icon(
              _isAutoPlaying ? Icons.pause_circle_filled : Icons.play_circle_outline,
              color: _isAutoPlaying ? AppTheme.accentCyan : Colors.white,
            ),
            tooltip: _isAutoPlaying ? 'Tạm dừng tự động' : 'Tự động chạy (Auto-play)',
            onPressed: _toggleAutoPlay,
          ),
          IconButton(
            icon: const Icon(Icons.settings_outlined),
            tooltip: 'Tùy chọn',
            onPressed: _openOptions,
          ),
        ],
      ),
      body: _isCompleted ? _buildCompletionView() : _buildStudyView(),
    );
  }

  Widget _buildStudyView() {
    final card = _cards[_currentIndex];
    final frontText = _getFrontText(card);
    final backText = _getBackText(card);

    return Column(
      children: [
        // Top counters
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: AppTheme.warningOrange.withOpacity(0.15),
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: AppTheme.warningOrange),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.refresh, color: AppTheme.warningOrange, size: 16),
                    const SizedBox(width: 6),
                    Text('Đang học: $_learningCount', style: const TextStyle(color: AppTheme.warningOrange, fontWeight: FontWeight.bold)),
                  ],
                ),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: AppTheme.successGreen.withOpacity(0.15),
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: AppTheme.successGreen),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.check, color: AppTheme.successGreen, size: 16),
                    const SizedBox(width: 6),
                    Text('Đã biết: $_knownCount', style: const TextStyle(color: AppTheme.successGreen, fontWeight: FontWeight.bold)),
                  ],
                ),
              ),
            ],
          ),
        ),

        // Progress bar
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 4),
          child: ClipRRect(
            borderRadius: BorderRadius.circular(4),
            child: LinearProgressIndicator(
              value: (_currentIndex + 1) / _cards.length,
              minHeight: 6,
              backgroundColor: AppTheme.surfaceBg,
              valueColor: const AlwaysStoppedAnimation<Color>(AppTheme.primaryBlue),
            ),
          ),
        ),

        // 3D Flip Card with Dismissible (Swipe Left = Learning, Swipe Right = Known)
        Expanded(
          child: Center(
            child: Dismissible(
              key: ValueKey('card_${card.id}_$_currentIndex'),
              direction: DismissDirection.horizontal,
              onDismissed: (direction) {
                if (direction == DismissDirection.endToStart) {
                  // Swiped Left
                  _markCard(false);
                } else {
                  // Swiped Right
                  _markCard(true);
                }
              },
              background: Container(
                margin: const EdgeInsets.all(24),
                decoration: BoxDecoration(
                  color: AppTheme.successGreen.withOpacity(0.3),
                  borderRadius: BorderRadius.circular(24),
                  border: Border.all(color: AppTheme.successGreen, width: 2),
                ),
                alignment: Alignment.centerLeft,
                padding: const EdgeInsets.only(left: 32),
                child: const Row(
                  children: [
                    Icon(Icons.check_circle, color: AppTheme.successGreen, size: 40),
                    SizedBox(width: 12),
                    Text('ĐÃ BIẾT', style: TextStyle(color: AppTheme.successGreen, fontWeight: FontWeight.bold, fontSize: 18)),
                  ],
                ),
              ),
              secondaryBackground: Container(
                margin: const EdgeInsets.all(24),
                decoration: BoxDecoration(
                  color: AppTheme.warningOrange.withOpacity(0.3),
                  borderRadius: BorderRadius.circular(24),
                  border: Border.all(color: AppTheme.warningOrange, width: 2),
                ),
                alignment: Alignment.centerRight,
                padding: const EdgeInsets.only(right: 32),
                child: const Row(
                  mainAxisAlignment: MainAxisAlignment.end,
                  children: [
                    Text('ĐANG HỌC', style: TextStyle(color: AppTheme.warningOrange, fontWeight: FontWeight.bold, fontSize: 18)),
                    SizedBox(width: 12),
                    Icon(Icons.refresh, color: AppTheme.warningOrange, size: 40),
                  ],
                ),
              ),
              child: GestureDetector(
                onTap: _toggleFlip,
                child: AnimatedBuilder(
                  animation: _flipAnimation,
                  builder: (context, child) {
                    final angle = _flipAnimation.value * pi;
                    final isUnder = angle > (pi / 2);

                    return Transform(
                      transform: Matrix4.identity()
                        ..setEntry(3, 2, 0.001)
                        ..rotateY(angle),
                      alignment: Alignment.center,
                      child: isUnder
                          ? Transform(
                              transform: Matrix4.identity()..rotateY(pi),
                              alignment: Alignment.center,
                              child: _buildCardFace(backText, isBack: true, card: card),
                            )
                          : _buildCardFace(frontText, isBack: false, card: card),
                    );
                  },
                ),
              ),
            ),
          ),
        ),

        // Bottom Controls
        Padding(
          padding: const EdgeInsets.all(24),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceEvenly,
            children: [
              // Still learning button (Vuốt trái)
              Expanded(
                child: ElevatedButton.icon(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppTheme.cardBg,
                    foregroundColor: AppTheme.warningOrange,
                    side: const BorderSide(color: AppTheme.warningOrange, width: 1.5),
                    padding: const EdgeInsets.symmetric(vertical: 16),
                  ),
                  onPressed: () => _markCard(false),
                  icon: const Icon(Icons.close),
                  label: const Text('Đang học (←)'),
                ),
              ),
              const SizedBox(width: 16),
              // Flip shortcut
              IconButton(
                style: IconButton.styleFrom(
                  backgroundColor: AppTheme.surfaceBg,
                  padding: const EdgeInsets.all(16),
                ),
                icon: const Icon(Icons.flip, color: AppTheme.accentCyan),
                tooltip: 'Lật thẻ',
                onPressed: _toggleFlip,
              ),
              const SizedBox(width: 16),
              // Know button (Vuốt phải)
              Expanded(
                child: ElevatedButton.icon(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppTheme.primaryBlue,
                    foregroundColor: Colors.white,
                    padding: const EdgeInsets.symmetric(vertical: 16),
                  ),
                  onPressed: () => _markCard(true),
                  icon: const Icon(Icons.check),
                  label: const Text('Đã biết (→)'),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildCardFace(String text, {required bool isBack, required Flashcard card}) {
    return Container(
      width: double.infinity,
      height: 380,
      margin: const EdgeInsets.symmetric(horizontal: 20),
      padding: const EdgeInsets.all(24),
      decoration: BoxDecoration(
        color: AppTheme.cardBg,
        borderRadius: BorderRadius.circular(24),
        border: Border.all(
          color: isBack ? AppTheme.accentCyan : AppTheme.primaryBlue.withOpacity(0.6),
          width: 2,
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.4),
            blurRadius: 16,
            offset: const Offset(0, 8),
          ),
        ],
      ),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: isBack ? AppTheme.accentCyan.withOpacity(0.15) : AppTheme.primaryBlue.withOpacity(0.15),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  isBack ? 'Định nghĩa' : 'Thuật ngữ',
                  style: TextStyle(
                    color: isBack ? AppTheme.accentCyan : AppTheme.primaryBlue,
                    fontWeight: FontWeight.bold,
                    fontSize: 12,
                  ),
                ),
              ),
              Row(
                children: [
                  IconButton(
                    icon: Icon(
                      card.isStarred ? Icons.star : Icons.star_border,
                      color: card.isStarred ? AppTheme.gemGold : AppTheme.textMuted,
                    ),
                    onPressed: () async {
                      await DBHelper.instance.toggleCardStar(card.id!, !card.isStarred);
                      setState(() {
                        final idx = _cards.indexOf(card);
                        if (idx != -1) {
                          _cards[idx] = card.copyWith(isStarred: !card.isStarred);
                        }
                      });
                    },
                  ),
                  IconButton(
                    icon: const Icon(Icons.volume_up, color: Colors.white),
                    onPressed: () => TTSService.instance.speak(text),
                  ),
                ],
              ),
            ],
          ),
          Expanded(
            child: Center(
              child: SingleChildScrollView(
                child: Text(
                  text,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontSize: isBack ? 20 : 26,
                    fontWeight: FontWeight.bold,
                    color: Colors.white,
                    height: 1.3,
                  ),
                ),
              ),
            ),
          ),
          Text(
            'Chạm để lật thẻ • Vuốt trái / phải để đánh giá',
            style: TextStyle(color: AppTheme.textMuted.withOpacity(0.7), fontSize: 11),
          ),
        ],
      ),
    );
  }

  Widget _buildCompletionView() {
    final total = _cards.length;
    final percent = total > 0 ? ((_knownCount / total) * 100).toInt() : 0;

    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                color: AppTheme.successGreen.withOpacity(0.2),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.celebration, color: AppTheme.gemGold, size: 60),
            ),
            const SizedBox(height: 20),
            const Text(
              'Xuất sắc! Bạn đã ôn xong vòng này',
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 10),
            Text(
              'Bạn đã thuộc $_knownCount / $total thẻ ($percent%)',
              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 16),
            ),
            const SizedBox(height: 8),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                color: AppTheme.gemGold.withOpacity(0.15),
                borderRadius: BorderRadius.circular(16),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.diamond, color: AppTheme.gemGold, size: 18),
                  SizedBox(width: 6),
                  Text('+15 Đá quý', style: TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold)),
                ],
              ),
            ),
            const SizedBox(height: 32),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    onPressed: () {
                      setState(() {
                        _setupCards();
                      });
                    },
                    child: const Text('Học lại từ đầu'),
                  ),
                ),
                const SizedBox(width: 16),
                Expanded(
                  child: ElevatedButton(
                    onPressed: () => Navigator.pop(context),
                    child: const Text('Hoàn tất'),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
