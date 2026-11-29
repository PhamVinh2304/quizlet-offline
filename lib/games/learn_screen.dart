import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/study_options.dart';
import '../theme/app_theme.dart';
import '../services/tts_service.dart';
import '../database/db_helper.dart';
import '../widgets/options_bottom_sheet.dart';

enum QuestionKind {
  flashcard,
  multipleChoice,
  written,
}

class LearnScreen extends StatefulWidget {
  final StudySet set;
  final StudyOptions initialOptions;

  const LearnScreen({
    super.key,
    required this.set,
    required this.initialOptions,
  });

  @override
  State<LearnScreen> createState() => _LearnScreenState();
}

class _LearnScreenState extends State<LearnScreen> {
  late StudyOptions _options;
  late List<Flashcard> _cards;
  final Map<int, int> _cardMasteryLevel = {}; // 0 = unlearned, 1 = learning, 2 = mastered
  int _currentIndex = 0;
  bool _isFinished = false;

  // Current Question Data
  QuestionKind _currentKind = QuestionKind.multipleChoice;
  late Flashcard _currentCard;
  late String _questionText;
  late String _correctAnswer;
  List<String> _mcChoices = [];
  String? _selectedChoice;
  bool _answered = false;
  bool _isAnswerCorrect = false;

  // Written answer
  final TextEditingController _writtenController = TextEditingController();
  bool _showWrittenCorrection = false;

  @override
  void initState() {
    super.initState();
    _options = widget.initialOptions;
    _initLearnSession();
  }

  @override
  void dispose() {
    _writtenController.dispose();
    super.dispose();
  }

  void _initLearnSession() {
    List<Flashcard> list = List.from(widget.set.cards);
    if (_options.starredOnly) {
      list = list.where((c) => c.isStarred).toList();
      if (list.isEmpty) list = List.from(widget.set.cards);
    }
    if (_options.shuffle) {
      list.shuffle(Random());
    }

    _cards = list;
    for (final c in _cards) {
      _cardMasteryLevel[c.id!] = (c.status == 'mastered') ? 2 : (c.status == 'learning' ? 1 : 0);
    }
    _currentIndex = 0;
    _isFinished = false;

    _prepareNextQuestion();
  }

  List<Flashcard> get _unmasteredCards =>
      _cards.where((c) => (_cardMasteryLevel[c.id!] ?? 0) < 2).toList();

  int get _masteredCardsCount =>
      _cards.where((c) => (_cardMasteryLevel[c.id!] ?? 0) >= 2).length;

  void _prepareNextQuestion() {
    final unmastered = _unmasteredCards;
    if (unmastered.isEmpty) {
      _completeSession();
      return;
    }

    if (_currentIndex >= unmastered.length) {
      _currentIndex = 0;
    }

    _currentCard = unmastered[_currentIndex];
    _answered = false;
    _selectedChoice = null;
    _showWrittenCorrection = false;
    _writtenController.clear();

    // Determine Question & Answer orientation
    bool askTerm;
    if (_options.answerWith == AnswerWithMode.term) {
      askTerm = false; // Question is Definition, answer is Term
    } else if (_options.answerWith == AnswerWithMode.definition) {
      askTerm = true; // Question is Term, answer is Definition
    } else {
      askTerm = Random().nextBool();
    }

    _questionText = askTerm ? _currentCard.term : _currentCard.definition;
    _correctAnswer = askTerm ? _currentCard.definition : _currentCard.term;

    // Pick Question Kind among enabled options
    List<QuestionKind> availableKinds = [];
    if (_options.enableMultipleChoice) availableKinds.add(QuestionKind.multipleChoice);
    if (_options.enableWritten) availableKinds.add(QuestionKind.written);
    if (_options.enableFlashcards) availableKinds.add(QuestionKind.flashcard);

    if (availableKinds.isEmpty) {
      availableKinds.add(QuestionKind.multipleChoice);
    }

    _currentKind = availableKinds[Random().nextInt(availableKinds.length)];

    // Setup Multiple Choice distractors if needed
    if (_currentKind == QuestionKind.multipleChoice) {
      final otherCards = _cards.where((c) => c.id != _currentCard.id).toList()..shuffle();
      Set<String> optionsSet = {_correctAnswer};
      for (final other in otherCards) {
        final distractor = askTerm ? other.definition : other.term;
        optionsSet.add(distractor);
        if (optionsSet.length >= 4) break;
      }
      _mcChoices = optionsSet.toList()..shuffle();
    }

    if (_options.autoTts) {
      TTSService.instance.speak(_questionText);
    }

    setState(() {});
  }

  void _handleAnswer(bool correct) async {
    _answered = true;
    _isAnswerCorrect = correct;

    final currentLevel = _cardMasteryLevel[_currentCard.id!] ?? 0;
    if (correct) {
      final nextLevel = min(2, currentLevel + 1);
      _cardMasteryLevel[_currentCard.id!] = nextLevel;
      if (nextLevel == 2) {
        await DBHelper.instance.updateCardStatus(_currentCard.id!, 'mastered');
      } else {
        await DBHelper.instance.updateCardStatus(_currentCard.id!, 'learning');
      }
    } else {
      // Degrade to learning if wrong
      _cardMasteryLevel[_currentCard.id!] = 1;
      await DBHelper.instance.updateCardStatus(_currentCard.id!, 'learning');
    }

    setState(() {});
  }

  void _proceedNext() {
    _currentIndex++;
    _prepareNextQuestion();
  }

  void _completeSession() async {
    await DBHelper.instance.addGems(30);
    await DBHelper.instance.updateStreakOnStudy();
    setState(() {
      _isFinished = true;
    });
  }

  void _openOptions() {
    OptionsBottomSheet.show(
      context,
      initialOptions: _options,
      onOptionsChanged: (newOpts) {
        setState(() {
          _options = newOpts;
          _initLearnSession();
        });
      },
      showQuestionTypes: true,
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_cards.isEmpty) {
      return Scaffold(
        appBar: AppBar(title: const Text('Học')),
        body: const Center(child: Text('Học phần trống')),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: const Text('Chế độ Học (Learn)'),
        actions: [
          IconButton(
            icon: const Icon(Icons.settings_outlined),
            onPressed: _openOptions,
          ),
        ],
      ),
      body: _isFinished ? _buildSuccessView() : _buildActiveQuestionView(),
    );
  }

  Widget _buildActiveQuestionView() {
    final progress = _cards.isEmpty ? 0.0 : (_masteredCardsCount / _cards.length);

    return Column(
      children: [
        // Overall Mastery Progress
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    'Đã thành thạo: $_masteredCardsCount / ${_cards.length} thuật ngữ',
                    style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13, color: AppTheme.successGreen),
                  ),
                  Text(
                    '${(progress * 100).toInt()}%',
                    style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13, color: AppTheme.successGreen),
                  ),
                ],
              ),
              const SizedBox(height: 6),
              ClipRRect(
                borderRadius: BorderRadius.circular(4),
                child: LinearProgressIndicator(
                  value: progress,
                  minHeight: 6,
                  backgroundColor: AppTheme.surfaceBg,
                  valueColor: const AlwaysStoppedAnimation<Color>(AppTheme.successGreen),
                ),
              ),
            ],
          ),
        ),

        // Question Container
        Expanded(
          child: ListView(
            padding: const EdgeInsets.all(20),
            children: [
              // Question Card
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(22),
                decoration: BoxDecoration(
                  color: AppTheme.cardBg,
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(color: AppTheme.borderLight),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                          decoration: BoxDecoration(
                            color: AppTheme.primaryBlue.withOpacity(0.15),
                            borderRadius: BorderRadius.circular(8),
                          ),
                          child: Text(
                            _getQuestionTypeLabel(),
                            style: const TextStyle(color: AppTheme.primaryBlue, fontWeight: FontWeight.bold, fontSize: 11),
                          ),
                        ),
                        IconButton(
                          icon: const Icon(Icons.volume_up, color: AppTheme.textSecondary),
                          onPressed: () => TTSService.instance.speak(_questionText),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Text(
                      _questionText,
                      style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white),
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 20),

              // Render question interactive input based on type
              if (_currentKind == QuestionKind.multipleChoice)
                _buildMultipleChoiceArea()
              else if (_currentKind == QuestionKind.written)
                _buildWrittenArea()
              else
                _buildFlashcardArea(),
            ],
          ),
        ),

        // Bottom Continue Button if answered
        if (_answered)
          Container(
            padding: const EdgeInsets.all(16),
            decoration: const BoxDecoration(
              color: AppTheme.surfaceBg,
              border: Border(top: BorderSide(color: AppTheme.borderLight)),
            ),
            child: Row(
              children: [
                Expanded(
                  child: ElevatedButton(
                    style: ElevatedButton.styleFrom(
                      backgroundColor: _isAnswerCorrect ? AppTheme.successGreen : AppTheme.primaryBlue,
                      padding: const EdgeInsets.symmetric(vertical: 16),
                    ),
                    onPressed: _proceedNext,
                    child: Text(
                      _isAnswerCorrect ? 'Tuyệt vời! Tiếp tục →' : 'Tiếp tục luyện tập →',
                      style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                    ),
                  ),
                ),
              ],
            ),
          ),
      ],
    );
  }

  String _getQuestionTypeLabel() {
    switch (_currentKind) {
      case QuestionKind.multipleChoice:
        return 'Nhiều lựa chọn (Trắc nghiệm)';
      case QuestionKind.written:
        return 'Tự luận (Gõ câu trả lời)';
      case QuestionKind.flashcard:
        return 'Thẻ tự đánh giá';
    }
  }

  Widget _buildMultipleChoiceArea() {
    return Column(
      children: _mcChoices.map((choice) {
        final isSelected = _selectedChoice == choice;
        final isCorrect = choice == _correctAnswer;

        Color btnColor = AppTheme.surfaceBg;
        Color borderColor = AppTheme.borderLight;
        Color textColor = Colors.white;

        if (_answered) {
          if (isCorrect) {
            btnColor = AppTheme.successGreen.withOpacity(0.2);
            borderColor = AppTheme.successGreen;
            textColor = AppTheme.successGreen;
          } else if (isSelected && !isCorrect) {
            btnColor = AppTheme.dangerRed.withOpacity(0.2);
            borderColor = AppTheme.dangerRed;
            textColor = AppTheme.dangerRed;
          }
        }

        return Container(
          margin: const EdgeInsets.only(bottom: 12),
          child: Material(
            color: btnColor,
            borderRadius: BorderRadius.circular(14),
            child: InkWell(
              borderRadius: BorderRadius.circular(14),
              onTap: _answered
                  ? null
                  : () {
                      setState(() => _selectedChoice = choice);
                      _handleAnswer(choice == _correctAnswer);
                    },
              child: Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: borderColor, width: 1.5),
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: Text(
                        choice,
                        style: TextStyle(
                          color: textColor,
                          fontWeight: FontWeight.w600,
                          fontSize: 16,
                        ),
                      ),
                    ),
                    if (_answered && isCorrect)
                      const Icon(Icons.check_circle, color: AppTheme.successGreen)
                    else if (_answered && isSelected && !isCorrect)
                      const Icon(Icons.cancel, color: AppTheme.dangerRed),
                  ],
                ),
              ),
            ),
          ),
        );
      }).toList(),
    );
  }

  Widget _buildWrittenArea() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        TextField(
          controller: _writtenController,
          enabled: !_answered,
          decoration: InputDecoration(
            hintText: 'Nhập câu trả lời bằng tiếng Việt hoặc tiếng Anh...',
            suffixIcon: IconButton(
              icon: const Icon(Icons.send, color: AppTheme.primaryBlue),
              onPressed: _answered
                  ? null
                  : () {
                      final input = _writtenController.text.trim();
                      final isCorrect = input.toLowerCase() == _correctAnswer.trim().toLowerCase();
                      _handleAnswer(isCorrect);
                    },
            ),
          ),
          onSubmitted: (val) {
            if (!_answered) {
              final isCorrect = val.trim().toLowerCase() == _correctAnswer.trim().toLowerCase();
              _handleAnswer(isCorrect);
            }
          },
        ),
        const SizedBox(height: 12),

        if (!_answered)
          TextButton(
            onPressed: () {
              _writtenController.text = _correctAnswer;
              _handleAnswer(false); // Counted as not knowing
            },
            child: const Text('Tôi không biết đáp án', style: TextStyle(color: AppTheme.textMuted)),
          ),

        if (_answered) ...[
          const SizedBox(height: 16),
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: _isAnswerCorrect ? AppTheme.successGreen.withOpacity(0.15) : AppTheme.dangerRed.withOpacity(0.15),
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: _isAnswerCorrect ? AppTheme.successGreen : AppTheme.dangerRed),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  _isAnswerCorrect ? 'Chính xác!' : 'Đáp án đúng:',
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    color: _isAnswerCorrect ? AppTheme.successGreen : AppTheme.dangerRed,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  _correctAnswer,
                  style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
                ),
              ],
            ),
          ),
        ],
      ],
    );
  }

  Widget _buildFlashcardArea() {
    return Column(
      children: [
        if (!_answered) ...[
          OutlinedButton.icon(
            onPressed: () {
              setState(() => _answered = true);
            },
            icon: const Icon(Icons.remove_red_eye),
            label: const Text('Nhấn để xem đáp án'),
          ),
        ] else ...[
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: AppTheme.surfaceBg,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: AppTheme.accentCyan),
            ),
            child: Column(
              children: [
                const Text('Đáp án là:', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                const SizedBox(height: 6),
                Text(
                  _correctAnswer,
                  style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: Colors.white),
                  textAlign: TextAlign.center,
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),
          Row(
            children: [
              Expanded(
                child: OutlinedButton(
                  style: OutlinedButton.styleFrom(foregroundColor: AppTheme.warningOrange, side: const BorderSide(color: AppTheme.warningOrange)),
                  onPressed: () {
                    _handleAnswer(false);
                    _proceedNext();
                  },
                  child: const Text('Cần học lại'),
                ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: ElevatedButton(
                  style: ElevatedButton.styleFrom(backgroundColor: AppTheme.successGreen),
                  onPressed: () {
                    _handleAnswer(true);
                    _proceedNext();
                  },
                  child: const Text('Đã biết'),
                ),
              ),
            ],
          ),
        ],
      ],
    );
  }

  Widget _buildSuccessView() {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              padding: const EdgeInsets.all(24),
              decoration: BoxDecoration(
                color: AppTheme.successGreen.withOpacity(0.2),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.verified, color: AppTheme.successGreen, size: 70),
            ),
            const SizedBox(height: 24),
            const Text(
              'CHÚC MỪNG!\nBẠN ĐÃ THÀNH THẠO 100%',
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white, height: 1.3),
            ),
            const SizedBox(height: 12),
            Text(
              'Tất cả ${_cards.length} thuật ngữ trong học phần này đã được ghi nhớ hoàn hảo.',
              textAlign: TextAlign.center,
              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 14),
            ),
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
              decoration: BoxDecoration(
                color: AppTheme.gemGold.withOpacity(0.2),
                borderRadius: BorderRadius.circular(20),
                border: Border.all(color: AppTheme.gemGold),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.diamond, color: AppTheme.gemGold, size: 20),
                  SizedBox(width: 8),
                  Text('+30 Đá quý', style: TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold, fontSize: 16)),
                ],
              ),
            ),
            const SizedBox(height: 32),
            ElevatedButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('Quay lại học phần'),
            ),
          ],
        ),
      ),
    );
  }
}
