import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/study_options.dart';
import '../models/game_score.dart';
import '../theme/app_theme.dart';
import '../database/db_helper.dart';
import '../widgets/options_bottom_sheet.dart';

enum TestQuestionType {
  trueFalse,
  multipleChoice,
  matching,
  written,
}

class TestQuestion {
  final int index;
  final TestQuestionType type;
  final Flashcard card;
  final String questionText;
  final String correctAnswer;
  
  // For True/False
  final String? tfPresentedDefinition;
  final bool? tfIsCorrectPair;
  bool? tfUserAnswer;

  // For Multiple Choice
  final List<String>? mcChoices;
  String? mcUserAnswer;

  // For Written
  String? writtenUserAnswer;

  // For Matching (4 items)
  final List<Flashcard>? matchingCards;
  final Map<int, int>? matchingUserPairs; // term card index -> def card index

  TestQuestion({
    required this.index,
    required this.type,
    required this.card,
    required this.questionText,
    required this.correctAnswer,
    this.tfPresentedDefinition,
    this.tfIsCorrectPair,
    this.tfUserAnswer,
    this.mcChoices,
    this.mcUserAnswer,
    this.writtenUserAnswer,
    this.matchingCards,
    this.matchingUserPairs,
  });

  bool get isCorrect {
    switch (type) {
      case TestQuestionType.trueFalse:
        return tfUserAnswer != null && tfUserAnswer == tfIsCorrectPair;
      case TestQuestionType.multipleChoice:
        return mcUserAnswer != null && mcUserAnswer == correctAnswer;
      case TestQuestionType.written:
        if (writtenUserAnswer == null) return false;
        return writtenUserAnswer!.trim().toLowerCase() == correctAnswer.trim().toLowerCase();
      case TestQuestionType.matching:
        if (matchingUserPairs == null || matchingCards == null) return false;
        if (matchingUserPairs!.length < matchingCards!.length) return false;
        for (final entry in matchingUserPairs!.entries) {
          if (entry.key != entry.value) return false;
        }
        return true;
    }
  }
}

class TestScreen extends StatefulWidget {
  final StudySet set;
  final StudyOptions initialOptions;

  const TestScreen({
    super.key,
    required this.set,
    required this.initialOptions,
  });

  @override
  State<TestScreen> createState() => _TestScreenState();
}

class _TestScreenState extends State<TestScreen> {
  late StudyOptions _options;
  List<TestQuestion> _questions = [];
  bool _isSubmitted = false;
  int _scorePercent = 0;
  final Map<int, TextEditingController> _textControllers = {};
  
  // Matching temporary selection state
  int? _selectedMatchingQuestionIdx;
  int? _selectedTermIdx;

  @override
  void initState() {
    super.initState();
    _options = widget.initialOptions;
    _generateTest();
  }

  @override
  void dispose() {
    for (final c in _textControllers.values) {
      c.dispose();
    }
    super.dispose();
  }

  void _generateTest() {
    for (final c in _textControllers.values) {
      c.dispose();
    }
    _textControllers.clear();

    List<Flashcard> cards = List.from(widget.set.cards);
    if (_options.starredOnly) {
      final starred = cards.where((c) => c.isStarred).toList();
      if (starred.isNotEmpty) cards = starred;
    }
    if (_options.shuffle) {
      cards.shuffle(Random());
    }

    if (cards.isEmpty) {
      _questions = [];
      setState(() {});
      return;
    }

    List<TestQuestion> qList = [];
    final random = Random();
    int qIndex = 1;

    for (int i = 0; i < cards.length; i++) {
      final card = cards[i];
      final type = TestQuestionType.values[i % TestQuestionType.values.length];

      bool askTerm = _options.answerWith == AnswerWithMode.term ? false : true;
      String qText = askTerm ? card.term : card.definition;
      String cAnswer = askTerm ? card.definition : card.term;

      switch (type) {
        case TestQuestionType.trueFalse:
          final isTrue = random.nextBool();
          String presentedDef;
          if (isTrue || cards.length == 1) {
            presentedDef = card.definition;
          } else {
            final otherCards = cards.where((c) => c.id != card.id).toList();
            presentedDef = otherCards[random.nextInt(otherCards.length)].definition;
          }
          qList.add(TestQuestion(
            index: qIndex++,
            type: type,
            card: card,
            questionText: card.term,
            correctAnswer: isTrue ? 'Đúng' : 'Sai',
            tfPresentedDefinition: presentedDef,
            tfIsCorrectPair: presentedDef == card.definition,
          ));
          break;

        case TestQuestionType.multipleChoice:
          Set<String> choices = {cAnswer};
          final others = cards.where((c) => c.id != card.id).toList()..shuffle(random);
          for (final o in others) {
            choices.add(askTerm ? o.definition : o.term);
            if (choices.length >= 4) break;
          }
          qList.add(TestQuestion(
            index: qIndex++,
            type: type,
            card: card,
            questionText: qText,
            correctAnswer: cAnswer,
            mcChoices: choices.toList()..shuffle(random),
          ));
          break;

        case TestQuestionType.written:
          _textControllers[qIndex] = TextEditingController();
          qList.add(TestQuestion(
            index: qIndex++,
            type: type,
            card: card,
            questionText: qText,
            correctAnswer: cAnswer,
          ));
          break;

        case TestQuestionType.matching:
          // Match 3-4 cards
          final matchSublist = (List.from(cards)..shuffle(random)).take(min(4, cards.length)).cast<Flashcard>().toList();
          qList.add(TestQuestion(
            index: qIndex++,
            type: type,
            card: card,
            questionText: 'Ghép cặp các thuật ngữ và định nghĩa tương ứng',
            correctAnswer: 'Ghép đúng toàn bộ',
            matchingCards: matchSublist,
            matchingUserPairs: {},
          ));
          break;
      }
    }

    setState(() {
      _questions = qList;
      _isSubmitted = false;
    });
  }

  void _submitTest() async {
    int correctCount = 0;
    for (final q in _questions) {
      if (q.type == TestQuestionType.written && _textControllers.containsKey(q.index)) {
        q.writtenUserAnswer = _textControllers[q.index]!.text.trim();
      }
      if (q.isCorrect) {
        correctCount++;
      }
    }

    final total = _questions.length;
    final percent = total > 0 ? ((correctCount / total) * 100).toInt() : 0;

    // Record high score
    await DBHelper.instance.recordHighScore(GameScore(
      setId: widget.set.id!,
      gameType: 'test',
      score: percent,
      timeSpentSeconds: 0,
      createdAt: DateTime.now().toIso8601String(),
    ));

    // Rewards
    if (percent >= 80) {
      await DBHelper.instance.addGems(25);
    } else {
      await DBHelper.instance.addGems(10);
    }
    await DBHelper.instance.updateStreakOnStudy();

    setState(() {
      _scorePercent = percent;
      _isSubmitted = true;
    });
  }

  void _openOptions() {
    OptionsBottomSheet.show(
      context,
      initialOptions: _options,
      onOptionsChanged: (newOpts) {
        setState(() {
          _options = newOpts;
          _generateTest();
        });
      },
      showQuestionTypes: false,
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Bài kiểm tra (Test)'),
        actions: [
          IconButton(
            icon: const Icon(Icons.settings_outlined),
            onPressed: _openOptions,
          ),
          if (!_isSubmitted && _questions.isNotEmpty)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 10),
              child: ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppTheme.successGreen,
                  padding: const EdgeInsets.symmetric(horizontal: 14),
                ),
                onPressed: _submitTest,
                child: const Text('Nộp bài', style: TextStyle(fontWeight: FontWeight.bold)),
              ),
            ),
        ],
      ),
      body: _questions.isEmpty
          ? const Center(child: Text('Không đủ câu hỏi để tạo đề thi'))
          : _isSubmitted
              ? _buildResultsView()
              : _buildTestQuestionsList(),
    );
  }

  Widget _buildTestQuestionsList() {
    return ListView.builder(
      padding: const EdgeInsets.all(16),
      itemCount: _questions.length + 1,
      itemBuilder: (context, index) {
        if (index == _questions.length) {
          return Padding(
            padding: const EdgeInsets.symmetric(vertical: 24),
            child: ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: AppTheme.successGreen,
                padding: const EdgeInsets.symmetric(vertical: 16),
              ),
              onPressed: _submitTest,
              child: const Text('NỘP BÀI KIỂM TRA', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            ),
          );
        }

        final q = _questions[index];
        return Container(
          margin: const EdgeInsets.only(bottom: 20),
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            color: AppTheme.cardBg,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppTheme.borderLight),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // Header
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text('Câu ${q.index} • ${_getTypeName(q.type)}', style: const TextStyle(color: AppTheme.accentCyan, fontWeight: FontWeight.bold, fontSize: 13)),
                  Text('${q.index}/${_questions.length}', style: const TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                ],
              ),
              const SizedBox(height: 10),
              Text(q.questionText, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white)),
              const SizedBox(height: 14),

              // Specific question input
              if (q.type == TestQuestionType.trueFalse)
                _buildTrueFalseInput(q)
              else if (q.type == TestQuestionType.multipleChoice)
                _buildMultipleChoiceInput(q)
              else if (q.type == TestQuestionType.written)
                _buildWrittenInput(q)
              else if (q.type == TestQuestionType.matching)
                _buildMatchingInput(q),
            ],
          ),
        );
      },
    );
  }

  String _getTypeName(TestQuestionType type) {
    switch (type) {
      case TestQuestionType.trueFalse:
        return 'Đúng / Sai';
      case TestQuestionType.multipleChoice:
        return 'Nhiều lựa chọn';
      case TestQuestionType.written:
        return 'Tự luận';
      case TestQuestionType.matching:
        return 'Ghép đôi';
    }
  }

  Widget _buildTrueFalseInput(TestQuestion q) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          padding: const EdgeInsets.all(12),
          decoration: BoxDecoration(
            color: AppTheme.surfaceBg,
            borderRadius: BorderRadius.circular(10),
          ),
          child: Text(
            'Định nghĩa hiển thị: "${q.tfPresentedDefinition}"',
            style: const TextStyle(color: AppTheme.textSecondary, fontStyle: FontStyle.italic),
          ),
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(
              child: OutlinedButton(
                style: OutlinedButton.styleFrom(
                  backgroundColor: q.tfUserAnswer == true ? AppTheme.primaryBlue.withOpacity(0.3) : null,
                  side: BorderSide(color: q.tfUserAnswer == true ? AppTheme.primaryBlue : AppTheme.borderLight),
                ),
                onPressed: () => setState(() => q.tfUserAnswer = true),
                child: const Text('Đúng'),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: OutlinedButton(
                style: OutlinedButton.styleFrom(
                  backgroundColor: q.tfUserAnswer == false ? AppTheme.primaryBlue.withOpacity(0.3) : null,
                  side: BorderSide(color: q.tfUserAnswer == false ? AppTheme.primaryBlue : AppTheme.borderLight),
                ),
                onPressed: () => setState(() => q.tfUserAnswer = false),
                child: const Text('Sai'),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildMultipleChoiceInput(TestQuestion q) {
    return Column(
      children: (q.mcChoices ?? []).map((choice) {
        final isSelected = q.mcUserAnswer == choice;
        return Container(
          margin: const EdgeInsets.only(bottom: 8),
          child: Material(
            color: isSelected ? AppTheme.primaryBlue.withOpacity(0.2) : AppTheme.surfaceBg,
            borderRadius: BorderRadius.circular(10),
            child: InkWell(
              borderRadius: BorderRadius.circular(10),
              onTap: () => setState(() => q.mcUserAnswer = choice),
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(color: isSelected ? AppTheme.primaryBlue : AppTheme.borderLight),
                ),
                child: Row(
                  children: [
                    Icon(
                      isSelected ? Icons.radio_button_checked : Icons.radio_button_off,
                      color: isSelected ? AppTheme.primaryBlue : AppTheme.textMuted,
                      size: 20,
                    ),
                    const SizedBox(width: 10),
                    Expanded(child: Text(choice, style: const TextStyle(color: Colors.white))),
                  ],
                ),
              ),
            ),
          ),
        );
      }).toList(),
    );
  }

  Widget _buildWrittenInput(TestQuestion q) {
    return TextField(
      controller: _textControllers[q.index],
      decoration: const InputDecoration(
        hintText: 'Nhập câu trả lời của bạn...',
      ),
      onChanged: (val) {
        q.writtenUserAnswer = val;
      },
    );
  }

  Widget _buildMatchingInput(TestQuestion q) {
    final cards = q.matchingCards ?? [];
    if (cards.isEmpty) return const SizedBox();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Text(
          'Chạm 1 thuật ngữ bên trái và 1 định nghĩa bên phải để ghép cặp:',
          style: TextStyle(color: AppTheme.textMuted, fontSize: 12),
        ),
        const SizedBox(height: 10),
        ...List.generate(cards.length, (termIdx) {
          final isTermSelected = (_selectedMatchingQuestionIdx == q.index && _selectedTermIdx == termIdx);
          final pairedDefIdx = q.matchingUserPairs?[termIdx];

          return Container(
            margin: const EdgeInsets.only(bottom: 8),
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: AppTheme.surfaceBg,
              borderRadius: BorderRadius.circular(10),
              border: Border.all(color: isTermSelected ? AppTheme.accentCyan : AppTheme.borderLight),
            ),
            child: Row(
              children: [
                Expanded(
                  child: InkWell(
                    onTap: () {
                      setState(() {
                        _selectedMatchingQuestionIdx = q.index;
                        _selectedTermIdx = termIdx;
                      });
                    },
                    child: Text(
                      '${termIdx + 1}. ${cards[termIdx].term}',
                      style: TextStyle(
                        fontWeight: FontWeight.bold,
                        color: isTermSelected ? AppTheme.accentCyan : Colors.white,
                      ),
                    ),
                  ),
                ),
                const Icon(Icons.arrow_forward, color: AppTheme.textMuted, size: 16),
                const SizedBox(width: 8),
                Expanded(
                  child: DropdownButton<int>(
                    isExpanded: true,
                    value: pairedDefIdx,
                    hint: const Text('Chọn định nghĩa', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                    dropdownColor: AppTheme.cardBg,
                    underline: const SizedBox(),
                    items: List.generate(cards.length, (defIdx) {
                      return DropdownMenuItem(
                        value: defIdx,
                        child: Text(
                          cards[defIdx].definition,
                          style: const TextStyle(fontSize: 12),
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis,
                        ),
                      );
                    }),
                    onChanged: (val) {
                      setState(() {
                        if (val != null) {
                          q.matchingUserPairs?[termIdx] = val;
                        }
                      });
                    },
                  ),
                ),
              ],
            ),
          );
        }),
      ],
    );
  }

  Widget _buildResultsView() {
    int correctCount = _questions.where((q) => q.isCorrect).length;
    final total = _questions.length;

    String rankText = 'Xuất sắc!';
    Color rankColor = AppTheme.successGreen;
    if (_scorePercent < 50) {
      rankText = 'Cần cố gắng thêm!';
      rankColor = AppTheme.dangerRed;
    } else if (_scorePercent < 80) {
      rankText = 'Khá tốt!';
      rankColor = AppTheme.warningOrange;
    }

    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        // Summary Card
        Container(
          padding: const EdgeInsets.all(24),
          decoration: BoxDecoration(
            color: AppTheme.cardBg,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: rankColor, width: 2),
          ),
          child: Column(
            children: [
              Text(
                '$_scorePercent%',
                style: TextStyle(fontSize: 48, fontWeight: FontWeight.bold, color: rankColor),
              ),
              const SizedBox(height: 6),
              Text(
                rankText,
                style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: rankColor),
              ),
              const SizedBox(height: 8),
              Text(
                'Đúng $correctCount / $total câu hỏi',
                style: const TextStyle(color: AppTheme.textSecondary, fontSize: 16),
              ),
              const SizedBox(height: 14),
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                    decoration: BoxDecoration(
                      color: AppTheme.gemGold.withOpacity(0.15),
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Row(
                      children: [
                        const Icon(Icons.diamond, color: AppTheme.gemGold, size: 18),
                        const SizedBox(width: 6),
                        Text(
                          _scorePercent >= 80 ? '+25 Đá quý' : '+10 Đá quý',
                          style: const TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 20),
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton(
                      onPressed: () => _generateTest(),
                      child: const Text('Làm đề mới'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () => Navigator.pop(context),
                      child: const Text('Xong'),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),

        const SizedBox(height: 24),
        const Text(
          'Chi tiết bài làm:',
          style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
        ),
        const SizedBox(height: 12),

        ..._questions.map((q) {
          final isCorrect = q.isCorrect;

          return Container(
            margin: const EdgeInsets.only(bottom: 14),
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: AppTheme.cardBg,
              borderRadius: BorderRadius.circular(14),
              border: Border.all(
                color: isCorrect ? AppTheme.successGreen : AppTheme.dangerRed,
                width: 1.5,
              ),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Câu ${q.index} • ${_getTypeName(q.type)}', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13, color: AppTheme.textSecondary)),
                    Icon(
                      isCorrect ? Icons.check_circle : Icons.cancel,
                      color: isCorrect ? AppTheme.successGreen : AppTheme.dangerRed,
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Text(q.questionText, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.white)),
                const SizedBox(height: 8),
                Text(
                  'Đáp án đúng: ${q.correctAnswer}',
                  style: const TextStyle(color: AppTheme.successGreen, fontWeight: FontWeight.w600, fontSize: 14),
                ),
              ],
            ),
          );
        }).toList(),
      ],
    );
  }
}
