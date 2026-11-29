import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/game_score.dart';
import '../theme/app_theme.dart';
import '../database/db_helper.dart';

class BlockShape {
  final List<List<int>> matrix;
  final Color color;

  BlockShape({required this.matrix, required this.color});

  int get rows => matrix.length;
  int get cols => matrix[0].length;
}

class BlocksGameScreen extends StatefulWidget {
  final StudySet set;

  const BlocksGameScreen({super.key, required this.set});

  @override
  State<BlocksGameScreen> createState() => _BlocksGameScreenState();
}

class _BlocksGameScreenState extends State<BlocksGameScreen> {
  static const int gridSize = 8;
  late List<List<Color?>> _grid;
  late List<BlockShape?> _availableShapes;
  int? _selectedShapeIndex;

  int _score = 0;
  int _movesSinceQuestion = 0;
  int _hammerCount = 1;
  bool _isGameOver = false;

  final List<BlockShape> _shapePresets = [
    // 1x1
    BlockShape(matrix: [[1]], color: Colors.blue),
    // 1x2 & 2x1
    BlockShape(matrix: [[1, 1]], color: Colors.cyan),
    BlockShape(matrix: [[1], [1]], color: Colors.cyan),
    // 1x3 & 3x1
    BlockShape(matrix: [[1, 1, 1]], color: Colors.amber),
    BlockShape(matrix: [[1], [1], [1]], color: Colors.amber),
    // 2x2
    BlockShape(matrix: [[1, 1], [1, 1]], color: Colors.orange),
    // L-shapes
    BlockShape(matrix: [[1, 0], [1, 1]], color: Colors.purpleAccent),
    BlockShape(matrix: [[0, 1], [1, 1]], color: Colors.pinkAccent),
    BlockShape(matrix: [[1, 1], [1, 0]], color: Colors.lightGreen),
    // 1x4
    BlockShape(matrix: [[1, 1, 1, 1]], color: Colors.redAccent),
  ];

  @override
  void initState() {
    super.initState();
    _startNewGame();
  }

  void _startNewGame() {
    _grid = List.generate(gridSize, (_) => List.generate(gridSize, (_) => null));
    _score = 0;
    _movesSinceQuestion = 0;
    _hammerCount = 1;
    _isGameOver = false;
    _selectedShapeIndex = null;

    _generateNewShapes();
    setState(() {});
  }

  void _generateNewShapes() {
    final random = Random();
    _availableShapes = List.generate(3, (_) {
      final preset = _shapePresets[random.nextInt(_shapePresets.length)];
      return BlockShape(matrix: preset.matrix, color: preset.color);
    });
  }

  bool _canPlaceShape(BlockShape shape, int r, int c) {
    if (r + shape.rows > gridSize || c + shape.cols > gridSize) return false;

    for (int i = 0; i < shape.rows; i++) {
      for (int j = 0; j < shape.cols; j++) {
        if (shape.matrix[i][j] == 1 && _grid[r + i][c + j] != null) {
          return false;
        }
      }
    }
    return true;
  }

  bool _hasAnyValidMove() {
    for (int k = 0; k < _availableShapes.length; k++) {
      final shape = _availableShapes[k];
      if (shape == null) continue;

      for (int r = 0; r < gridSize; r++) {
        for (int c = 0; c < gridSize; c++) {
          if (_canPlaceShape(shape, r, c)) {
            return true;
          }
        }
      }
    }
    return false;
  }

  void _onCellTapped(int r, int c) {
    if (_selectedShapeIndex == null || _isGameOver) return;
    final shape = _availableShapes[_selectedShapeIndex!];
    if (shape == null) return;

    if (_canPlaceShape(shape, r, c)) {
      // Place the block
      for (int i = 0; i < shape.rows; i++) {
        for (int j = 0; j < shape.cols; j++) {
          if (shape.matrix[i][j] == 1) {
            _grid[r + i][c + j] = shape.color;
          }
        }
      }

      _score += 10;
      _movesSinceQuestion++;
      _availableShapes[_selectedShapeIndex!] = null;
      _selectedShapeIndex = null;

      // Check for line clears
      _checkAndClearLines();

      // Check if all 3 shapes used
      if (_availableShapes.every((s) => s == null)) {
        _generateNewShapes();
      }

      setState(() {});

      // Every 3 moves, trigger Quizlet Question!
      if (_movesSinceQuestion >= 3) {
        _movesSinceQuestion = 0;
        _showQuizletBoosterDialog();
      } else {
        _checkGameOver();
      }
    }
  }

  void _checkAndClearLines() {
    List<int> fullRows = [];
    List<int> fullCols = [];

    // Check rows
    for (int r = 0; r < gridSize; r++) {
      if (_grid[r].every((cell) => cell != null)) {
        fullRows.add(r);
      }
    }

    // Check cols
    for (int c = 0; c < gridSize; c++) {
      bool colFull = true;
      for (int r = 0; r < gridSize; r++) {
        if (_grid[r][c] == null) {
          colFull = false;
          break;
        }
      }
      if (colFull) fullCols.add(c);
    }

    // Clear rows
    for (final r in fullRows) {
      for (int c = 0; c < gridSize; c++) {
        _grid[r][c] = null;
      }
      _score += 100;
    }

    // Clear cols
    for (final c in fullCols) {
      for (int r = 0; r < gridSize; r++) {
        _grid[r][c] = null;
      }
      _score += 100;
    }
  }

  void _checkGameOver() {
    if (!_hasAnyValidMove()) {
      _endGame();
    }
  }

  void _endGame() async {
    _isGameOver = true;
    await DBHelper.instance.recordHighScore(GameScore(
      setId: widget.set.id!,
      gameType: 'blocks',
      score: _score,
      timeSpentSeconds: 0,
      createdAt: DateTime.now().toIso8601String(),
    ));

    final gemReward = (_score / 150).clamp(5, 50).toInt();
    await DBHelper.instance.addGems(gemReward);
    await DBHelper.instance.updateStreakOnStudy();

    setState(() {});
  }

  void _showQuizletBoosterDialog() {
    if (widget.set.cards.isEmpty) return;

    final random = Random();
    final card = widget.set.cards[random.nextInt(widget.set.cards.length)];

    final otherCards = widget.set.cards.where((c) => c.id != card.id).toList()..shuffle(random);
    Set<String> options = {card.definition};
    for (final o in otherCards) {
      options.add(o.definition);
      if (options.length >= 4) break;
    }
    final choicesList = options.toList()..shuffle(random);

    showDialog(
      context: context,
      barrierDismissible: false,
      builder: (ctx) => AlertDialog(
        backgroundColor: AppTheme.cardBg,
        title: Row(
          children: [
            Container(
              padding: const EdgeInsets.all(6),
              decoration: BoxDecoration(color: AppTheme.gemGold.withOpacity(0.2), borderRadius: BorderRadius.circular(8)),
              child: const Icon(Icons.bolt, color: AppTheme.gemGold, size: 22),
            ),
            const SizedBox(width: 8),
            const Text('Thử thách Quizlet!', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
          ],
        ),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'Sau 3 lượt đặt khối, trả lời đúng câu hỏi dưới đây để nổ tung 2 hàng gạch ngẫu nhiên!',
              style: TextStyle(color: AppTheme.textSecondary, fontSize: 13),
            ),
            const SizedBox(height: 14),
            Text(
              'Thuật ngữ: ${card.term}',
              style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: Colors.white),
            ),
            const SizedBox(height: 12),
            ...choicesList.map((choice) {
              return Container(
                margin: const EdgeInsets.only(bottom: 8),
                child: ElevatedButton(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppTheme.surfaceBg,
                    foregroundColor: Colors.white,
                    alignment: Alignment.centerLeft,
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                  ),
                  onPressed: () {
                    Navigator.pop(ctx);
                    if (choice == card.definition) {
                      // Correct!
                      _useBombBooster();
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(
                          content: Text('Chính xác! Đã kích hoạt Bom năng lượng xóa bớt hàng gạch!'),
                          backgroundColor: AppTheme.successGreen,
                        ),
                      );
                    } else {
                      // Wrong
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(
                          content: Text('Tiếc quá, chưa chính xác! Tiếp tục xếp khối.'),
                          backgroundColor: AppTheme.dangerRed,
                        ),
                      );
                    }
                    _checkGameOver();
                  },
                  child: Text(choice, style: const TextStyle(fontSize: 13)),
                ),
              );
            }),
          ],
        ),
      ),
    );
  }

  void _useBombBooster() {
    final random = Random();
    int cleared = 0;
    for (int r = 0; r < gridSize && cleared < 2; r++) {
      if (_grid[r].any((c) => c != null)) {
        for (int c = 0; c < gridSize; c++) {
          _grid[r][c] = null;
        }
        cleared++;
        _score += 150;
      }
    }
    setState(() {});
  }

  void _useHammerItem() {
    if (_hammerCount <= 0) return;
    setState(() {
      _hammerCount--;
      _useBombBooster();
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Khối hộp (Blocks)'),
        actions: [
          IconButton(
            icon: Badge(
              label: Text('$_hammerCount'),
              child: const Icon(Icons.handyman, color: AppTheme.gemGold),
            ),
            tooltip: 'Sử dụng búa phá khối',
            onPressed: _hammerCount > 0 ? _useHammerItem : null,
          ),
          const SizedBox(width: 8),
        ],
      ),
      body: _isGameOver ? _buildGameOverView() : _buildBoardView(),
    );
  }

  Widget _buildBoardView() {
    final size = MediaQuery.of(context).size;
    final boardSize = min(size.width - 32, 360.0);
    final cellSize = (boardSize - 16) / gridSize;

    return Column(
      children: [
        // Score Bar
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text('ĐIỂM: $_score', style: const TextStyle(fontFamily: 'monospace', fontSize: 20, fontWeight: FontWeight.bold, color: Colors.white)),
              Text('Lượt đặt: $_movesSinceQuestion/3', style: const TextStyle(color: AppTheme.accentCyan, fontWeight: FontWeight.bold)),
            ],
          ),
        ),

        // 8x8 Grid Board
        Center(
          child: Container(
            width: boardSize,
            height: boardSize,
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: AppTheme.surfaceBg,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppTheme.borderLight, width: 2),
            ),
            child: GridView.builder(
              physics: const NeverScrollableScrollPhysics(),
              gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: gridSize,
                crossAxisSpacing: 3,
                mainAxisSpacing: 3,
              ),
              itemCount: gridSize * gridSize,
              itemBuilder: (context, index) {
                final r = index ~/ gridSize;
                final c = index % gridSize;
                final cellColor = _grid[r][c];

                return GestureDetector(
                  onTap: () => _onCellTapped(r, c),
                  child: Container(
                    decoration: BoxDecoration(
                      color: cellColor ?? AppTheme.cardBg,
                      borderRadius: BorderRadius.circular(4),
                      border: Border.all(
                        color: cellColor != null ? Colors.white.withOpacity(0.3) : AppTheme.borderLight.withOpacity(0.3),
                      ),
                    ),
                  ),
                );
              },
            ),
          ),
        ),

        const SizedBox(height: 12),
        const Text(
          '1. Chọn khối bên dưới → 2. Chạm vào bảng để đặt',
          style: TextStyle(color: AppTheme.textMuted, fontSize: 12),
        ),
        const Spacer(),

        // Bottom 3 shapes selector
        Container(
          height: 120,
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceEvenly,
            children: List.generate(_availableShapes.length, (idx) {
              final shape = _availableShapes[idx];
              final isSelected = _selectedShapeIndex == idx;

              if (shape == null) {
                return const SizedBox(width: 80);
              }

              return GestureDetector(
                onTap: () {
                  setState(() {
                    _selectedShapeIndex = isSelected ? null : idx;
                  });
                },
                child: Container(
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: isSelected ? AppTheme.primaryBlue.withOpacity(0.3) : AppTheme.cardBg,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(
                      color: isSelected ? AppTheme.accentCyan : AppTheme.borderLight,
                      width: 2,
                    ),
                  ),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: shape.matrix.map((row) {
                      return Row(
                        mainAxisSize: MainAxisSize.min,
                        children: row.map((cell) {
                          return Container(
                            width: 14,
                            height: 14,
                            margin: const EdgeInsets.all(1.5),
                            decoration: BoxDecoration(
                              color: cell == 1 ? shape.color : Colors.transparent,
                              borderRadius: BorderRadius.circular(2),
                            ),
                          );
                        }).toList(),
                      );
                    }).toList(),
                  ),
                ),
              );
            }),
          ),
        ),
        const SizedBox(height: 16),
      ],
    );
  }

  Widget _buildGameOverView() {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            const Icon(Icons.extension_off, color: AppTheme.warningOrange, size: 70),
            const SizedBox(height: 20),
            const Text(
              'KHÔNG CÒN Ô TRỐNG!',
              style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold, color: Colors.white),
            ),
            const SizedBox(height: 8),
            Text(
              'Điểm số: $_score',
              style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: AppTheme.accentCyan),
            ),
            const SizedBox(height: 14),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                color: AppTheme.gemGold.withOpacity(0.2),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Text(
                '+${(_score / 150).clamp(5, 50).toInt()} Đá quý',
                style: const TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold),
              ),
            ),
            const SizedBox(height: 32),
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
        ),
      ),
    );
  }
}
