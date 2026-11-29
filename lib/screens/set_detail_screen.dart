import 'package:flutter/material.dart';
import '../database/db_helper.dart';
import '../models/study_set.dart';
import '../models/flashcard.dart';
import '../models/study_options.dart';
import '../theme/app_theme.dart';
import '../widgets/mini_card_carousel.dart';
import '../widgets/mode_action_card.dart';
import '../widgets/custom_card_tile.dart';
import '../widgets/options_bottom_sheet.dart';
import '../games/flashcards_screen.dart';
import '../games/learn_screen.dart';
import '../games/test_screen.dart';
import '../games/match_game_screen.dart';
import '../games/blast_game_screen.dart';
import '../games/blocks_game_screen.dart';
import 'create_set_screen.dart';

class SetDetailScreen extends StatefulWidget {
  final int setId;

  const SetDetailScreen({super.key, required this.setId});

  @override
  State<SetDetailScreen> createState() => _SetDetailScreenState();
}

class _SetDetailScreenState extends State<SetDetailScreen> {
  StudySet? _set;
  bool _isLoading = true;
  StudyOptions _options = const StudyOptions();

  @override
  void initState() {
    super.initState();
    _loadSet();
  }

  Future<void> _loadSet() async {
    setState(() => _isLoading = true);
    final s = await DBHelper.instance.getSetById(widget.setId);
    if (mounted) {
      setState(() {
        _set = s;
        _isLoading = false;
      });
    }
  }

  Future<void> _toggleStar(Flashcard card, bool isStarred) async {
    await DBHelper.instance.toggleCardStar(card.id!, isStarred);
    _loadSet();
  }

  void _openOptions() {
    OptionsBottomSheet.show(
      context,
      initialOptions: _options,
      onOptionsChanged: (newOpts) {
        setState(() => _options = newOpts);
      },
      onResetProgress: () async {
        await DBHelper.instance.resetSetProgress(widget.setId);
        _loadSet();
      },
      showQuestionTypes: true,
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_isLoading) {
      return const Scaffold(
        body: Center(child: CircularProgressIndicator()),
      );
    }

    if (_set == null) {
      return Scaffold(
        appBar: AppBar(title: const Text('Lỗi')),
        body: const Center(child: Text('Không tìm thấy học phần')),
      );
    }

    final unlearnedCards = _set!.cards.where((c) => c.status == 'unlearned').toList();
    final learningCards = _set!.cards.where((c) => c.status == 'learning').toList();
    final masteredCards = _set!.cards.where((c) => c.status == 'mastered').toList();

    return Scaffold(
      appBar: AppBar(
        title: Text(
          _set!.title,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
        actions: [
          IconButton(
            icon: const Icon(Icons.settings_outlined),
            tooltip: 'Tùy chọn học tập',
            onPressed: _openOptions,
          ),
          PopupMenuButton<String>(
            color: AppTheme.cardBg,
            onSelected: (val) async {
              if (val == 'edit') {
                final changed = await Navigator.push(
                  context,
                  MaterialPageRoute(builder: (_) => CreateSetScreen(initialSet: _set)),
                );
                if (changed == true) _loadSet();
              } else if (val == 'delete') {
                await DBHelper.instance.deleteSet(_set!.id!);
                if (mounted) Navigator.pop(context);
              }
            },
            itemBuilder: (ctx) => [
              const PopupMenuItem(
                value: 'edit',
                child: Row(
                  children: [
                    Icon(Icons.edit, color: AppTheme.primaryBlue, size: 20),
                    SizedBox(width: 8),
                    Text('Chỉnh sửa học phần'),
                  ],
                ),
              ),
              const PopupMenuItem(
                value: 'delete',
                child: Row(
                  children: [
                    Icon(Icons.delete, color: AppTheme.dangerRed, size: 20),
                    SizedBox(width: 8),
                    Text('Xóa học phần'),
                  ],
                ),
              ),
            ],
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _loadSet,
        child: ListView(
          padding: const EdgeInsets.symmetric(vertical: 12),
          children: [
            // 1. Mini Flashcard Carousel at Top
            MiniCardCarousel(
              cards: _set!.cards,
              onToggleStar: _toggleStar,
            ),
            const SizedBox(height: 16),

            // Title and description section
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    _set!.title,
                    style: const TextStyle(
                      fontSize: 22,
                      fontWeight: FontWeight.bold,
                      color: Colors.white,
                    ),
                  ),
                  if (_set!.description.isNotEmpty) ...[
                    const SizedBox(height: 4),
                    Text(
                      _set!.description,
                      style: const TextStyle(color: AppTheme.textSecondary, fontSize: 14),
                    ),
                  ],
                  const SizedBox(height: 12),

                  // Progress Bar & Stats
                  Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: AppTheme.surfaceBg,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: AppTheme.borderLight),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            const Text(
                              'Tiến độ ghi nhớ',
                              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
                            ),
                            Text(
                              '${(_set!.progressPercentage * 100).toInt()}% thành thạo',
                              style: const TextStyle(
                                color: AppTheme.successGreen,
                                fontWeight: FontWeight.bold,
                                fontSize: 13,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 8),
                        ClipRRect(
                          borderRadius: BorderRadius.circular(4),
                          child: LinearProgressIndicator(
                            value: _set!.progressPercentage,
                            minHeight: 8,
                            backgroundColor: AppTheme.cardBg,
                            valueColor: const AlwaysStoppedAnimation<Color>(AppTheme.successGreen),
                          ),
                        ),
                        const SizedBox(height: 10),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceAround,
                          children: [
                            _buildProgressStat('Chưa học', unlearnedCards.length, AppTheme.textMuted),
                            _buildProgressStat('Đang học', learningCards.length, AppTheme.warningOrange),
                            _buildProgressStat('Đã thuộc', masteredCards.length, AppTheme.successGreen),
                            _buildProgressStat('Gắn sao', _set!.starredCount, AppTheme.gemGold),
                          ],
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),

            const SizedBox(height: 20),

            // 2. Grid of 6 Study Modes & Games
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: const Text(
                'Chế độ học & Trò chơi',
                style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
              ),
            ),
            const SizedBox(height: 12),

            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: GridView.count(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                crossAxisCount: 2,
                mainAxisSpacing: 12,
                crossAxisSpacing: 12,
                childAspectRatio: 1.25,
                children: [
                  // Mode 1: Flashcards
                  ModeActionCard(
                    title: 'Thẻ ghi nhớ',
                    description: 'Lật thẻ 3D, vuốt tự đánh giá và tự động phát',
                    icon: Icons.view_carousel,
                    primaryColor: AppTheme.primaryBlue,
                    badge: 'Cơ bản',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => FlashcardsScreen(
                            set: _set!,
                            initialOptions: _options,
                          ),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),

                  // Mode 2: Learn
                  ModeActionCard(
                    title: 'Học',
                    description: 'Lộ trình cá nhân hóa đến khi thành thạo 100%',
                    icon: Icons.school,
                    primaryColor: AppTheme.accentCyan,
                    badge: 'Hiệu quả',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => LearnScreen(
                            set: _set!,
                            initialOptions: _options,
                          ),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),

                  // Mode 3: Test
                  ModeActionCard(
                    title: 'Kiểm tra',
                    description: 'Đề thi 4 dạng: Đúng/Sai, Trắc nghiệm, Ghép & Tự luận',
                    icon: Icons.assignment_turned_in,
                    primaryColor: const Color(0xFF9C27B0),
                    badge: 'Đánh giá',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => TestScreen(
                            set: _set!,
                            initialOptions: _options,
                          ),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),

                  // Mode 4: Match Game
                  ModeActionCard(
                    title: 'Ghép thẻ',
                    description: 'Lưới 12 thẻ ghép đôi chạy đua với đồng hồ',
                    icon: Icons.grid_view_rounded,
                    primaryColor: AppTheme.warningOrange,
                    badge: 'Đua top',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => MatchGameScreen(set: _set!),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),

                  // Mode 5: Blast (Bắn thiên thạch)
                  ModeActionCard(
                    title: 'Blast (Bắn thiên thạch)',
                    description: 'Bắn tia laser phá hủy thiên thạch mang định nghĩa đúng',
                    icon: Icons.rocket,
                    primaryColor: AppTheme.dangerRed,
                    badge: 'Arcade',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => BlastGameScreen(set: _set!),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),

                  // Mode 6: Blocks (Khối hộp)
                  ModeActionCard(
                    title: 'Khối hộp',
                    description: 'Xếp gạch 8x8 kết hợp trả lời câu hỏi phá khối',
                    icon: Icons.dashboard_customize,
                    primaryColor: AppTheme.successGreen,
                    badge: 'Trí tuệ',
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => BlocksGameScreen(set: _set!),
                        ),
                      ).then((_) => _loadSet());
                    },
                  ),
                ],
              ),
            ),

            const SizedBox(height: 24),

            // 3. Terms List Grouped by Status
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text(
                    'Danh sách thuật ngữ',
                    style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
                  ),
                  Text(
                    '${_set!.totalCards} thẻ',
                    style: const TextStyle(color: AppTheme.textMuted, fontSize: 13),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 12),

            // Mastered group
            if (masteredCards.isNotEmpty) ...[
              _buildGroupHeader('Đã thành thạo (${masteredCards.length})', AppTheme.successGreen),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Column(
                  children: masteredCards.map((c) => CustomCardTile(card: c, onToggleStar: (v) => _toggleStar(c, v))).toList(),
                ),
              ),
            ],

            // Learning group
            if (learningCards.isNotEmpty) ...[
              _buildGroupHeader('Đang học (${learningCards.length})', AppTheme.warningOrange),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Column(
                  children: learningCards.map((c) => CustomCardTile(card: c, onToggleStar: (v) => _toggleStar(c, v))).toList(),
                ),
              ),
            ],

            // Unlearned group
            if (unlearnedCards.isNotEmpty) ...[
              _buildGroupHeader('Chưa học (${unlearnedCards.length})', AppTheme.textMuted),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Column(
                  children: unlearnedCards.map((c) => CustomCardTile(card: c, onToggleStar: (v) => _toggleStar(c, v))).toList(),
                ),
              ),
            ],

            const SizedBox(height: 40),
          ],
        ),
      ),
    );
  }

  Widget _buildProgressStat(String label, int count, Color color) {
    return Column(
      children: [
        Text(
          '$count',
          style: TextStyle(
            color: color,
            fontWeight: FontWeight.bold,
            fontSize: 16,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          label,
          style: const TextStyle(
            color: AppTheme.textMuted,
            fontSize: 11,
          ),
        ),
      ],
    );
  }

  Widget _buildGroupHeader(String title, Color color) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 6),
      child: Row(
        children: [
          Container(
            width: 4,
            height: 16,
            decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(2)),
          ),
          const SizedBox(width: 8),
          Text(
            title,
            style: TextStyle(color: color, fontWeight: FontWeight.bold, fontSize: 13),
          ),
        ],
      ),
    );
  }
}
