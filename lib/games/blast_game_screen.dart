import 'dart:async';
import 'dart:math';
import 'package:flutter/material.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/game_score.dart';
import '../theme/app_theme.dart';
import '../database/db_helper.dart';

class Asteroid {
  final int id;
  final String text;
  final bool isCorrect;
  double yProgress; // 0.0 (top) to 1.0 (bottom)
  final double xRatio; // 0.1 to 0.9 horizontal position
  bool isExploding;

  Asteroid({
    required this.id,
    required this.text,
    required this.isCorrect,
    this.yProgress = 0.0,
    required this.xRatio,
    this.isExploding = false,
  });
}

class BlastGameScreen extends StatefulWidget {
  final StudySet set;

  const BlastGameScreen({super.key, required this.set});

  @override
  State<BlastGameScreen> createState() => _BlastGameScreenState();
}

class _BlastGameScreenState extends State<BlastGameScreen> with TickerProviderStateMixin {
  late List<Flashcard> _cards;
  int _cardIndex = 0;
  late Flashcard _currentTarget;

  int _score = 0;
  int _combo = 1;
  int _lives = 3;
  bool _isGameOver = false;

  List<Asteroid> _asteroids = [];
  Timer? _gameLoopTimer;
  double _fallSpeed = 0.012; // increases over time
  int _asteroidCounter = 0;

  // Laser effect
  Offset? _laserTarget;
  bool _showLaser = false;

  @override
  void initState() {
    super.initState();
    _initBlastGame();
  }

  @override
  void dispose() {
    _gameLoopTimer?.cancel();
    super.dispose();
  }

  void _initBlastGame() {
    _cards = List<Flashcard>.from(widget.set.cards)..shuffle();
    if (_cards.isEmpty) return;

    _cardIndex = 0;
    _currentTarget = _cards[_cardIndex];
    _score = 0;
    _combo = 1;
    _lives = 3;
    _isGameOver = false;
    _asteroids = [];
    _fallSpeed = 0.012;

    _spawnAsteroidWave();

    _gameLoopTimer?.cancel();
    _gameLoopTimer = Timer.periodic(const Duration(milliseconds: 30), (timer) {
      _updateGameLoop();
    });
  }

  void _spawnAsteroidWave() {
    final random = Random();
    final correctCard = _currentTarget;

    // Pick 1 or 2 distractors
    final otherCards = _cards.where((c) => c.id != correctCard.id).toList()..shuffle(random);
    final distractors = otherCards.take(min(2, otherCards.length)).toList();

    List<Asteroid> wave = [];
    // Correct asteroid
    wave.add(Asteroid(
      id: _asteroidCounter++,
      text: correctCard.definition,
      isCorrect: true,
      xRatio: 0.15 + random.nextDouble() * 0.7,
      yProgress: 0.0,
    ));

    // Distractor asteroids
    for (int i = 0; i < distractors.length; i++) {
      wave.add(Asteroid(
        id: _asteroidCounter++,
        text: distractors[i].definition,
        isCorrect: false,
        xRatio: (0.15 + (i * 0.35) + (random.nextDouble() * 0.15)).clamp(0.1, 0.85),
        yProgress: -0.15 - (i * 0.15), // Staggered spawn
      ));
    }

    wave.shuffle(random);
    setState(() {
      _asteroids = wave;
    });
  }

  void _updateGameLoop() {
    if (_isGameOver) return;

    bool reachedBottom = false;

    for (final ast in _asteroids) {
      if (!ast.isExploding) {
        ast.yProgress += _fallSpeed;
        if (ast.yProgress >= 1.0) {
          if (ast.isCorrect) {
            reachedBottom = true;
          }
        }
      }
    }

    if (reachedBottom) {
      _onLifeLost('Thiên thạch mang đáp án đúng đã rơi xuống đáy!');
      return;
    }

    setState(() {});
  }

  void _onLifeLost(String reason) {
    setState(() {
      _lives--;
      _combo = 1;
    });

    if (_lives <= 0) {
      _handleGameOver();
    } else {
      _nextWave();
    }
  }

  void _onAsteroidTapped(Asteroid asteroid, TapDownDetails details) {
    if (_isGameOver || asteroid.isExploding) return;

    final tapPos = details.globalPosition;
    setState(() {
      _laserTarget = tapPos;
      _showLaser = true;
    });

    Future.delayed(const Duration(milliseconds: 150), () {
      if (mounted) setState(() => _showLaser = false);
    });

    if (asteroid.isCorrect) {
      // SUCCESS HIT!
      setState(() {
        asteroid.isExploding = true;
        _score += 100 * _combo;
        _combo++;
        _fallSpeed = min(0.035, _fallSpeed + 0.001); // gradually faster
      });

      Future.delayed(const Duration(milliseconds: 300), () {
        _nextWave();
      });
    } else {
      // WRONG HIT!
      _onLifeLost('Bắn nhầm thiên thạch không chính xác!');
    }
  }

  void _nextWave() {
    _cardIndex = (_cardIndex + 1) % _cards.length;
    _currentTarget = _cards[_cardIndex];
    _spawnAsteroidWave();
  }

  void _handleGameOver() async {
    _gameLoopTimer?.cancel();
    _isGameOver = true;

    await DBHelper.instance.recordHighScore(GameScore(
      setId: widget.set.id!,
      gameType: 'blast',
      score: _score,
      timeSpentSeconds: 0,
      createdAt: DateTime.now().toIso8601String(),
    ));

    final gemReward = (_score / 200).clamp(5, 50).toInt();
    await DBHelper.instance.addGems(gemReward);
    await DBHelper.instance.updateStreakOnStudy();

    setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF06051B),
      appBar: AppBar(
        backgroundColor: Colors.transparent,
        title: Row(
          children: [
            const Icon(Icons.rocket, color: AppTheme.dangerRed),
            const SizedBox(width: 8),
            const Text('Blast (Bắn thiên thạch)'),
          ],
        ),
        actions: [
          Row(
            children: List.generate(3, (index) {
              return Icon(
                index < _lives ? Icons.favorite : Icons.favorite_border,
                color: AppTheme.dangerRed,
                size: 20,
              );
            }),
          ),
          const SizedBox(width: 16),
        ],
      ),
      body: _isGameOver ? _buildGameOverView() : _buildGameArea(),
    );
  }

  Widget _buildGameArea() {
    final size = MediaQuery.of(context).size;

    return Stack(
      children: [
        // Starfield background
        Positioned.fill(
          child: CustomPaint(
            painter: _StarfieldPainter(),
          ),
        ),

        // Score & Combo HUD
        Positioned(
          top: 10,
          left: 20,
          right: 20,
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'ĐIỂM: $_score',
                style: const TextStyle(
                  fontFamily: 'monospace',
                  fontSize: 20,
                  fontWeight: FontWeight.bold,
                  color: Colors.white,
                ),
              ),
              if (_combo > 1)
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: AppTheme.warningOrange,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Text(
                    'COMBO x$_combo',
                    style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13, color: Colors.black),
                  ),
                ),
            ],
          ),
        ),

        // Falling Asteroids
        ..._asteroids.map((ast) {
          if (ast.yProgress < -0.1) return const SizedBox();

          final double top = ast.yProgress * (size.height - 280);
          final double left = ast.xRatio * (size.width - 140);

          return Positioned(
            top: top.clamp(0.0, size.height - 240),
            left: left.clamp(10.0, size.width - 140),
            child: GestureDetector(
              onTapDown: (details) => _onAsteroidTapped(ast, details),
              child: AnimatedScale(
                scale: ast.isExploding ? 1.5 : 1.0,
                duration: const Duration(milliseconds: 200),
                child: Container(
                  width: 130,
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      colors: ast.isExploding
                          ? [Colors.yellow, Colors.orange, Colors.red]
                          : [const Color(0xFF3B4668), const Color(0xFF232B42)],
                      begin: Alignment.topLeft,
                      end: Alignment.bottomRight,
                    ),
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(
                      color: ast.isExploding ? Colors.yellow : AppTheme.borderLight,
                      width: 2,
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: ast.isExploding ? Colors.red.withOpacity(0.8) : Colors.black.withOpacity(0.5),
                        blurRadius: 8,
                      ),
                    ],
                  ),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(
                        ast.isExploding ? Icons.local_fire_department : Icons.circle,
                        color: ast.isExploding ? Colors.white : AppTheme.accentCyan,
                        size: 16,
                      ),
                      const SizedBox(height: 4),
                      Text(
                        ast.text,
                        textAlign: TextAlign.center,
                        style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Colors.white),
                        maxLines: 3,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ],
                  ),
                ),
              ),
            ),
          );
        }),

        // Laser Beam Painter
        if (_showLaser && _laserTarget != null)
          Positioned.fill(
            child: CustomPaint(
              painter: _LaserPainter(target: _laserTarget!),
            ),
          ),

        // Bottom Spaceship & Target Term HUD
        Positioned(
          bottom: 16,
          left: 16,
          right: 16,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              // Spaceship Icon
              const Icon(Icons.rocket_sharp, color: AppTheme.accentCyan, size: 48),
              const SizedBox(height: 8),

              // Target HUD Box
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
                decoration: BoxDecoration(
                  color: AppTheme.cardBg,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppTheme.accentCyan, width: 2),
                  boxShadow: [
                    BoxShadow(
                      color: AppTheme.accentCyan.withOpacity(0.3),
                      blurRadius: 10,
                      spreadRadius: 1,
                    ),
                  ],
                ),
                child: Column(
                  children: [
                    const Text(
                      'MỤC TIÊU PHÁ HỦY (THUẬT NGỮ):',
                      style: TextStyle(
                        color: AppTheme.accentCyan,
                        fontWeight: FontWeight.bold,
                        fontSize: 11,
                        letterSpacing: 1.2,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      _currentTarget.term,
                      textAlign: TextAlign.center,
                      style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: Colors.white),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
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
            const Icon(Icons.stars, color: AppTheme.gemGold, size: 70),
            const SizedBox(height: 20),
            const Text(
              'GAME OVER!',
              style: TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: Colors.white),
            ),
            const SizedBox(height: 10),
            Text(
              'Điểm số cuối cùng: $_score',
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: AppTheme.accentCyan),
            ),
            const SizedBox(height: 14),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                color: AppTheme.gemGold.withOpacity(0.2),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Text(
                '+${(_score / 200).clamp(5, 50).toInt()} Đá quý',
                style: const TextStyle(color: AppTheme.gemGold, fontWeight: FontWeight.bold),
              ),
            ),
            const SizedBox(height: 32),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    onPressed: _initBlastGame,
                    child: const Text('Bắn lại'),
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

class _LaserPainter extends CustomPainter {
  final Offset target;
  _LaserPainter({required this.target});

  @override
  void paint(Canvas canvas, Size size) {
    final start = Offset(size.width / 2, size.height - 100);
    final paint = Paint()
      ..color = AppTheme.accentCyan
      ..strokeWidth = 4.0
      ..strokeCap = StrokeCap.round;

    final glowPaint = Paint()
      ..color = AppTheme.accentCyan.withOpacity(0.5)
      ..strokeWidth = 10.0
      ..strokeCap = StrokeCap.round;

    canvas.drawLine(start, target, glowPaint);
    canvas.drawLine(start, target, paint);
  }

  @override
  bool shouldRepaint(covariant _LaserPainter oldDelegate) => true;
}

class _StarfieldPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final random = Random(42);
    final paint = Paint()..color = Colors.white.withOpacity(0.4);

    for (int i = 0; i < 60; i++) {
      final x = random.nextDouble() * size.width;
      final y = random.nextDouble() * size.height;
      final r = 1.0 + random.nextDouble() * 1.5;
      canvas.drawCircle(Offset(x, y), r, paint);
    }
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
