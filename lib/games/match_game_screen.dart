import 'dart:async';
import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/game_score.dart';
import '../theme/app_theme.dart';
import '../database/db_helper.dart';

class MatchTileItem {
  final int id;
  final int cardId;
  final String text;
  final bool isTerm;
  bool isMatched;
  bool isSelected;
  bool isWrong;

  MatchTileItem({
    required this.id,
    required this.cardId,
    required this.text,
    required this.isTerm,
    this.isMatched = false,
    this.isSelected = false,
    this.isWrong = false,
  });
}

class MatchGameScreen extends StatefulWidget {
  final StudySet set;

  const MatchGameScreen({super.key, required this.set});

  @override
  State<MatchGameScreen> createState() => _MatchGameScreenState();
}

class _MatchGameScreenState extends State<MatchGameScreen> {
  List<MatchTileItem> _tiles = [];
  MatchTileItem? _firstSelected;
  bool _isProcessing = false;
  int _matchedPairs = 0;
  int _totalPairs = 0;

  // Timer
  Timer? _stopwatchTimer;
  int _milliseconds = 0;
  bool _isPlaying = false;
  bool _isCompleted = false;
  List<GameScore> _bestScores = [];

  @override
  void initState() {
    super.initState();
    _startNewGame();
    _loadLeaderboard();
  }

  @override
  void dispose() {
    _stopwatchTimer?.cancel();
    super.dispose();
  }

  Future<void> _loadLeaderboard() async {
    final list = await DBHelper.instance.getHighScores(widget.set.id!, 'match');
    setState(() => _bestScores = list);
  }

  void _startNewGame() {
    _stopwatchTimer?.cancel();
    _milliseconds = 0;
    _isProcessing = false;
    _firstSelected = null;
    _matchedPairs = 0;
    _isCompleted = false;

    // Pick up to 6 cards
    final cards = List<Flashcard>.from(widget.set.cards)..shuffle();
    final selectedCards = cards.take(min(6, cards.length)).toList();
    _totalPairs = selectedCards.length;

    List<MatchTileItem> items = [];
    int tileId = 0;
    for (final c in selectedCards) {
      items.add(MatchTileItem(
        id: tileId++,
        cardId: c.id!,
        text: c.term,
        isTerm: true,
      ));
      items.add(MatchTileItem(
        id: tileId++,
        cardId: c.id!,
        text: c.definition,
        isTerm: false,
      ));
    }

    items.shuffle(Random());
    _tiles = items;
    _isPlaying = true;

    _stopwatchTimer = Timer.periodic(const Duration(milliseconds: 100), (t) {
      setState(() {
        _milliseconds += 100;
      });
    });

    setState(() {});
  }

  String _formatTime(int ms) {
    final seconds = (ms / 1000).toStringAsFixed(1);
    return '${seconds}s';
  }

  void _onTileTapped(MatchTileItem tile) async {
    if (_isProcessing || tile.isMatched || tile.isSelected) return;

    setState(() {
      tile.isSelected = true;
    });

    if (_firstSelected == null) {
      // First selection
      _firstSelected = tile;
    } else {
      // Second selection
      _isProcessing = true;
      final first = _firstSelected!;
      final second = tile;

      if (first.cardId == second.cardId && first.isTerm != second.isTerm) {
        // MATCH!
        await Future.delayed(const Duration(milliseconds: 250));
        setState(() {
          first.isMatched = true;
          second.isMatched = true;
          first.isSelected = false;
          second.isSelected = false;
          _matchedPairs++;
          _firstSelected = null;
          _isProcessing = false;
        });

        if (_matchedPairs >= _totalPairs) {
          _handleGameFinished();
        }
      } else {
        // MISMATCH!
        setState(() {
          first.isWrong = true;
          second.isWrong = true;
        });

        await Future.delayed(const Duration(milliseconds: 600));
        setState(() {
          first.isSelected = false;
          second.isSelected = false;
          first.isWrong = false;
          second.isWrong = false;
          _firstSelected = null;
          _isProcessing = false;
        });
      }
    }
  }

  void _handleGameFinished() async {
    _stopwatchTimer?.cancel();
    _isPlaying = false;
    _isCompleted = true;

    final timeSpent = _milliseconds / 1000.0;

    await DBHelper.instance.recordHighScore(GameScore(
      setId: widget.set.id!,
      gameType: 'match',
      score: (_totalPairs * 100) - (timeSpent * 5).toInt(),
      timeSpentSeconds: timeSpent,
      createdAt: DateTime.now().toIso8601String(),
    ));

    await DBHelper.instance.addGems(20);
    await DBHelper.instance.updateStreakOnStudy();
    _loadLeaderboard();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Ghép thẻ (Match)'),
        actions: [
          Center(
            child: Padding(
              padding: const EdgeInsets.only(right: 16),
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: AppTheme.surfaceBg,
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: AppTheme.accentCyan),
                ),
                child: Text(
                  _formatTime(_milliseconds),
                  style: const TextStyle(
                    fontFamily: 'monospace',
                    fontSize: 16,
                    fontWeight: FontWeight.bold,
                    color: AppTheme.accentCyan,
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
      body: _isCompleted ? _buildCompletedView() : _buildGameGridView(),
    );
  }

  Widget _buildGameGridView() {
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'Ghép các cặp tương ứng (${_matchedPairs}/$_totalPairs)',
                style: const TextStyle(color: AppTheme.textSecondary, fontWeight: FontWeight.bold),
              ),
              const Text('Chạm thẻ để ghép', style: TextStyle(color: AppTheme.textMuted, fontSize: 12)),
            ],
          ),
        ),
        Expanded(
          child: Padding(
            padding: const EdgeInsets.all(12),
            child: GridView.builder(
              gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: 3,
                crossAxisSpacing: 10,
                mainAxisSpacing: 10,
                childAspectRatio: 0.85,
              ),
              itemCount: _tiles.length,
              itemBuilder: (context, index) {
                final tile = _tiles[index];

                if (tile.isMatched) {
                  return const SizedBox(); // Disappears when matched!
                }

                Color bgColor = AppTheme.cardBg;
                Color borderColor = AppTheme.borderLight;

                if (tile.isWrong) {
                  bgColor = AppTheme.dangerRed.withOpacity(0.3);
                  borderColor = AppTheme.dangerRed;
                } else if (tile.isSelected) {
                  bgColor = AppTheme.primaryBlue.withOpacity(0.3);
                  borderColor = AppTheme.primaryBlue;
                }

                return GestureDetector(
                  onTap: () => _onTileTapped(tile),
                  child: AnimatedContainer(
                    duration: const Duration(milliseconds: 200),
                    padding: const EdgeInsets.all(10),
                    decoration: BoxDecoration(
                      color: bgColor,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: borderColor, width: 2),
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withOpacity(0.2),
                          blurRadius: 4,
                          offset: const Offset(0, 2),
                        ),
                      ],
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      tile.text,
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontSize: tile.isTerm ? 14 : 12,
                        fontWeight: tile.isTerm ? FontWeight.bold : FontWeight.normal,
                        color: Colors.white,
                      ),
                      maxLines: 4,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                );
              },
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildCompletedView() {
    return ListView(
      padding: const EdgeInsets.all(24),
      children: [
        Center(
          child: Column(
            children: [
              Container(
                padding: const EdgeInsets.all(24),
                decoration: BoxDecoration(
                  color: AppTheme.warningOrange.withOpacity(0.2),
                  shape: BoxShape.circle,
                ),
                child: const Icon(Icons.timer_outlined, color: AppTheme.warningOrange, size: 70),
              ),
              const SizedBox(height: 20),
              const Text(
                'HOÀN THÀNH GHÉP THẺ!',
                style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white),
              ),
              const SizedBox(height: 8),
              Text(
                'Thời gian: ${_formatTime(_milliseconds)}',
                style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: AppTheme.accentCyan),
              ),
              const SizedBox(height: 12),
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
                    Text('+20 Đá quý', style: TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold)),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 32),

        // Best Scores Board
        const Text(
          'Kỷ lục thời gian (Top 5):',
          style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: Colors.white),
        ),
        const SizedBox(height: 10),

        if (_bestScores.isEmpty)
          const Text('Chưa có kỷ lục nào', style: TextStyle(color: AppTheme.textMuted))
        else
          ..._bestScores.map((s) {
            return Container(
              margin: const EdgeInsets.only(bottom: 8),
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
              decoration: BoxDecoration(
                color: AppTheme.surfaceBg,
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: AppTheme.borderLight),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Row(
                    children: [
                      const Icon(Icons.military_tech, color: AppTheme.gemGold, size: 20),
                      const SizedBox(width: 8),
                      Text('${s.timeSpentSeconds.toStringAsFixed(1)}s', style: const TextStyle(fontWeight: FontWeight.bold, color: Colors.white)),
                    ],
                  ),
                  Text(s.createdAt.substring(0, 10), style: const TextStyle(color: AppTheme.textMuted, fontSize: 12)),
                ],
              ),
            );
          }),

        const SizedBox(height: 30),
        Row(
          children: [
            Expanded(
              child: OutlinedButton(
                onPressed: _startNewGame,
                child: const Text('Chơi lại'),
              ),
            ),
            const SizedBox(width: 16),
            Expanded(
              child: ElevatedButton(
                onPressed: () => Navigator.pop(context),
                child: const Text('Thoát'),
              ),
            ),
          ],
        ),
      ],
    );
  }
}
